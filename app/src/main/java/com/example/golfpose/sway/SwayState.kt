package com.example.golfpose.sway

sealed interface SwayState {
    data object NoSetup : SwayState

    data object NoBody : SwayState

    /** Standing still at the ball, so the next swing can be measured. */
    data object Ready : SwayState

    data class Countdown(val seconds: Int) : SwayState

    data object HoldStill : SwayState

    data class Tracking(
        val awayFromTarget: Float,
        val rise: Float,
        val feetMoved: Boolean,
        val warnSway: Boolean,
        val warnRise: Boolean,
        val targetX: Float,
        val targetY: Float,
        val bodyHeight: Float,
        /** Null when the hips are hidden. They never cause a warning. */
        val hipsAwayFromTarget: Float? = null,
    ) : SwayState {
        val isWarning get() = warnSway || warnRise
    }
}
