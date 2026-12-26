package com.example.golfpose.swing

import com.example.golfpose.pose.PoseFrame
import com.example.golfpose.sway.SwayState
import com.example.golfpose.sway.SwayTracker

/** Finds swings live without a saved setup. Each swing is measured against its own address position. */
class AutomaticSwingDetector(private val leftHanded: Boolean) {

    private val sides = SwayTracker(leftHanded)
    private val finder = SwingFinder()
    private val recent = ArrayDeque<PoseFrame>()
    private var bodyHeight: Float? = null
    private var measurement: SwingMeasurement? = null

    var state: SwayState = SwayState.NoSetup
        private set

    fun update(frame: PoseFrame, mirrored: Boolean): SwingSummary? {
        remember(frame)
        if (!finder.isFollowingSwing) bodyHeight = recentBodyHeight(frame.timeMs)
        val hands = bodyHeight?.let { frame.points?.hands(frame.timeMs, it, sides.targetSign(mirrored)) }
        val swing = finder.update(frame.timeMs, hands)
        val summary = swing?.let { measurement?.summarize(it) ?: SwingSummary(null, tempo = it.tempo) }
        state = follow(frame, mirrored) ?: stateBetweenSwings(frame)
        return summary
    }

    private fun follow(frame: PoseFrame, mirrored: Boolean): SwayState? {
        val addressMs = finder.addressMs
        if (addressMs == null) {
            measurement = null
            return null
        }
        val state = measurement?.follow(frame) ?: startMeasuring(addressMs, mirrored)
        // Walking away can look like a takeaway at first.
        return state.takeUnless { it is SwayState.Tracking && it.feetMoved }
    }

    private fun startMeasuring(addressMs: Long, mirrored: Boolean): SwayState {
        val started = SwingMeasurement(recent, addressMs, leftHanded, mirrored).also { measurement = it }
        return recent.filter { it.timeMs > addressMs }.map(started::follow).last()
    }

    private fun stateBetweenSwings(frame: PoseFrame) = when {
        frame.bodyHeight() == null -> SwayState.NoBody
        finder.isAtAddress -> SwayState.Ready
        else -> SwayState.NoSetup
    }

    private fun remember(frame: PoseFrame) {
        recent.addLast(frame)
        while (recent.first().timeMs < frame.timeMs - REMEMBER_MS) recent.removeFirst()
    }

    private fun recentBodyHeight(nowMs: Long) =
        median(recent.filter { it.timeMs >= nowMs - BODY_HEIGHT_MS }.mapNotNull { it.bodyHeight() })

    private companion object {
        const val REMEMBER_MS = 6_000L
        const val BODY_HEIGHT_MS = 1_000L
    }
}
