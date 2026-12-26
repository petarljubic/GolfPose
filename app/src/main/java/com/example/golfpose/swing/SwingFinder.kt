package com.example.golfpose.swing

internal class SwingFinder(startsAtAddress: Boolean = false) {

    private val addressFinder = AddressFinder(startsAtAddress)
    private var attempt: SwingAttempt? = null

    val isFollowingSwing get() = attempt != null

    /** When the swing that is being followed left its address position. */
    val addressMs get() = attempt?.addressMs

    val isAtAddress get() = attempt == null && addressFinder.isAtAddress

    fun reset() {
        attempt = null
        addressFinder.reset()
    }

    fun update(timeMs: Long, hands: Hands?): SwingTimes? {
        attempt?.let { handle(it, it.checkFollowThroughTimeout(timeMs)) }?.let { return it }
        if (hands == null) return null
        val current = attempt
        if (current == null) {
            lookForTakeaway(hands)
            return null
        }
        return handle(current, current.follow(hands))
    }

    private fun lookForTakeaway(hands: Hands) {
        val address = addressFinder.addressIfTakeawayStarted(hands) ?: return
        attempt = SwingAttempt(address, hands)
    }

    private fun handle(swing: SwingAttempt, progress: SwingProgress): SwingTimes? {
        when (progress) {
            SwingProgress.ONGOING -> Unit
            SwingProgress.WAGGLE -> {
                attempt = null
                addressFinder.keepAddressAfterWaggle()
            }
            SwingProgress.CANCELLED -> reset()
            SwingProgress.COMPLETE -> {
                reset()
                return swing.times()
            }
        }
        return null
    }
}
