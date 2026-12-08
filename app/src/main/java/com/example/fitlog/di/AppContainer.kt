package com.example.fitlog.di

import android.content.Context
import com.example.fitlog.data.food.OpenFoodFactsClient
import com.example.fitlog.data.local.AppDatabase
import com.example.fitlog.data.preferences.UserPreferencesRepository
import com.example.fitlog.data.repository.FitLogRepository
import com.example.fitlog.data.repository.ProgressRepository
import com.example.fitlog.data.repository.WorkoutRepository
import com.example.fitlog.domain.export.MarkdownReportGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.fitlog.data.photo.PhotoStorageManager
import com.example.fitlog.data.repository.PhotoRepository
import com.example.fitlog.data.health.HealthConnectManager
import com.example.fitlog.data.notifications.ReminderScheduler

class AppContainer(context: Context) {
    private val database: AppDatabase by lazy { AppDatabase.getInstance(context) }
    val repository: FitLogRepository by lazy { FitLogRepository(database.fitLogDao()) }
    val workoutRepository: WorkoutRepository by lazy { WorkoutRepository(database.workoutDao()) }
    val progressRepository: ProgressRepository by lazy { ProgressRepository(database.progressDao()) }
    val preferencesRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(context) }
    val openFoodFactsClient: OpenFoodFactsClient by lazy { OpenFoodFactsClient() }
    val markdownReportGenerator: MarkdownReportGenerator by lazy {
        MarkdownReportGenerator(
            fitLogDao = database.fitLogDao(),
            workoutDao = database.workoutDao(),
            progressDao = database.progressDao(),
            prefsRepository = preferencesRepository
        )
    }
    val photoStorageManager: PhotoStorageManager by lazy { PhotoStorageManager(context) }
    val photoRepository: PhotoRepository by lazy {
        PhotoRepository(
            photoDao = database.photoDao(),
            progressDao = database.progressDao(),
            storageManager = photoStorageManager
        )
    }
    val healthConnectManager: HealthConnectManager by lazy {
        HealthConnectManager(
            context = context,
            fitLogRepository = repository,
            workoutDao = database.workoutDao(),
            progressDao = database.progressDao(),
            prefsRepository = preferencesRepository
        )
    }
    val reminderScheduler: ReminderScheduler by lazy { ReminderScheduler(context) }
    val backupManager: com.example.fitlog.data.backup.BackupManager by lazy {
        com.example.fitlog.data.backup.BackupManager(context, database)
    }
    val activityInsightsRepository: com.example.fitlog.data.repository.ActivityInsightsRepository by lazy {
        com.example.fitlog.data.repository.ActivityInsightsRepository(
            fitLogDao = database.fitLogDao(),
            workoutDao = database.workoutDao(),
            prefsRepository = preferencesRepository
        )
    }

    suspend fun clearAllDatabaseData() {
        withContext(Dispatchers.IO) {
            database.clearAllTables()
        }
        repository.ensureDefaultSupplements()
    }
}