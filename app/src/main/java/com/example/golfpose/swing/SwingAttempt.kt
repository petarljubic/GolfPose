package com.example.golfpose.swing

internal enum class SwingProgress { ONGOING, WAGGLE, CANCELLED, COMPLETE }

internal class SwingAttempt(private val address: Hands, takeaway: Hands) {

    private var lastTimeNearTop = takeaway.time
    private var impactTime: Long? = null
    private var last = takeaway
    private var peakUp = takeaway.up
    private var seenAfterImpact = false

    val addressMs get() = address.time

    fun times(path: List<Hands>): SwingTimes {
        val impactMs = checkNotNull(impactTime)
        return SwingTimes(address.time, lastTimeNearTop, impactMs, measureTempo(path, address, impactMs))
    }

    fun follow(hands: Hands): SwingProgress {
        val previous = last
        last = hands
        if (impactTime == null) return beforeImpact(previous, hands)
        seenAfterImpact = true
        return checkFinish(hands)
    }

    fun checkFollowThroughTimeout(nowMs: Long): SwingProgress {
        val impact = impactTime ?: return SwingProgress.ONGOING
        return when {
            nowMs - impact <= MAX_FOLLOW_THROUGH_MS -> SwingProgress.ONGOING
            seenAfterImpact -> SwingProgress.CANCELLED
            else -> SwingProgress.COMPLETE
        }
    }

    private fun beforeImpact(previous: Hands, hands: Hands): SwingProgress {
        if (hands.time - previous.time > MAX_UNSEEN_HANDS_MS) return SwingProgress.CANCELLED
        updateTop(hands)
        return when {
            isAway(previous) && !isAway(hands) -> strike(previous, hands)
            isWaggle(hands) -> SwingProgress.WAGGLE
            isTooSlow(hands) -> SwingProgress.CANCELLED
            else -> SwingProgress.ONGOING
        }
    }

    private fun updateTop(hands: Hands) {
        if (!isAway(hands)) return
        peakUp = maxOf(peakUp, hands.up)
        if (hands.up >= peakUp - TOP_TOLERANCE) lastTimeNearTop = hands.time
    }

    private fun strike(previous: Hands, hands: Hands): SwingProgress {
        val impact = previous.crossing(address.toward, hands)
        if (!isDownswing(impact)) return SwingProgress.CANCELLED
        impactTime = impact.time
        return checkFinish(hands)
    }

    private fun checkFinish(hands: Hands) =
        if (!isAway(hands) && isLifted(hands.up)) SwingProgress.COMPLETE else SwingProgress.ONGOING

    private fun isAway(hands: Hands) = hands.toward < address.toward

    private fun isLifted(up: Float) = up - address.up >= MIN_FULL_SWING_LIFT

    private fun isDownswing(impact: Hands) = isLifted(peakUp) &&
        impact.up - address.up < MAX_IMPACT_HEIGHT &&
        impact.time - lastTimeNearTop <= MAX_FULL_SPEED_DOWNSWING_MS

    private fun isWaggle(hands: Hands) =
        !isLifted(peakUp) && hands.distanceTo(address) < MAX_STILL_MOVEMENT

    private fun isTooSlow(hands: Hands) = hands.time - address.time > MAX_BACKSWING_MS ||
        (isLifted(peakUp) && hands.time - lastTimeNearTop > MAX_FULL_SPEED_DOWNSWING_MS)

    private companion object {
        const val MIN_FULL_SWING_LIFT = 0.25f
        const val TOP_TOLERANCE = 0.03f
        const val MAX_IMPACT_HEIGHT = 0.35f
        const val MAX_BACKSWING_MS = 5_000L
        const val MAX_FULL_SPEED_DOWNSWING_MS = 600L
        const val MAX_FOLLOW_THROUGH_MS = 1_000L
    }
}
