package com.example.fitlog.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        MealEntry::class,
        MealTemplate::class,
        DailyHabits::class,
        SupplementItem::class,
        SupplementLog::class,
        WorkoutSession::class,
        StrengthSet::class,
        SwimmingDetail::class,
        BodyMeasurement::class
    ],
    version = 3,
    exportSchema = false
)
@TypeConverters(FitLogConverters::class, WorkoutConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun fitLogDao(): FitLogDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun progressDao(): ProgressDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "fitlog_database.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}