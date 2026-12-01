package com.example.fitlog.data.repository

import com.example.fitlog.data.local.BodyMeasurement
import com.example.fitlog.data.local.ProgressDao
import kotlinx.coroutines.flow.Flow

class ProgressRepository(private val progressDao: ProgressDao) {

    fun observeAllMeasurements(): Flow<List<BodyMeasurement>> =
        progressDao.observeAllMeasurements()

    suspend fun addMeasurement(measurement: BodyMeasurement) =
        progressDao.insertMeasurement(measurement)

    suspend fun deleteMeasurement(measurement: BodyMeasurement) =
        progressDao.deleteMeasurement(measurement)
}