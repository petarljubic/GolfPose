package com.example.golfpose.swing

import com.example.golfpose.sway.SwayState
import kotlin.math.abs

internal class HeadRecorder {

    private class Sample(val time: Long, val state: SwayState.Tracking)

    private val samples = mutableListOf<Sample>()

    fun reset() = samples.clear()

    fun add(time: Long, state: SwayState) {
        if (state is SwayState.Tracking && !state.feetMoved) samples += Sample(time, state)
    }

    fun summarize(swing: SwingTimes): HeadSummary? {
        val untilImpact = samples.filter { it.time <= swing.impactMs }
        if (untilImpact.size < MIN_FRAMES) return null

        val swayed = untilImpact.any { it.state.warnSway }
        val rose = untilImpact.any { it.state.warnRise }
        val away = untilImpact.peakSample(swayed) { it.awayFromTarget }
        val rise = untilImpact.peakSample(rose) { it.rise }
        return HeadSummary(
            awayFromTarget = HeadPeak(away.state.awayFromTarget, phase(away.time, swing)),
            rise = HeadPeak(rise.state.rise, phase(rise.time, swing)),
            tooMuch = swayed || rose,
        )
    }

    private fun List<Sample>.peakSample(
        causedWarning: Boolean,
        value: (SwayState.Tracking) -> Float,
    ) = if (causedWarning) largestInWarningDirection(value) else largestInAnyDirection(value)

    private fun List<Sample>.largestInWarningDirection(value: (SwayState.Tracking) -> Float) =
        maxBy { value(it.state) }

    private fun List<Sample>.largestInAnyDirection(value: (SwayState.Tracking) -> Float) =
        maxBy { abs(value(it.state)) }

    private fun phase(time: Long, swing: SwingTimes) = when {
        swing.impactMs - time <= IMPACT_WINDOW_MS -> SwingPhase.IMPACT
        abs(time - swing.topMs) <= TOP_WINDOW_MS -> SwingPhase.TOP
        time < swing.topMs -> SwingPhase.BACKSWING
        else -> SwingPhase.DOWNSWING
    }

    private companion object {
        const val MIN_FRAMES = 3
        const val TOP_WINDOW_MS = 100L
        const val IMPACT_WINDOW_MS = 60L
    }
}
