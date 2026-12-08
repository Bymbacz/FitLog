package com.example.fitlog.data.photo

import androidx.annotation.StringRes
import com.example.fitlog.R
import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseLandmark
import org.json.JSONObject
import kotlin.math.abs

data class PoseSignature(
    val shoulderCenterX: Float,
    val shoulderCenterY: Float,
    val shoulderWidth: Float,
    val torsoHeight: Float
) {
    fun toJson(): String = JSONObject().apply {
        put("sx", shoulderCenterX.toDouble())
        put("sy", shoulderCenterY.toDouble())
        put("sw", shoulderWidth.toDouble())
        put("th", torsoHeight.toDouble())
    }.toString()

    companion object {
        fun fromJson(raw: String?): PoseSignature? = runCatching {
            if (raw.isNullOrBlank()) return null
            val o = JSONObject(raw)
            PoseSignature(
                shoulderCenterX = o.getDouble("sx").toFloat(),
                shoulderCenterY = o.getDouble("sy").toFloat(),
                shoulderWidth = o.getDouble("sw").toFloat(),
                torsoHeight = o.getDouble("th").toFloat()
            )
        }.getOrNull()
    }
}

enum class PoseAlignmentStatus(@StringRes val messageRes: Int) {
    NO_BODY(R.string.session_pose_detecting),
    NO_REFERENCE(R.string.session_no_reference),
    STEP_BACK(R.string.session_pose_step_back),
    STEP_CLOSER(R.string.session_pose_step_closer),
    MOVE_LEFT(R.string.session_pose_move_left),
    MOVE_RIGHT(R.string.session_pose_move_right),
    MATCHED(R.string.session_pose_matched)
}

data class PoseFrameAnalysis(
    val signature: PoseSignature?,
    val status: PoseAlignmentStatus,
    val isHandRaisedGesture: Boolean
)

object PoseMatcher {

    fun analyze(
        pose: Pose,
        frameWidth: Int,
        frameHeight: Int,
        isFrontCamera: Boolean,
        reference: PoseSignature?
    ): PoseFrameAnalysis {
        if (frameWidth <= 0 || frameHeight <= 0) {
            return PoseFrameAnalysis(null, PoseAlignmentStatus.NO_BODY, false)
        }

        val leftShoulder = pose.getPoseLandmark(PoseLandmark.LEFT_SHOULDER)
        val rightShoulder = pose.getPoseLandmark(PoseLandmark.RIGHT_SHOULDER)
        val leftHip = pose.getPoseLandmark(PoseLandmark.LEFT_HIP)
        val rightHip = pose.getPoseLandmark(PoseLandmark.RIGHT_HIP)

        if (leftShoulder == null || rightShoulder == null ||
            leftShoulder.inFrameLikelihood < 0.6f || rightShoulder.inFrameLikelihood < 0.6f
        ) {
            return PoseFrameAnalysis(null, PoseAlignmentStatus.NO_BODY, false)
        }

        // Gest hands-free: nadgarstek wyraźnie powyżej nosa/barków
        val nose = pose.getPoseLandmark(PoseLandmark.NOSE)
        val rightWrist = pose.getPoseLandmark(PoseLandmark.RIGHT_WRIST)
        val leftWrist = pose.getPoseLandmark(PoseLandmark.LEFT_WRIST)
        val refHeadY = nose?.position?.y ?: minOf(leftShoulder.position.y, rightShoulder.position.y)
        val handRaised = listOfNotNull(rightWrist, leftWrist).any { wrist ->
            wrist.inFrameLikelihood > 0.65f && wrist.position.y < refHeadY - (frameHeight * 0.04f)
        }

        fun normX(px: Float): Float {
            val raw = (px / frameWidth.toFloat()).coerceIn(0f, 1f)
            return if (isFrontCamera) 1f - raw else raw
        }

        val lsx = normX(leftShoulder.position.x)
        val rsx = normX(rightShoulder.position.x)
        val lsy = (leftShoulder.position.y / frameHeight.toFloat()).coerceIn(0f, 1f)
        val rsy = (rightShoulder.position.y / frameHeight.toFloat()).coerceIn(0f, 1f)

        val shoulderCenterX = (lsx + rsx) / 2f
        val shoulderCenterY = (lsy + rsy) / 2f
        val shoulderWidth = abs(lsx - rsx).coerceAtLeast(0.02f)

        val torsoHeight = if (leftHip != null && rightHip != null &&
            leftHip.inFrameLikelihood > 0.5f && rightHip.inFrameLikelihood > 0.5f
        ) {
            val hipY = ((leftHip.position.y + rightHip.position.y) / 2f) / frameHeight.toFloat()
            abs(hipY - shoulderCenterY).coerceAtLeast(0.05f)
        } else {
            0.25f
        }

        val live = PoseSignature(shoulderCenterX, shoulderCenterY, shoulderWidth, torsoHeight)

        if (reference == null) {
            return PoseFrameAnalysis(live, PoseAlignmentStatus.NO_REFERENCE, handRaised)
        }

        val scaleRatio = if (reference.shoulderWidth < 0.09f) {
            live.torsoHeight / reference.torsoHeight.coerceAtLeast(0.05f)
        } else {
            live.shoulderWidth / reference.shoulderWidth.coerceAtLeast(0.05f)
        }

        val dx = live.shoulderCenterX - reference.shoulderCenterX

        val status = when {
            scaleRatio > 1.14f -> PoseAlignmentStatus.STEP_BACK
            scaleRatio < 0.86f -> PoseAlignmentStatus.STEP_CLOSER
            dx < -0.09f -> PoseAlignmentStatus.MOVE_RIGHT
            dx > 0.09f -> PoseAlignmentStatus.MOVE_LEFT
            else -> PoseAlignmentStatus.MATCHED
        }

        return PoseFrameAnalysis(live, status, handRaised)
    }
}