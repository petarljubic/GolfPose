package com.example.golfpose.swing

/** With [startsAtAddress], the first position counts as the address even without a long enough pause. */
internal class AddressFinder(private var startsAtAddress: Boolean = false) {

    private val recent = ArrayDeque<Hands>()
    private var address: Hands? = null
    private var opening: Hands? = null

    val isAtAddress get() = address != null

    fun reset() {
        recent.clear()
        address = null
        opening = null
    }

    fun keepAddressAfterWaggle() = recent.clear()

    fun addressIfTakeawayStarted(hands: Hands): Hands? {
        remember(hands)
        followOpening(hands)
        if (isStill()) {
            address = hands.takeIf(::isLowEnoughForAddress)
            return null
        }
        val start = address ?: return null
        if (hands.distanceTo(start) < TAKEAWAY_DISTANCE) return null
        if (hands.toward > start.toward + TAKEAWAY_DISTANCE) {
            reset()
            return null
        }
        return start
    }

    private fun remember(hands: Hands) {
        val previous = recent.lastOrNull()
        if (previous != null && hands.time - previous.time > MAX_UNSEEN_HANDS_MS) reset()
        recent.addLast(hands)
        while (recent.size > 2 && recent[1].time <= hands.time - STILL_MS) recent.removeFirst()
    }

    private fun followOpening(hands: Hands) {
        if (startsAtAddress) {
            startsAtAddress = false
            opening = hands.takeIf(::isLowEnoughForAddress)
        }
        val start = opening ?: return
        if (hands.distanceTo(start) < MAX_STILL_MOVEMENT) {
            address = Hands(hands.time, start.toward, start.up)
        } else {
            opening = null
        }
    }

    private fun isLowEnoughForAddress(hands: Hands) = hands.up < MAX_ADDRESS_HEIGHT

    private fun isStill() = recent.last().time - recent.first().time >= STILL_MS &&
        spread { it.toward } < MAX_STILL_MOVEMENT &&
        spread { it.up } < MAX_STILL_MOVEMENT

    private fun spread(value: (Hands) -> Float) = recent.maxOf(value) - recent.minOf(value)

    private companion object {
        const val STILL_MS = 400L
        const val TAKEAWAY_DISTANCE = 0.10f
    }
}

internal const val MAX_ADDRESS_HEIGHT = 0.65f

internal const val MAX_STILL_MOVEMENT = 0.05f

internal const val MAX_UNSEEN_HANDS_MS = 500L
