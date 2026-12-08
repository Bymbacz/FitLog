package com.example.fitlog.data.local

import androidx.annotation.StringRes
import androidx.room.*
import com.example.fitlog.R

enum class WorkoutType(
    @StringRes val labelRes: Int,
    val label: String,              // dla eksportu Markdown / warstwy danych
    val healthConnectType: Int,     // oficjalne kody ExerciseSessionRecord (pod import z Suunto)
    val tracksDistance: Boolean = false
) {
    STRENGTH(R.string.sport_strength, "Siłownia", 70, tracksDistance = false),
    SWIMMING(R.string.sport_swimming, "Basen", 74, tracksDistance = true),
    CLIMBING(R.string.sport_climbing, "Ścianka", 54, tracksDistance = false),
    RUNNING(R.string.sport_running, "Bieganie", 56, tracksDistance = true),
    SKATING(R.string.sport_skating, "Łyżwy", 60, tracksDistance = true),
    SKIING(R.string.sport_skiing, "Narty", 61, tracksDistance = true),
    CYCLING(R.string.sport_cycling, "Rower", 8, tracksDistance = true),
    HIKING(R.string.sport_hiking, "Góry / Spacer", 37, tracksDistance = true),
    CARDIO(R.string.sport_cardio, "Cardio", 79, tracksDistance = false),
    OTHER(R.string.sport_other, "Inna aktywność", 0, tracksDistance = false);

    companion object {
        fun fromHealthConnectType(code: Int): WorkoutType =
            entries.firstOrNull { it.healthConnectType == code } ?: OTHER
    }
}

class WorkoutConverters {
    @TypeConverter
    fun fromWorkoutType(value: WorkoutType): String = value.name

    @TypeConverter
    fun toWorkoutType(value: String): WorkoutType =
        runCatching { WorkoutType.valueOf(value) }.getOrDefault(WorkoutType.OTHER)
}

@Entity(
    tableName = "workout_sessions",
    indices = [
        Index(value = ["dateEpochDay"]),
        Index(value = ["type"]),
        Index(value = ["externalId"])
    ]
)
data class WorkoutSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val type: WorkoutType,
    val title: String,
    val durationMinutes: Int,
    val caloriesBurned: Int = 0,
    val distanceMeters: Int = 0,     // dla biegania, roweru, nart, łyżew, gór itp.
    val subtypeTag: String = "",     // np. Ścianka: "Obwody", "Maksy", "Technika"
    val peakGrade: String = "",
    val notes: String = "",
    val source: String = "MANUAL",    // "MANUAL" lub "HEALTH_CONNECT"
    val externalId: String? = null
)

@Entity(
    tableName = "strength_sets",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSession::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["sessionId"])]
)
data class StrengthSet(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val exerciseName: String,
    val setNumber: Int,
    val reps: Int,
    val weightKg: Float
)

@Entity(
    tableName = "swimming_details",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSession::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class SwimmingDetail(
    @PrimaryKey val sessionId: Long,
    val distanceMeters: Int,
    val poolLengthMeters: Int = 25,
    val style: String = "Mieszany"
)

data class WorkoutSessionWithDetails(
    @Embedded val session: WorkoutSession,
    @Relation(parentColumn = "id", entityColumn = "sessionId")
    val strengthSets: List<StrengthSet>,
    @Relation(parentColumn = "id", entityColumn = "sessionId")
    val swimmingDetail: SwimmingDetail?
) {
    fun totalVolumeKg(): Float = strengthSets.sumOf { (it.reps * it.weightKg).toDouble() }.toFloat()

    fun effectiveDistanceMeters(): Int =
        swimmingDetail?.distanceMeters ?: session.distanceMeters

    fun swimmingLengths(): Int {
        val detail = swimmingDetail ?: return 0
        return if (detail.poolLengthMeters > 0) detail.distanceMeters / detail.poolLengthMeters else 0
    }

    fun formattedPacePer100m(): String? {
        val detail = swimmingDetail ?: return null
        if (detail.distanceMeters <= 0 || session.durationMinutes <= 0) return null
        val totalSeconds = session.durationMinutes * 60.0
        val secPer100 = (totalSeconds / (detail.distanceMeters / 100.0)).toInt()
        return "%d:%02d /100m".format(secPer100 / 60, secPer100 % 60)
    }
}

// --- PLANY TRENINGOWE (SZABLONY SIŁOWNI) ---

@Entity(tableName = "workout_plans")
data class WorkoutPlan(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val notes: String = ""
)

@Entity(
    tableName = "workout_plan_exercises",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutPlan::class,
            parentColumns = ["id"],
            childColumns = ["planId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["planId"])]
)
data class WorkoutPlanExercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val planId: Long,
    val orderIndex: Int,
    val exerciseName: String,
    val targetSets: Int = 3,
    val targetReps: Int = 10
)

data class WorkoutPlanWithExercises(
    @Embedded val plan: WorkoutPlan,
    @Relation(parentColumn = "id", entityColumn = "planId")
    val exercises: List<WorkoutPlanExercise>
) {
    fun orderedExercises(): List<WorkoutPlanExercise> = exercises.sortedBy { it.orderIndex }
}