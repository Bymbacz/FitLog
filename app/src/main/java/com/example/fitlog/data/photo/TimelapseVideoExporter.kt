package com.example.fitlog.data.photo

import android.content.Context
import android.content.Intent
import android.graphics.*
import android.media.ExifInterface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.fitlog.data.local.ProgressPhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max

class TimelapseVideoExporter(private val context: Context) {

    suspend fun exportToMp4(
        photosAsc: List<ProgressPhoto>,
        frameDurationMs: Long = 500L,
        onProgress: (current: Int, total: Int) -> Unit = { _, _ -> }
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            require(photosAsc.size >= 2) { "Wymagane co najmniej 2 zdjęcia" }

            val width = 720
            val height = 960
            val fps = 10
            val framesPerPhoto = ((frameDurationMs / 1000.0) * fps).toInt().coerceIn(2, 20)
            val frameDurationUs = 1_000_000L / fps

            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val outputFile = File(exportDir, "fitlog_timelapse_${LocalDate.now()}_${System.currentTimeMillis()}.mp4")

            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, 3_500_000)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = encoder.createInputSurface()
            encoder.start()

            val muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var trackIndex = -1
            var muxerStarted = false
            val bufferInfo = MediaCodec.BufferInfo()
            var writtenFrames = 0L

            val dateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())
            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(185, 13, 17, 23) }
            val dateTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 34f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val weightTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#2EE59D")
                textSize = 34f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val watermarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(170, 255, 255, 255)
                textSize = 24f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }

            fun drainEncoder(endOfStream: Boolean) {
                if (endOfStream) encoder.signalEndOfInputStream()
                while (true) {
                    val outputIndex = encoder.dequeueOutputBuffer(bufferInfo, 10_000L)
                    when {
                        outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                        }
                        outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxerStarted) {
                                trackIndex = muxer.addTrack(encoder.outputFormat)
                                muxer.start()
                                muxerStarted = true
                            }
                        }
                        outputIndex >= 0 -> {
                            val encodedData = encoder.getOutputBuffer(outputIndex)
                            if (encodedData != null && bufferInfo.size > 0) {
                                if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0 && muxerStarted) {
                                    encodedData.position(bufferInfo.offset)
                                    encodedData.limit(bufferInfo.offset + bufferInfo.size)
                                    bufferInfo.presentationTimeUs = writtenFrames * frameDurationUs
                                    writtenFrames++
                                    muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                                }
                            }
                            encoder.releaseOutputBuffer(outputIndex, false)
                            if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                        }
                    }
                }
            }

            try {
                photosAsc.forEachIndexed { idx, photo ->
                    onProgress(idx + 1, photosAsc.size)
                    val bitmap = loadCenterCroppedBitmap(photo, width, height) ?: return@forEachIndexed
                    val dateLabel = LocalDate.ofEpochDay(photo.dateEpochDay).format(dateFormatter)
                    val weightLabel = photo.weightAtTimeKg?.let { "%.1f kg".format(it) }

                    // Wypalamy klatkę z overlayem raz na bitmapie roboczej
                    val composed = bitmap.copy(Bitmap.Config.ARGB_8888, true)
                    bitmap.recycle()
                    val overlayCanvas = Canvas(composed)

                    val textBoundsDate = Rect()
                    dateTextPaint.getTextBounds(dateLabel, 0, dateLabel.length, textBoundsDate)
                    val weightWidth = weightLabel?.let { weightTextPaint.measureText(it) + 24f } ?: 0f
                    val pillW = textBoundsDate.width() + weightWidth + 56f
                    val pillRect = RectF(28f, height - 102f, 28f + pillW, height - 32f)

                    overlayCanvas.drawRoundRect(pillRect, 20f, 20f, pillPaint)
                    overlayCanvas.drawText(dateLabel, 54f, height - 56f, dateTextPaint)
                    if (weightLabel != null) {
                        overlayCanvas.drawText(
                            weightLabel,
                            54f + textBoundsDate.width() + 24f,
                            height - 56f,
                            weightTextPaint
                        )
                    }
                    overlayCanvas.drawText("FitLog", width - 110f, 52f, watermarkPaint)

                    repeat(framesPerPhoto) {
                        val surfaceCanvas = inputSurface.lockCanvas(null)
                        try {
                            surfaceCanvas.drawBitmap(composed, 0f, 0f, null)
                        } finally {
                            inputSurface.unlockCanvasAndPost(surfaceCanvas)
                        }
                        drainEncoder(endOfStream = false)
                    }
                    composed.recycle()
                }
                drainEncoder(endOfStream = true)
            } finally {
                runCatching { encoder.stop() }
                runCatching { encoder.release() }
                runCatching { inputSurface.release() }
                if (muxerStarted) {
                    runCatching { muxer.stop() }
                }
                runCatching { muxer.release() }
            }

            outputFile
        }
    }

    fun shareVideoFile(file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(
            Intent.createChooser(intent, "Udostępnij timelapse MP4").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }

    private fun loadCenterCroppedBitmap(photo: ProgressPhoto, targetW: Int, targetH: Int): Bitmap? {
        val raw = runCatching {
            if (photo.isExternalUri) {
                val uri = Uri.parse(photo.filePath)
                val decoded = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                    ?: return null
                val orientation = context.contentResolver.openInputStream(uri)?.use {
                    ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                } ?: ExifInterface.ORIENTATION_NORMAL
                rotateBitmapIfNeeded(decoded, orientation)
            } else {
                BitmapFactory.decodeFile(photo.filePath)
            }
        }.getOrNull() ?: return null

        val scale = max(targetW.toFloat() / raw.width, targetH.toFloat() / raw.height)
        val scaledW = raw.width * scale
        val scaledH = raw.height * scale
        val dx = (targetW - scaledW) / 2f
        val dy = (targetH - scaledH) / 2f

        val output = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(Color.BLACK)
        val matrix = Matrix().apply {
            postScale(scale, scale)
            postTranslate(dx, dy)
        }
        canvas.drawBitmap(raw, matrix, Paint(Paint.FILTER_BITMAP_FLAG))
        raw.recycle()
        return output
    }

    private fun rotateBitmapIfNeeded(bitmap: Bitmap, orientation: Int): Bitmap {
        val deg = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (deg == 0f) return bitmap
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(deg) }, true)
        bitmap.recycle()
        return rotated
    }
}