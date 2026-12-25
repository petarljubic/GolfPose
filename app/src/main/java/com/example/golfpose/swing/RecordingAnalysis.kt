package com.example.golfpose.swing

import com.example.golfpose.pose.MediaPipeLandmark
import com.example.golfpose.pose.PoseFrame
import com.example.golfpose.pose.anklesOrNull
import com.example.golfpose.pose.earsOrNull
import com.example.golfpose.sway.SwayState
import com.example.golfpose.sway.SwayTracker
import kotlin.math.abs

data class RecordedSwing(val times: SwingTimes, val head: HeadSummary?)

enum class RecordingProblem { BODY_NOT_VISIBLE, FILMED_FROM_THE_SIDE }

data class RecordingAnalysis(val swings: List<RecordedSwing>, val problem: RecordingProblem? = null)

/** Finds swings in a finished recording. Each swing is measured against its own address position. */
fun analyzeRecording(frames: List<PoseFrame>): RecordingAnalysis {
    val bodyHeight = median(frames.mapNotNull { it.bodyHeight() })
        ?: return RecordingAnalysis(emptyList(), RecordingProblem.BODY_NOT_VISIBLE)

    // Only the golfer's real side has the backswing before the downswing. This also covers mirrored videos.
    val (leftHanded, swings) = listOf(false, true)
        .map { it to findSwings(frames, bodyHeight, SwayTracker(it).targetSign(mirrored = false)) }
        .maxBy { (_, swings) -> swings.size }

    return RecordingAnalysis(
        swings.map { RecordedSwing(it, measureHead(frames, it, leftHanded)) },
        RecordingProblem.FILMED_FROM_THE_SIDE.takeIf { isFilmedFromTheSide(frames, bodyHeight) },
    )
}

private fun findSwings(frames: List<PoseFrame>, bodyHeight: Float, targetSign: Float): List<SwingTimes> {
    val finder = SwingFinder()
    return frames.mapNotNull {
        finder.update(it.timeMs, it.points?.hands(it.timeMs, bodyHeight, targetSign))
    }
}

private fun measureHead(frames: List<PoseFrame>, swing: SwingTimes, leftHanded: Boolean): HeadSummary? {
    val setupStart = swing.addressMs - ADDRESS_MS
    val tracker = SwayTracker(leftHanded, countdownMs = 0, captureMs = SETUP_CAPTURE_MS)
    tracker.startSetup(setupStart)
    fun states(times: LongRange) = frames.filter { it.timeMs in times }
        .map { it.timeMs to tracker.update(it.points, it.timeMs, mirrored = false) }

    val setup = states(setupStart..swing.addressMs)
    if (setup.lastOrNull()?.second !is SwayState.Tracking) return null

    val head = HeadRecorder()
    states(swing.addressMs + 1..swing.impactMs).forEach { (time, state) -> head.add(time, state) }
    return head.summarize(swing)
}

private fun isFilmedFromTheSide(frames: List<PoseFrame>, bodyHeight: Float): Boolean {
    val shoulderWidth = median(frames.mapNotNull { it.shoulderWidth() }) ?: return false
    return shoulderWidth < MIN_FACE_ON_SHOULDER_WIDTH * bodyHeight
}

private fun PoseFrame.bodyHeight(): Float? {
    val ears = points?.earsOrNull() ?: return null
    val ankles = points.anklesOrNull() ?: return null
    return (ankles.y - ears.y).takeIf { it > 0f }
}

private fun PoseFrame.shoulderWidth(): Float? {
    val left = points?.getOrNull(MediaPipeLandmark.LEFT_SHOULDER)?.takeIf { it.isVisible } ?: return null
    val right = points.getOrNull(MediaPipeLandmark.RIGHT_SHOULDER)?.takeIf { it.isVisible } ?: return null
    return abs(left.x - right.x)
}

private fun median(values: List<Float>) = values.sorted().getOrNull(values.size / 2)

private const val ADDRESS_MS = 400L
private const val SETUP_CAPTURE_MS = 250L
private const val MIN_FACE_ON_SHOULDER_WIDTH = 0.12f
