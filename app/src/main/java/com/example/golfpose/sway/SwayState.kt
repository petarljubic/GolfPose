package com.example.golfpose.sway

sealed interface SwayState {
    data object NoSetup : SwayState

    data object NoBody : SwayState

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
    ) : SwayState {
        val isWarning get() = warnSway || warnRise
    }
}
