package com.example.golfpose.swing

internal class SwingFinder(startsAtAddress: Boolean = false) {

    private val addressFinder = AddressFinder(startsAtAddress)
    private var attempt: SwingAttempt? = null
    private val path = ArrayDeque<Hands>()

    val isFollowingSwing get() = attempt != null

    /** When the swing that is being followed left its address position. */
    val addressMs get() = attempt?.addressMs

    val isAtAddress get() = attempt == null && addressFinder.isAtAddress

    fun reset() {
        attempt = null
        addressFinder.reset()
        path.clear()
    }

    fun update(timeMs: Long, hands: Hands?): SwingTimes? {
        attempt?.let { handle(it, it.checkFollowThroughTimeout(timeMs)) }?.let { return it }
        if (hands == null) return null
        remember(hands)
        val current = attempt
        if (current == null) {
            lookForTakeaway(hands)
            return null
        }
        return handle(current, current.follow(hands))
    }

    private fun remember(hands: Hands) {
        path.addLast(hands)
        while (path.first().time < hands.time - REMEMBER_MS) path.removeFirst()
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
                val times = swing.times(path)
                reset()
                return times
            }
        }
        return null
    }

    private companion object {
        /** Longer than the slowest swing that counts, with its follow-through. */
        const val REMEMBER_MS = 7_000L
    }
}
