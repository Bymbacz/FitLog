package com.example.fitlog.data.repository

import android.net.Uri
import com.example.fitlog.data.local.PhotoDao
import com.example.fitlog.data.local.PoseType
import com.example.fitlog.data.local.ProgressDao
import com.example.fitlog.data.local.ProgressPhoto
import com.example.fitlog.data.photo.PhotoStorageManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.io.File
import java.time.LocalDate

class PhotoRepository(
    private val photoDao: PhotoDao,
    private val progressDao: ProgressDao,
    private val storageManager: PhotoStorageManager
) {
    fun observeAllPhotos(): Flow<List<ProgressPhoto>> = photoDao.observeAllPhotos()

    suspend fun getLatestForPose(poseType: PoseType): ProgressPhoto? =
        photoDao.getLatestForPose(poseType)

    suspend fun getLatestWeightKg(): Float? {
        val all = progressDao.observeAllMeasurements().first()
        return all.firstOrNull { it.weightKg != null }?.weightKg
    }

    suspend fun saveCapturedPhoto(
        tempFile: File,
        poseType: PoseType,
        poseSignatureJson: String?
    ): ProgressPhoto {
        val optimized = storageManager.saveOptimizedAppPhoto(tempFile, poseType.name)
        val weight = getLatestWeightKg()
        val photo = ProgressPhoto(
            dateEpochDay = LocalDate.now().toEpochDay(),
            filePath = optimized.absolutePath,
            isExternalUri = false,
            poseType = poseType,
            weightAtTimeKg = weight,
            poseSignatureJson = poseSignatureJson
        )
        val id = photoDao.insertPhoto(photo)
        return photo.copy(id = id)
    }

    suspend fun linkGalleryPhoto(
        uri: Uri,
        poseType: PoseType,
        dateEpochDay: Long = LocalDate.now().toEpochDay()
    ) {
        storageManager.persistGalleryUriPermission(uri)
        val weight = getLatestWeightKg()
        photoDao.insertPhoto(
            ProgressPhoto(
                dateEpochDay = dateEpochDay,
                filePath = uri.toString(),
                isExternalUri = true,
                poseType = poseType,
                weightAtTimeKg = weight,
                poseSignatureJson = null
            )
        )
    }

    suspend fun deletePhoto(photo: ProgressPhoto) {
        photoDao.deletePhoto(photo)
        storageManager.deleteAppOwnedFileIfApplicable(photo.filePath, photo.isExternalUri)
    }
}