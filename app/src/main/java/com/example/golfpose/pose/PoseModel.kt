package com.example.golfpose.pose

import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker.PoseLandmarkerOptions
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult

internal fun poseOptions(mode: RunningMode): PoseLandmarkerOptions.Builder =
    PoseLandmarkerOptions.builder()
        .setBaseOptions(BaseOptions.builder().setModelAssetPath("pose_landmarker_full.task").build())
        .setRunningMode(mode)
        .setNumPoses(1)

internal fun PoseLandmarkerResult.toPoseFrame(width: Int, height: Int): PoseFrame {
    val points = landmarks().firstOrNull()?.map {
        BodyPoint(it.x() * width, it.y() * height, it.visibility().orElse(0f))
    }
    return PoseFrame(points, width, height, timestampMs())
}
