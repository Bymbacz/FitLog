package com.example.fitlog.data.repository

import com.example.fitlog.data.local.*
import kotlinx.coroutines.flow.Flow

data class StrengthSetDraft(
    val exerciseName: String,
    val reps: Int,
    val weightKg: Float
)

class WorkoutRepository(private val workoutDao: WorkoutDao) {

    fun observeAllWorkouts(): Flow<List<WorkoutSessionWithDetails>> =
        workoutDao.observeAllWorkouts()

    suspend fun saveStrengthWorkout(
        dateEpochDay: Long,
        title: String,
        durationMinutes: Int,
        caloriesBurned: Int,
        notes: String,
        sets: List<StrengthSetDraft>
    ) {
        val sessionId = workoutDao.insertSession(
            WorkoutSession(
                dateEpochDay = dateEpochDay,
                type = WorkoutType.STRENGTH,
                title = title.ifBlank { "Trening siłowy" }.trim(),
                durationMinutes = durationMinutes.coerceAtLeast(0),
                caloriesBurned = caloriesBurned.coerceAtLeast(0),
                notes = notes.trim()
            )
        )
        val entities = sets.mapIndexed { index, draft ->
            StrengthSet(
                sessionId = sessionId,
                exerciseName = draft.exerciseName.trim(),
                setNumber = index + 1,
                reps = draft.reps.coerceAtLeast(0),
                weightKg = draft.weightKg.coerceAtLeast(0f)
            )
        }
        if (entities.isNotEmpty()) {
            workoutDao.insertStrengthSets(entities)
        }
    }

    suspend fun saveSwimmingWorkout(
        dateEpochDay: Long,
        title: String,
        durationMinutes: Int,
        caloriesBurned: Int,
        distanceMeters: Int,
        poolLengthMeters: Int,
        style: String,
        notes: String
    ) {
        val sessionId = workoutDao.insertSession(
            WorkoutSession(
                dateEpochDay = dateEpochDay,
                type = WorkoutType.SWIMMING,
                title = title.ifBlank { "Basen" }.trim(),
                durationMinutes = durationMinutes.coerceAtLeast(0),
                caloriesBurned = caloriesBurned.coerceAtLeast(0),
                notes = notes.trim()
            )
        )
        workoutDao.insertSwimmingDetail(
            SwimmingDetail(
                sessionId = sessionId,
                distanceMeters = distanceMeters.coerceAtLeast(0),
                poolLengthMeters = poolLengthMeters.coerceAtLeast(1),
                style = style.ifBlank { "Mieszany" }
            )
        )
    }

    suspend fun deleteWorkout(session: WorkoutSession) = workoutDao.deleteSession(session)
}