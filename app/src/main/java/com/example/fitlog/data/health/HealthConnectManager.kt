package com.example.fitlog.data.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.*
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.fitlog.data.local.*
import com.example.fitlog.data.preferences.UserPreferencesRepository
import com.example.fitlog.data.repository.FitLogRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.*
import java.util.concurrent.TimeUnit

enum class HealthConnectAvailability {
    AVAILABLE,
    UPDATE_REQUIRED,
    UNAVAILABLE
}

data class HealthSyncResult(
    val workoutsImported: Int,
    val weightsImported: Int,
    val stepDaysUpdated: Int
)

class HealthConnectManager(
    private val context: Context,
    private val fitLogRepository: FitLogRepository,
    private val workoutDao: WorkoutDao,
    private val progressDao: ProgressDao,
    private val prefsRepository: UserPreferencesRepository
) {
    val requiredPermissions: Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(WeightRecord::class),
        HealthPermission.getReadPermission(ExerciseSessionRecord::class),
        HealthPermission.getReadPermission(DistanceRecord::class),
        HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class)
    )

    fun checkAvailability(): HealthConnectAvailability {
        return when (HealthConnectClient.getSdkStatus(context)) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthConnectAvailability.UPDATE_REQUIRED
            else -> HealthConnectAvailability.UNAVAILABLE
        }
    }

    private fun clientOrNull(): HealthConnectClient? =
        if (checkAvailability() == HealthConnectAvailability.AVAILABLE) {
            HealthConnectClient.getOrCreate(context)
        } else null

    suspend fun hasAllPermissions(): Boolean {
        val client = clientOrNull() ?: return false
        return runCatching {
            val granted = client.permissionController.getGrantedPermissions()
            granted.containsAll(requiredPermissions)
        }.getOrDefault(false)
    }

    /**
     * Planuje lub anuluje cichą synchronizację w tle co 6 godzin.
     */
    fun scheduleBackgroundSync(enabled: Boolean) {
        val wm = WorkManager.getInstance(context)
        if (!enabled) {
            wm.cancelUniqueWork(WORK_BG_HEALTH_SYNC)
            return
        }
        val request = PeriodicWorkRequestBuilder<HealthSyncWorker>(6, TimeUnit.HOURS).build()
        wm.enqueueUniquePeriodicWork(
            WORK_BG_HEALTH_SYNC,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    /**
     * Cicha auto-synchronizacja wywoływana przy otwarciu aplikacji (z limitem częstotliwości).
     */
    suspend fun syncIfStale(minIntervalMinutes: Long = 15L) {
        val prefs = prefsRepository.preferencesFlow.first()
        if (!prefs.autoHealthSyncEnabled) return
        if (!hasAllPermissions()) return

        val now = System.currentTimeMillis()
        val elapsedMs = now - prefs.lastHealthSyncMillis
        if (elapsedMs < minIntervalMinutes * 60_000L) return

        syncLastDays(days = 14)
    }

    suspend fun syncLastDays(days: Long = 14): Result<HealthSyncResult> = withContext(Dispatchers.IO) {
        runCatching {
            val client = clientOrNull() ?: error("Health Connect niedostępny")
            val granted = client.permissionController.getGrantedPermissions()
            if (!granted.containsAll(requiredPermissions)) {
                error("Brak wszystkich uprawnień Health Connect")
            }

            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val startDate = today.minusDays(days - 1)
            val startInstant = startDate.atStartOfDay(zone).toInstant()
            val endInstant = Instant.now()

            // 1. KROKI DZIENNE (preserveHigher = true chroni ręczne korekty użytkownika)
            var stepDaysUpdated = 0
            val stepsBuckets = runCatching {
                client.aggregateGroupByPeriod(
                    AggregateGroupByPeriodRequest(
                        metrics = setOf(StepsRecord.COUNT_TOTAL),
                        timeRangeFilter = TimeRangeFilter.between(
                            startDate.atStartOfDay(),
                            LocalDateTime.now(zone)
                        ),
                        timeRangeSlicer = Period.ofDays(1)
                    )
                )
            }.getOrDefault(emptyList())

            stepsBuckets.forEach { bucket ->
                val count = bucket.result[StepsRecord.COUNT_TOTAL]?.toInt() ?: 0
                if (count > 0) {
                    val epochDay = bucket.startTime.toLocalDate().toEpochDay()
                    fitLogRepository.updateSteps(epochDay, count, preserveHigher = true)
                    stepDaysUpdated++
                }
            }

            // 2. WAGA (VitaFit / Google Fit -> Health Connect)
            var weightsImported = 0
            val weightResponse = client.readRecords(
                ReadRecordsRequest(
                    recordType = WeightRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(startInstant, endInstant)
                )
            )
            weightResponse.records.forEach { record ->
                val extId = "hc_w_${record.metadata.id}"
                if (!progressDao.existsByExternalId(extId)) {
                    val kg = record.weight.inKilograms.toFloat()
                    val epochDay = record.time.atZone(zone).toLocalDate().toEpochDay()
                    progressDao.insertMeasurement(
                        BodyMeasurement(
                            dateEpochDay = epochDay,
                            weightKg = kg,
                            source = "HEALTH_CONNECT",
                            externalId = extId
                        )
                    )
                    weightsImported++
                }
            }

            // 3. TRENINGI (Suunto -> Health Connect)
            var workoutsImported = 0
            val defaultPoolLen = prefsRepository.preferencesFlow.first().defaultPoolLengthM
            val exerciseResponse = client.readRecords(
                ReadRecordsRequest(
                    recordType = ExerciseSessionRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(startInstant, endInstant)
                )
            )
            exerciseResponse.records.forEach { session ->
                val extId = "hc_ex_${session.metadata.id}"
                if (!workoutDao.existsByExternalId(extId)) {
                    val mappedType = WorkoutType.fromHealthConnectType(session.exerciseType)
                    val durationMin = Duration.between(session.startTime, session.endTime)
                        .toMinutes()
                        .toInt()
                        .coerceAtLeast(1)

                    val sessionStats = runCatching {
                        client.aggregate(
                            AggregateRequest(
                                metrics = setOf(
                                    TotalCaloriesBurnedRecord.ENERGY_TOTAL,
                                    DistanceRecord.DISTANCE_TOTAL
                                ),
                                timeRangeFilter = TimeRangeFilter.between(session.startTime, session.endTime)
                            )
                        )
                    }.getOrNull()

                    val kcal = sessionStats?.get(TotalCaloriesBurnedRecord.ENERGY_TOTAL)
                        ?.inKilocalories?.toInt() ?: 0
                    val distMeters = sessionStats?.get(DistanceRecord.DISTANCE_TOTAL)
                        ?.inMeters?.toInt() ?: 0

                    val epochDay = session.startTime.atZone(zone).toLocalDate().toEpochDay()
                    val title = session.title?.takeIf { it.isNotBlank() } ?: mappedType.label

                    val insertedId = workoutDao.insertSession(
                        WorkoutSession(
                            dateEpochDay = epochDay,
                            type = mappedType,
                            title = title,
                            durationMinutes = durationMin,
                            caloriesBurned = kcal.coerceAtLeast(0),
                            distanceMeters = distMeters.coerceAtLeast(0),
                            notes = session.notes.orEmpty(),
                            source = "HEALTH_CONNECT",
                            externalId = extId
                        )
                    )

                    if (mappedType == WorkoutType.SWIMMING && distMeters > 0) {
                        workoutDao.insertSwimmingDetail(
                            SwimmingDetail(
                                sessionId = insertedId,
                                distanceMeters = distMeters,
                                poolLengthMeters = defaultPoolLen,
                                style = "Mieszany"
                            )
                        )
                    }
                    workoutsImported++
                }
            }

            prefsRepository.updateLastHealthSyncMillis(System.currentTimeMillis())

            HealthSyncResult(
                workoutsImported = workoutsImported,
                weightsImported = weightsImported,
                stepDaysUpdated = stepDaysUpdated
            )
        }
    }

    companion object {
        private const val WORK_BG_HEALTH_SYNC = "fitlog_bg_health_connect_sync"
    }
}