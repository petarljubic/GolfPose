package com.example.golfpose.swing

import com.example.golfpose.pose.PoseFrame
import com.example.golfpose.sway.SwayState

/** Finds swings live, using the setup that the golfer saved. */
class SwingDetector {

    private val finder = SwingFinder()
    private val head = HeadRecorder()
    private var bodyHeight: Float? = null

    fun reset() {
        bodyHeight = null
        finder.reset()
        head.reset()
    }

    fun update(frame: PoseFrame, targetSign: Float, state: SwayState): SwingSummary? {
        if (state is SwayState.Tracking) bodyHeight = state.bodyHeight
        val height = bodyHeight ?: return null

        val hands = frame.points?.hands(frame.timeMs, height, targetSign)
        if (hands != null && finder.isFollowingSwing) head.add(frame.timeMs, state)
        val summary = finder.update(frame.timeMs, hands)?.let { SwingSummary(head.summarize(it)) }
        if (!finder.isFollowingSwing) head.reset()
        return summary
    }
}
