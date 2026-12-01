package com.example.fitlog.di

import android.content.Context
import com.example.fitlog.data.local.AppDatabase
import com.example.fitlog.data.repository.FitLogRepository
import com.example.fitlog.data.repository.ProgressRepository
import com.example.fitlog.data.repository.WorkoutRepository

class AppContainer(context: Context) {
    private val database: AppDatabase by lazy { AppDatabase.getInstance(context) }
    val repository: FitLogRepository by lazy { FitLogRepository(database.fitLogDao()) }
    val workoutRepository: WorkoutRepository by lazy { WorkoutRepository(database.workoutDao()) }
    val progressRepository: ProgressRepository by lazy { ProgressRepository(database.progressDao()) }
}