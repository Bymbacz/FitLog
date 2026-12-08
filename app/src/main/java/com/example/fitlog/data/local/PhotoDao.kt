package com.example.fitlog.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface PhotoDao {

    @Query("SELECT * FROM progress_photos ORDER BY dateEpochDay DESC, id DESC")
    fun observeAllPhotos(): Flow<List<ProgressPhoto>>

    @Query("SELECT * FROM progress_photos WHERE poseType = :poseType ORDER BY dateEpochDay DESC, id DESC LIMIT 1")
    suspend fun getLatestForPose(poseType: PoseType): ProgressPhoto?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhoto(photo: ProgressPhoto): Long

    @Delete
    suspend fun deletePhoto(photo: ProgressPhoto)
}