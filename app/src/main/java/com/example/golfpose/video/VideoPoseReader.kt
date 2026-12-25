package com.example.golfpose.video

import android.content.Context
import android.media.Image
import android.net.Uri
import com.example.golfpose.pose.PoseFrame
import com.example.golfpose.pose.poseOptions
import com.example.golfpose.pose.toPoseFrame
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

class VideoPoseReader(private val context: Context) {

    /** Finds the body in every frame, up to about 60 frames per second. */
    suspend fun read(video: Uri, onProgress: (Float) -> Unit): List<PoseFrame> =
        withContext(Dispatchers.Default) {
            VideoDecoder(context, video).use { decoder ->
                PoseLandmarker.createFromOptions(context, poseOptions(RunningMode.VIDEO).build()).use { model ->
                    val frames = FrameCollector(model, decoder.rotationDegrees)
                    do {
                        ensureActive()
                        val hasMore = decoder.step { image, timeUs ->
                            frames.add(image, timeUs)
                            if (decoder.durationUs > 0) {
                                onProgress((timeUs.toFloat() / decoder.durationUs).coerceIn(0f, 1f))
                            }
                        }
                    } while (hasMore)
                    frames.found
                }
            }
        }
}

private class FrameCollector(private val model: PoseLandmarker, private val rotationDegrees: Int) {

    val found = mutableListOf<PoseFrame>()
    private var lastUs: Long? = null

    fun add(image: Image, timeUs: Long) {
        if (lastUs?.let { timeUs - it < MIN_GAP_US } == true) return
        lastUs = timeUs
        val upright = image.toSmallUprightBitmap(rotationDegrees)
        found += model.detectForVideo(BitmapImageBuilder(upright).build(), timeUs / 1_000)
            .toPoseFrame(upright.width, upright.height)
    }

    private companion object {
        const val MIN_GAP_US = 14_000L
    }
}
