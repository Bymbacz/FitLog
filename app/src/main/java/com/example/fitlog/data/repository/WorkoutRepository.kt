package com.example.fitlog.data.repository

import com.example.fitlog.data.local.*
import kotlinx.coroutines.flow.Flow

data class StrengthSetDraft(
    val exerciseName: String,
    val reps: Int,
    val weightKg: Float
)

data class PlanExerciseDraft(
    val exerciseName: String,
    val targetSets: Int,
    val targetReps: Int
)

class WorkoutRepository(private val workoutDao: WorkoutDao) {

    fun observeAllWorkouts(): Flow<List<WorkoutSessionWithDetails>> =
        workoutDao.observeAllWorkouts()

    fun observeWorkoutPlans(): Flow<List<WorkoutPlanWithExercises>> =
        workoutDao.observeWorkoutPlans()

    suspend fun getWorkoutPlanById(planId: Long): WorkoutPlanWithExercises? =
        workoutDao.getWorkoutPlanById(planId)

    suspend fun saveStrengthWorkout(
        dateEpochDay: Long,
        title: String,
        durationMinutes: Int,
        caloriesBurned: Int,
        notes: String,
        sets: List<StrengthSetDraft>,
        subtypeTag: String = ""
    ) {
        val sessionId = workoutDao.insertSession(
            WorkoutSession(
                dateEpochDay = dateEpochDay,
                type = WorkoutType.STRENGTH,
                title = title.ifBlank { "Trening siłowy" }.trim(),
                durationMinutes = durationMinutes.coerceAtLeast(0),
                caloriesBurned = caloriesBurned.coerceAtLeast(0),
                subtypeTag = subtypeTag.trim(),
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
                distanceMeters = distanceMeters.coerceAtLeast(0),
                subtypeTag = style.trim(),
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

    suspend fun saveGenericActivity(
        dateEpochDay: Long,
        type: WorkoutType,
        title: String,
        durationMinutes: Int,
        caloriesBurned: Int,
        distanceMeters: Int,
        subtypeTag: String,
        notes: String,
        peakGrade: String = ""
    ) {
        workoutDao.insertSession(
            WorkoutSession(
                dateEpochDay = dateEpochDay,
                type = type,
                title = title.ifBlank { type.label }.trim(),
                durationMinutes = durationMinutes.coerceAtLeast(0),
                caloriesBurned = caloriesBurned.coerceAtLeast(0),
                distanceMeters = distanceMeters.coerceAtLeast(0),
                subtypeTag = subtypeTag.trim(),
                notes = notes.trim(),
                peakGrade = peakGrade.trim()
            )
        )
    }

    suspend fun saveWorkoutPlan(name: String, exercises: List<PlanExerciseDraft>) {
        if (name.isBlank() || exercises.isEmpty()) return
        val planId = workoutDao.insertPlan(WorkoutPlan(name = name.trim()))
        val entities = exercises.mapIndexed { idx, ex ->
            WorkoutPlanExercise(
                planId = planId,
                orderIndex = idx,
                exerciseName = ex.exerciseName.trim(),
                targetSets = ex.targetSets.coerceIn(1, 20),
                targetReps = ex.targetReps.coerceIn(1, 100)
            )
        }
        workoutDao.insertPlanExercises(entities)
    }

    suspend fun deleteWorkoutPlan(plan: WorkoutPlan) = workoutDao.deletePlan(plan)

    suspend fun deleteWorkout(session: WorkoutSession) = workoutDao.deleteSession(session)

    suspend fun updateWorkoutSession(
        session: WorkoutSession,
        updatedSwimmingDetail: SwimmingDetail? = null
    ) {
        workoutDao.insertSession(session)
        if (updatedSwimmingDetail != null) {
            workoutDao.insertSwimmingDetail(updatedSwimmingDetail)
        }
    }
}