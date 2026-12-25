package com.example.golfpose.sway

internal class MovementAlarm(private val limit: Float) {

    var value = 0f
        private set
    private var framesOver = 0

    val isOn get() = framesOver >= MIN_FRAMES

    fun reset() {
        value = 0f
        framesOver = 0
    }

    fun update(measured: Float, enabled: Boolean) {
        value += SMOOTHING * (measured - value)
        framesOver = if (enabled && value > limit) framesOver + 1 else 0
    }

    private companion object {
        const val SMOOTHING = 0.6f
        const val MIN_FRAMES = 2
    }
}
