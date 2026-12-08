package com.example.fitlog.data.local

import androidx.annotation.StringRes
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import com.example.fitlog.R

enum class PoseType(@StringRes val labelRes: Int) {
    FRONT(R.string.physique_pose_front),
    SIDE(R.string.physique_pose_side),
    BACK(R.string.physique_pose_back)
}

class PhotoConverters {
    @TypeConverter
    fun fromPoseType(value: PoseType): String = value.name

    @TypeConverter
    fun toPoseType(value: String): PoseType = PoseType.valueOf(value)
}

@Entity(tableName = "progress_photos")
data class ProgressPhoto(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val filePath: String,                 // ścieżka w filesDir LUB content:// URI z galerii
    val isExternalUri: Boolean = false,
    val poseType: PoseType = PoseType.FRONT,
    val weightAtTimeKg: Float? = null,
    val poseSignatureJson: String? = null // znormalizowane punkty barków/bioder pod auto-dopasowanie
)