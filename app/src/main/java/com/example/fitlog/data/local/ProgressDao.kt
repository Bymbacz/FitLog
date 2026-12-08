package com.example.fitlog.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ProgressDao {

    @Query("SELECT * FROM body_measurements ORDER BY dateEpochDay DESC, id DESC")
    fun observeAllMeasurements(): Flow<List<BodyMeasurement>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeasurement(measurement: BodyMeasurement)

    @Delete
    suspend fun deleteMeasurement(measurement: BodyMeasurement)

    @Query("SELECT * FROM body_measurements WHERE dateEpochDay BETWEEN :startDay AND :endDay ORDER BY dateEpochDay ASC, id ASC")
    suspend fun getMeasurementsInRange(startDay: Long, endDay: Long): List<BodyMeasurement>

    @Query("SELECT EXISTS(SELECT 1 FROM body_measurements WHERE externalId = :externalId)")
    suspend fun existsByExternalId(externalId: String): Boolean

    @Query("SELECT * FROM body_measurements")
    suspend fun getAllMeasurementsOnce(): List<BodyMeasurement>
}