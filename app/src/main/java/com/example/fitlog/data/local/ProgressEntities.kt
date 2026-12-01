package com.example.fitlog.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "body_measurements")
data class BodyMeasurement(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val weightKg: Float? = null,
    val waistCm: Float? = null,
    val chestCm: Float? = null,
    val bicepsCm: Float? = null,
    val thighCm: Float? = null,
    val source: String = "MANUAL" // Gotowe pod przyszły import wagi z Health Connect (VitaFit)
)