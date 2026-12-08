package com.example.fitlog.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {

    @Transaction
    @Query("SELECT * FROM workout_sessions ORDER BY dateEpochDay DESC, id DESC")
    fun observeAllWorkouts(): Flow<List<WorkoutSessionWithDetails>>

    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE dateEpochDay BETWEEN :startDay AND :endDay ORDER BY dateEpochDay ASC, id ASC")
    suspend fun getWorkoutsInRange(startDay: Long, endDay: Long): List<WorkoutSessionWithDetails>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: WorkoutSession): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStrengthSets(sets: List<StrengthSet>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSwimmingDetail(detail: SwimmingDetail)

    @Delete
    suspend fun deleteSession(session: WorkoutSession)

    // --- PLANY SIŁOWE ---
    @Transaction
    @Query("SELECT * FROM workout_plans ORDER BY id DESC")
    fun observeWorkoutPlans(): Flow<List<WorkoutPlanWithExercises>>

    @Transaction
    @Query("SELECT * FROM workout_plans WHERE id = :planId")
    suspend fun getWorkoutPlanById(planId: Long): WorkoutPlanWithExercises?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlan(plan: WorkoutPlan): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlanExercises(exercises: List<WorkoutPlanExercise>)

    @Delete
    suspend fun deletePlan(plan: WorkoutPlan)

    @Query("SELECT EXISTS(SELECT 1 FROM workout_sessions WHERE externalId = :externalId)")
    suspend fun existsByExternalId(externalId: String): Boolean

    @Transaction
    @Query("SELECT * FROM workout_sessions")
    suspend fun getAllWorkoutsOnce(): List<WorkoutSessionWithDetails>

    @Transaction
    @Query("SELECT * FROM workout_plans")
    suspend fun getAllPlansOnce(): List<WorkoutPlanWithExercises>

    @Query("DELETE FROM strength_sets WHERE sessionId = :sessionId")
    suspend fun deleteStrengthSetsForSession(sessionId: Long)
}