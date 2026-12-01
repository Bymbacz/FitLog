package com.example.fitlog.data.local

import androidx.room.*

enum class WorkoutType(val label: String) {
    STRENGTH("Siłownia"),
    SWIMMING("Basen")
}

class WorkoutConverters {
    @TypeConverter
    fun fromWorkoutType(value: WorkoutType): String = value.name

    @TypeConverter
    fun toWorkoutType(value: String): WorkoutType = WorkoutType.valueOf(value)
}

@Entity(tableName = "workout_sessions")
data class WorkoutSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val type: WorkoutType,
    val title: String,
    val durationMinutes: Int,
    val caloriesBurned: Int = 0,
    val notes: String = "",
    val source: String = "MANUAL" // Gotowe pod przyszły import z Health Connect (Suunto)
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