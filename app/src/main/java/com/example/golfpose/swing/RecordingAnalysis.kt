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

    val addresses = swings.map { it.setupTimes() }
    return RecordingAnalysis(
        swings.map { RecordedSwing(it, measureHead(frames, it, leftHanded)) },
        RecordingProblem.FILMED_FROM_THE_SIDE.takeIf { isFilmedFromTheSide(frames, addresses, bodyHeight) },
    )
}

private fun findSwings(frames: List<PoseFrame>, bodyHeight: Float, targetSign: Float): List<SwingTimes> {
    fun find(finder: SwingFinder, part: List<PoseFrame>) = part.mapNotNull {
        finder.update(it.timeMs, it.points?.hands(it.timeMs, bodyHeight, targetSign))
    }
    val swings = find(SwingFinder(), frames)

    // People often trim a video to just before the swing, which leaves no pause to find.
    val firstAddress = swings.firstOrNull()?.addressMs ?: Long.MAX_VALUE
    val opening = find(SwingFinder(startsAtAddress = true), frames.takeWhile { it.timeMs < firstAddress })
    return opening.take(1) + swings
}

private fun measureHead(frames: List<PoseFrame>, swing: SwingTimes, leftHanded: Boolean): HeadSummary? {
    val setupTimes = swing.setupTimes()
    val setupStart = frames.first { it.timeMs in setupTimes }.timeMs
    val captureMs = minOf(SETUP_CAPTURE_MS, swing.addressMs - setupStart - ONE_FRAME_MS)
    if (captureMs < MIN_SETUP_CAPTURE_MS) return null

    val tracker = SwayTracker(leftHanded, countdownMs = 0, captureMs = captureMs)
    tracker.startSetup(setupStart)
    fun states(times: LongRange) = frames.filter { it.timeMs in times }
        .map { it.timeMs to tracker.update(it.points, it.timeMs, mirrored = false) }

    val setup = states(setupTimes)
    if (setup.lastOrNull()?.second !is SwayState.Tracking) return null

    val head = HeadRecorder()
    states(swing.addressMs + 1..swing.impactMs).forEach { (time, state) -> head.add(time, state) }
    return head.summarize(swing)
}

private fun SwingTimes.setupTimes() = addressMs - ADDRESS_MS..addressMs

/** Uses the address positions if there are any, because the shoulders turn during a swing. */
private fun isFilmedFromTheSide(
    frames: List<PoseFrame>,
    addresses: List<LongRange>,
    bodyHeight: Float,
): Boolean {
    val atAddress = frames.filter { frame ->
        if (addresses.isEmpty()) frame.hasLowHands(bodyHeight) else addresses.any { frame.timeMs in it }
    }
    val shoulderWidth = median(atAddress.mapNotNull { it.shoulderWidth() }) ?: return false
    return shoulderWidth < MIN_FACE_ON_SHOULDER_WIDTH * bodyHeight
}

private fun PoseFrame.hasLowHands(bodyHeight: Float) =
    points?.hands(timeMs, bodyHeight, targetSign = 1f)?.let { it.up < MAX_ADDRESS_HEIGHT } == true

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
private const val MIN_SETUP_CAPTURE_MS = 130L
private const val ONE_FRAME_MS = 34L
private const val MIN_FACE_ON_SHOULDER_WIDTH = 0.12f
