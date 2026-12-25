package com.example.golfpose

import kotlin.math.abs
import kotlin.math.hypot

enum class SwingPhase { BACKSWING, TOP, DOWNSWING, IMPACT }

/** The largest head movement in one direction pair, and when it happened. */
data class HeadPeak(val value: Float, val phase: SwingPhase)

/**
 * Head movement from the takeaway to impact. Signs match [SwayState.Tracking].
 *
 * @param back sideways peak, or null if the head was not visible for long enough
 * @param rise vertical peak, null in the same case
 * @param tooMuch true if a sway or rise warning was active before impact
 */
data class SwingSummary(
    val back: HeadPeak?,
    val rise: HeadPeak?,
    val tooMuch: Boolean,
)

/**
 * Finds full swings from the path of the hands: still and low at address, up on the side away
 * from the target, quickly down past the address position, then up on the target side.
 * Impact is estimated as the moment the hands pass their address position.
 *
 * Distances are fractions of the ear-to-ankle height at setup. Has no Android dependencies.
 *
 * Not thread safe: call everything from one thread.
 */
class SwingDetector {

    /** Hands relative to the ankles: [toward] the target and [up]. */
    private class Hands(val time: Long, val toward: Float, val up: Float)

    private class HeadSample(val time: Long, val state: SwayState.Tracking)

    private class Swing(val address: Hands) {
        val head = mutableListOf<HeadSample>()
        var peakUp = address.up
        var topTime = address.time
        var impactTime: Long? = null
        var framesAfterImpact = 0
        val isLifted get() = peakUp - address.up >= MIN_LIFT
    }

    private var bodyHeight: Float? = null
    private val recent = ArrayDeque<Hands>()
    private var address: Hands? = null
    private var last: Hands? = null
    private var swing: Swing? = null

    /** Call when a new setup starts or the camera changes. */
    fun reset() {
        bodyHeight = null
        last = null
        cancelSwing()
    }

    /**
     * @param targetSign 1 if the target is on the right of the image, -1 if on the left
     * @return a summary on the frame that completes a swing, otherwise null
     */
    fun update(
        points: List<BodyPoint>?,
        nowMs: Long,
        targetSign: Float,
        state: SwayState,
    ): SwingSummary? {
        if (state is SwayState.Tracking) bodyHeight = state.bodyHeight
        val height = bodyHeight ?: return null

        // The hands are often hidden in the follow-through, so check this without needing them.
        swing?.let { s ->
            val impact = s.impactTime
            if (impact != null && nowMs - impact > MAX_FOLLOW_THROUGH_MS) {
                val hidden = s.framesAfterImpact == 0
                cancelSwing()
                return if (hidden) summarize(s, impact) else null
            }
        }

        val hands = points?.let { measure(it, nowMs, height, targetSign) } ?: return null
        val previous = last?.takeIf { nowMs - it.time <= MAX_GAP_MS }
        last = hands
        if (previous == null && swing?.impactTime == null) cancelSwing()

        val s = swing ?: findTakeaway(hands) ?: return null
        val impact = s.impactTime
        if (impact != null) {
            s.framesAfterImpact++
        } else {
            if (state is SwayState.Tracking && !state.feetMoved) {
                s.head += HeadSample(nowMs, state)
            }
            if (previous == null || !followToImpact(s, previous, hands)) return null
        }

        val finished = hands.toward > s.address.toward && hands.up - s.address.up >= MIN_LIFT
        if (!finished) return null
        cancelSwing()
        return summarize(s, checkNotNull(s.impactTime))
    }

    /** Remembers where the hands rest, and starts a swing when they leave that place. */
    private fun findTakeaway(hands: Hands): Swing? {
        recent.addLast(hands)
        while (recent.size > 2 && recent[1].time <= hands.time - STILL_MS) recent.removeFirst()
        val still = hands.time - recent.first().time >= STILL_MS &&
            recent.maxOf { it.toward } - recent.minOf { it.toward } < MAX_STILL_MOVEMENT &&
            recent.maxOf { it.up } - recent.minOf { it.up } < MAX_STILL_MOVEMENT
        if (still) {
            // Still but high is not an address position, for example resting the club on a shoulder.
            address = hands.takeIf { it.up < MAX_ADDRESS_HEIGHT }
            return null
        }
        val a = address ?: return null
        if (distance(hands, a) < TAKEAWAY_DISTANCE) return null
        if (hands.toward > a.toward + TAKEAWAY_DISTANCE) {
            cancelSwing()
            return null
        }
        return Swing(a).also { swing = it }
    }

    /** Returns true on the frame where the hands pass the address position on the way down. */
    private fun followToImpact(s: Swing, previous: Hands, hands: Hands): Boolean {
        val a = s.address
        if (hands.toward < a.toward) {
            s.peakUp = maxOf(s.peakUp, hands.up)
            // The last moment near the highest point, so a pause at the top is allowed.
            if (hands.up >= s.peakUp - TOP_TOLERANCE) s.topTime = hands.time
        }

        if (previous.toward < a.toward && hands.toward >= a.toward) {
            // Few frames are captured in a fast downswing, so estimate the point between two.
            val part = (a.toward - previous.toward) / (hands.toward - previous.toward)
            val up = previous.up + part * (hands.up - previous.up)
            val time = previous.time + (part * (hands.time - previous.time)).toLong()
            val isSwing = s.isLifted &&
                up - a.up < MAX_IMPACT_HEIGHT &&
                time - s.topTime <= MAX_DOWNSWING_MS
            if (isSwing) s.impactTime = time else cancelSwing()
            return isSwing
        }

        if (!s.isLifted && distance(hands, a) < MAX_STILL_MOVEMENT) {
            // A waggle: the hands came back, so the address position is still good.
            swing = null
            recent.clear()
        } else if (
            hands.time - a.time > MAX_BACKSWING_MS ||
            s.isLifted && hands.time - s.topTime > MAX_DOWNSWING_MS
        ) {
            cancelSwing()
        }
        return false
    }

    private fun cancelSwing() {
        swing = null
        address = null
        recent.clear()
    }

    private fun summarize(s: Swing, impactTime: Long): SwingSummary {
        // After impact the head should turn and rise, so that movement is not counted.
        val head = s.head.filter { it.time <= impactTime }
        if (head.size < MIN_HEAD_FRAMES) return SwingSummary(null, null, tooMuch = false)

        val swayed = head.any { it.state.warnSway }
        val rose = head.any { it.state.warnRise }
        // If there was a warning, show the movement that caused it, even if the opposite was larger.
        val back = if (swayed) head.maxBy { it.state.back } else head.maxBy { abs(it.state.back) }
        val rise = if (rose) head.maxBy { it.state.rise } else head.maxBy { abs(it.state.rise) }
        return SwingSummary(
            back = HeadPeak(back.state.back, phase(back.time, s.topTime, impactTime)),
            rise = HeadPeak(rise.state.rise, phase(rise.time, s.topTime, impactTime)),
            tooMuch = swayed || rose,
        )
    }

    private fun phase(time: Long, topTime: Long, impactTime: Long) = when {
        impactTime - time <= IMPACT_WINDOW_MS -> SwingPhase.IMPACT
        abs(time - topTime) <= TOP_WINDOW_MS -> SwingPhase.TOP
        time < topTime -> SwingPhase.BACKSWING
        else -> SwingPhase.DOWNSWING
    }

    private fun measure(p: List<BodyPoint>, time: Long, height: Float, targetSign: Float): Hands? {
        if (p.size <= RIGHT_ANKLE) return null
        val ankles = listOf(p[LEFT_ANKLE], p[RIGHT_ANKLE])
        if (ankles.any { it.visibility < MIN_VISIBILITY }) return null
        // Both hands hold the club, so one visible wrist is enough.
        val wrists = listOf(p[LEFT_WRIST], p[RIGHT_WRIST]).filter { it.visibility >= MIN_VISIBILITY }
        if (wrists.isEmpty()) return null
        val x = wrists.map { it.x }.average() - ankles.map { it.x }.average()
        val y = ankles.map { it.y }.average() - wrists.map { it.y }.average()
        return Hands(time, targetSign * x.toFloat() / height, y.toFloat() / height)
    }

    private fun distance(a: Hands, b: Hands) = hypot(a.toward - b.toward, a.up - b.up)

    private companion object {
        const val LEFT_WRIST = 15
        const val RIGHT_WRIST = 16
        const val LEFT_ANKLE = 27
        const val RIGHT_ANKLE = 28
        const val MIN_VISIBILITY = 0.5f
        const val STILL_MS = 400L
        const val MAX_STILL_MOVEMENT = 0.05f
        const val MAX_ADDRESS_HEIGHT = 0.65f
        const val TAKEAWAY_DISTANCE = 0.10f
        /** How far the hands must rise on both sides. Chips and short pitches stay below this. */
        const val MIN_LIFT = 0.25f
        const val TOP_TOLERANCE = 0.03f
        const val MAX_IMPACT_HEIGHT = 0.35f
        const val MAX_BACKSWING_MS = 5_000L
        /** Slower than this is a rehearsal, not a swing. */
        const val MAX_DOWNSWING_MS = 600L
        const val MAX_FOLLOW_THROUGH_MS = 1_000L
        const val MAX_GAP_MS = 500L
        const val MIN_HEAD_FRAMES = 3
        const val TOP_WINDOW_MS = 100L
        const val IMPACT_WINDOW_MS = 60L
    }
}
