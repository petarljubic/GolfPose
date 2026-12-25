package com.example.golfpose.ui.video

import androidx.compose.ui.graphics.ImageBitmap
import com.example.golfpose.pose.PoseFrame
import com.example.golfpose.swing.RecordedSwing
import com.example.golfpose.swing.RecordingProblem

sealed interface VideoState {
    data object Empty : VideoState

    data class Analyzing(val progress: Float) : VideoState

    data class Failed(val reason: String) : VideoState

    data class NoSwings(val problem: RecordingProblem?) : VideoState

    data class Review(
        val swings: List<RecordedSwing>,
        val problem: RecordingProblem?,
        val selected: Int = 0,
        val timeMs: Long = swings.first().times.impactMs,
        val still: Still? = null,
    ) : VideoState {
        val swing get() = swings[selected]
    }
}

class Still(val image: ImageBitmap, val frame: PoseFrame)
