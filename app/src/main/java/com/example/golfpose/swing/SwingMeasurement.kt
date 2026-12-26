package com.example.golfpose.swing

import com.example.golfpose.pose.PoseFrame
import com.example.golfpose.sway.SwayState
import com.example.golfpose.sway.SwayTracker

/** Measures the head during one swing, against where it was just before the takeaway. */
internal class SwingMeasurement(
    frames: List<PoseFrame>,
    addressMs: Long,
    leftHanded: Boolean,
    private val mirrored: Boolean,
) {
    private val head = HeadRecorder()
    private val tracker = trackerWithSetup(frames.setupFrames(addressMs), addressMs, leftHanded)

    fun follow(frame: PoseFrame): SwayState {
        val state = tracker?.update(frame.points, frame.timeMs, mirrored) ?: return SwayState.NoSetup
        head.add(frame.timeMs, state)
        return state
    }

    fun summarize(swing: SwingTimes): HeadSummary? = if (tracker == null) null else head.summarize(swing)

    private fun trackerWithSetup(setup: List<PoseFrame>, addressMs: Long, leftHanded: Boolean): SwayTracker? {
        val start = setup.firstOrNull()?.timeMs ?: return null
        val captureMs = minOf(SETUP_CAPTURE_MS, addressMs - start - ONE_FRAME_MS)
        if (captureMs < MIN_SETUP_CAPTURE_MS) return null

        val tracker = SwayTracker(leftHanded, countdownMs = 0, captureMs = captureMs)
        tracker.startSetup(start)
        val states = setup.map { tracker.update(it.points, it.timeMs, mirrored) }
        return tracker.takeIf { states.last() is SwayState.Tracking }
    }

    private companion object {
        const val SETUP_CAPTURE_MS = 250L
        const val MIN_SETUP_CAPTURE_MS = 130L
        const val ONE_FRAME_MS = 34L
    }
}

/** Slow phones see too few frames in [ADDRESS_MS], so then it looks back a little further. */
private fun List<PoseFrame>.setupFrames(addressMs: Long): List<PoseFrame> {
    val before = filter { it.timeMs in addressMs - MAX_SETUP_MS..addressMs }
    val usual = before.filter { it.timeMs >= addressMs - ADDRESS_MS }
    return if (usual.size >= MIN_SETUP_FRAMES) usual else before.takeLast(MIN_SETUP_FRAMES)
}

internal const val ADDRESS_MS = 400L

private const val MAX_SETUP_MS = 800L

private const val MIN_SETUP_FRAMES = 7
