package com.example.golfpose.swing

import com.example.golfpose.pose.PoseFrame
import com.example.golfpose.sway.SwayState

class SwingDetector {

    private val addressFinder = AddressFinder()
    private var bodyHeight: Float? = null
    private var attempt: SwingAttempt? = null
    private var head = HeadRecorder()

    fun reset() {
        bodyHeight = null
        forgetSwing()
    }

    fun update(frame: PoseFrame, targetSign: Float, state: SwayState): SwingSummary? {
        if (state is SwayState.Tracking) bodyHeight = state.bodyHeight
        val height = bodyHeight ?: return null

        attempt?.let { handle(it, it.checkFollowThroughTimeout(frame.timeMs)) }?.let { return it }

        val hands = frame.points?.hands(frame.timeMs, height, targetSign) ?: return null
        val current = attempt ?: return lookForTakeaway(hands)
        head.add(frame.timeMs, state)
        return handle(current, current.follow(hands))
    }

    private fun lookForTakeaway(hands: Hands): SwingSummary? {
        val address = addressFinder.addressIfTakeawayStarted(hands) ?: return null
        attempt = SwingAttempt(address, hands)
        head = HeadRecorder()
        return null
    }

    private fun handle(swing: SwingAttempt, progress: SwingProgress): SwingSummary? {
        when (progress) {
            SwingProgress.ONGOING -> Unit
            SwingProgress.WAGGLE -> {
                attempt = null
                addressFinder.keepAddressAfterWaggle()
            }
            SwingProgress.CANCELLED -> forgetSwing()
            SwingProgress.COMPLETE -> {
                forgetSwing()
                return SwingSummary(head.summarize(swing.lastTimeNearTop, checkNotNull(swing.impactTime)))
            }
        }
        return null
    }

    private fun forgetSwing() {
        attempt = null
        addressFinder.reset()
    }
}
