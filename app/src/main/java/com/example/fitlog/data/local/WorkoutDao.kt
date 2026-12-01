package com.example.fitlog.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {

    @Transaction
    @Query("SELECT * FROM workout_sessions ORDER BY dateEpochDay DESC, id DESC")
    fun observeAllWorkouts(): Flow<List<WorkoutSessionWithDetails>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: WorkoutSession): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStrengthSets(sets: List<StrengthSet>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSwimmingDetail(detail: SwimmingDetail)

    @Delete
    suspend fun deleteSession(session: WorkoutSession)
}