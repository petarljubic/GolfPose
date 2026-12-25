package com.example.golfpose

import kotlin.math.abs

/** One body point in image pixels, already rotated upright. */
data class BodyPoint(val x: Float, val y: Float, val visibility: Float)

sealed interface SwayState {
    /** No setup saved yet. */
    data object Idle : SwayState

    /** Ears or ankles are not visible. */
    data object NoBody : SwayState

    /** Time to walk into position. */
    data class Countdown(val seconds: Int) : SwayState

    /** Saving the setup position: stand still. */
    data object HoldStill : SwayState

    /**
     * @param back head movement away from the target, as a fraction of ear-to-ankle height.
     *             Negative means toward the target.
     * @param rise head movement up. Negative means down.
     */
    data class Tracking(
        val back: Float,
        val rise: Float,
        val feetMoved: Boolean,
        val warnSway: Boolean,
        val warnRise: Boolean,
        val targetX: Float,
        val targetY: Float,
        val bodyHeight: Float,
    ) : SwayState
}

/**
 * Compares the head with its saved setup position. The head is measured relative to the ankles,
 * so small camera movements cancel out. Has no Android dependencies, so it can be unit tested.
 *
 * Not thread safe: call everything from one thread.
 */
class SwayTracker(
    private val leftHanded: Boolean = false,
    private val maxBack: Float = 0.10f,
    private val maxRise: Float = 0.05f,
    private val countdownMs: Long = 5_000,
    private val captureMs: Long = 1_000,
) {
    private class Sample(
        val time: Long,
        /** Head position left or right of the ankles. */
        val dx: Float,
        val height: Float,
        val ankleX: Float,
        val ankleY: Float,
    )

    private var countdownEnd: Long? = null
    private val samples = ArrayDeque<Sample>()
    private var setup: Sample? = null
    private var smoothBack = 0f
    private var smoothRise = 0f
    private var swayFrames = 0
    private var riseFrames = 0

    fun startSetup(nowMs: Long) {
        setup = null
        samples.clear()
        countdownEnd = nowMs + countdownMs
    }

    fun reset() {
        setup = null
        samples.clear()
        countdownEnd = null
    }

    /**
     * 1 if the target is on the right of the image, -1 if on the left. Facing the camera,
     * a right-hander's target is on the right of an unmirrored image.
     */
    fun targetSign(mirrored: Boolean) = if (leftHanded != mirrored) -1f else 1f

    /**
     * @param points the 33 pose landmarks, or null if nobody was found
     * @param mirrored true for the front camera, whose image is flipped
     */
    fun update(points: List<BodyPoint>?, nowMs: Long, mirrored: Boolean): SwayState {
        val end = countdownEnd
        if (end != null && nowMs < end) {
            return SwayState.Countdown(((end - nowMs + 999) / 1000).toInt())
        }
        if (end == null && setup == null) return SwayState.Idle

        val now = points?.let { measure(it, nowMs) } ?: run {
            samples.clear()
            return SwayState.NoBody
        }
        val base = setup ?: return capture(now)
        return compare(base, now, mirrored)
    }

    private fun capture(now: Sample): SwayState {
        samples.addLast(now)
        val h = now.height
        val moved = samples.maxOf { it.dx } - samples.minOf { it.dx } > MAX_SETUP_MOVEMENT * h ||
            samples.maxOf { it.height } - samples.minOf { it.height } > MAX_SETUP_MOVEMENT * h
        if (moved) {
            samples.clear()
            samples.addLast(now)
        }
        if (now.time - samples.first().time >= captureMs && samples.size >= MIN_SETUP_FRAMES) {
            setup = Sample(
                now.time,
                samples.map { it.dx }.median(),
                samples.map { it.height }.median(),
                samples.map { it.ankleX }.median(),
                samples.map { it.ankleY }.median(),
            )
            countdownEnd = null
            samples.clear()
            smoothBack = 0f
            smoothRise = 0f
            swayFrames = 0
            riseFrames = 0
        }
        return SwayState.HoldStill
    }

    private fun compare(base: Sample, now: Sample, mirrored: Boolean): SwayState {
        val back = -targetSign(mirrored) * (now.dx - base.dx) / base.height
        val rise = (now.height - base.height) / base.height
        smoothBack += SMOOTHING * (back - smoothBack)
        smoothRise += SMOOTHING * (rise - smoothRise)

        val feetMoved = abs(now.ankleX - base.ankleX) > MAX_FEET_MOVEMENT * base.height
        swayFrames = if (!feetMoved && smoothBack > maxBack) swayFrames + 1 else 0
        riseFrames = if (!feetMoved && smoothRise > maxRise) riseFrames + 1 else 0

        return SwayState.Tracking(
            back = smoothBack,
            rise = smoothRise,
            feetMoved = feetMoved,
            warnSway = swayFrames >= WARN_FRAMES,
            warnRise = riseFrames >= WARN_FRAMES,
            targetX = now.ankleX + base.dx,
            targetY = now.ankleY - base.height,
            bodyHeight = base.height,
        )
    }

    private fun measure(p: List<BodyPoint>, time: Long): Sample? {
        if (p.size <= RIGHT_ANKLE) return null
        val used = listOf(p[LEFT_EAR], p[RIGHT_EAR], p[LEFT_ANKLE], p[RIGHT_ANKLE])
        if (used.any { it.visibility < MIN_VISIBILITY }) return null
        val earX = (used[0].x + used[1].x) / 2
        val earY = (used[0].y + used[1].y) / 2
        val ankleX = (used[2].x + used[3].x) / 2
        val ankleY = (used[2].y + used[3].y) / 2
        val height = ankleY - earY
        if (height <= 0f) return null
        return Sample(time, earX - ankleX, height, ankleX, ankleY)
    }

    private fun List<Float>.median() = sorted()[size / 2]

    private companion object {
        const val LEFT_EAR = 7
        const val RIGHT_EAR = 8
        const val LEFT_ANKLE = 27
        const val RIGHT_ANKLE = 28
        const val MIN_VISIBILITY = 0.5f
        const val MAX_SETUP_MOVEMENT = 0.03f
        const val MIN_SETUP_FRAMES = 5
        const val MAX_FEET_MOVEMENT = 0.15f
        const val SMOOTHING = 0.6f
        const val WARN_FRAMES = 2
    }
}
