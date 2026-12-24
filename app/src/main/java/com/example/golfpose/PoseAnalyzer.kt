package com.example.golfpose

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker

/** One analysed camera frame. [points] is null when nobody was found. */
class PoseFrame(
    val points: List<BodyPoint>?,
    val imageWidth: Int,
    val imageHeight: Int,
    val timeMs: Long,
)

/** Sends camera frames to MediaPipe. Callbacks arrive on a MediaPipe thread. */
class PoseAnalyzer(
    context: Context,
    private val mirrored: () -> Boolean,
    private val onFrame: (PoseFrame) -> Unit,
    private val onError: (Exception) -> Unit,
) : ImageAnalysis.Analyzer, AutoCloseable {

    private var lastTimeMs = 0L
    private var closed = false

    private val landmarker: PoseLandmarker = PoseLandmarker.createFromOptions(
        context,
        PoseLandmarker.PoseLandmarkerOptions.builder()
            .setBaseOptions(BaseOptions.builder().setModelAssetPath(MODEL).build())
            .setRunningMode(RunningMode.LIVE_STREAM)
            .setNumPoses(1)
            .setResultListener { result, image ->
                val w = image.width
                val h = image.height
                val points = result.landmarks().firstOrNull()?.map {
                    BodyPoint(it.x() * w, it.y() * h, it.visibility().orElse(0f))
                }
                onFrame(PoseFrame(points, w, h, result.timestampMs()))
            }
            .setErrorListener { onError(it) }
            .build(),
    )

    @Synchronized
    override fun analyze(image: ImageProxy) {
        val upright = image.use { if (closed) return else it.toUprightBitmap() }
        // MediaPipe needs strictly increasing timestamps.
        val time = maxOf(SystemClock.uptimeMillis(), lastTimeMs + 1)
        lastTimeMs = time
        try {
            landmarker.detectAsync(BitmapImageBuilder(upright).build(), time)
        } catch (e: RuntimeException) {
            onError(e)
        }
    }

    private fun ImageProxy.toUprightBitmap(): Bitmap {
        val source = toBitmap()
        val matrix = Matrix().apply {
            postRotate(imageInfo.rotationDegrees.toFloat())
            if (mirrored()) postScale(-1f, 1f)
        }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    @Synchronized
    override fun close() {
        if (closed) return
        closed = true
        landmarker.close()
    }

    companion object {
        const val MODEL = "pose_landmarker_full.task"
    }
}
