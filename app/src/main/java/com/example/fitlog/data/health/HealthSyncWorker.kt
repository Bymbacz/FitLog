package com.example.fitlog.data.health

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.fitlog.di.AppContainer

class HealthSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = AppContainer(applicationContext)
        container.healthConnectManager.syncIfStale(minIntervalMinutes = 60L)
        return Result.success()
    }
}