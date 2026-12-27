package com.example.golfpose.swing

import com.example.golfpose.pose.PoseFrame
import com.example.golfpose.pose.earsOrNull
import com.example.golfpose.sway.SwayState
import kotlin.math.abs

internal class HeadRecorder {

    private val samples = mutableListOf<HeadSample>()

    fun reset() = samples.clear()

    fun add(frame: PoseFrame, state: SwayState) {
        if (state !is SwayState.Tracking || state.feetMoved) return
        samples += HeadSample(frame.timeMs, state, frame.points?.earsOrNull())
    }

    fun summarize(swing: SwingTimes): SwingSummary {
        val untilImpact = samples.filter { it.time <= swing.impactMs }
        if (untilImpact.size < MIN_FRAMES) {
            return SwingSummary(null, keyMoments(swing, samples, faultMs = null), swing.tempo)
        }

        val swayed = untilImpact.any { it.state.warnSway }
        val rose = untilImpact.any { it.state.warnRise }
        val away = untilImpact.peakSample(swayed) { it.awayFromTarget }
        val rise = untilImpact.peakSample(rose) { it.rise }
        val summary = HeadSummary(
            awayFromTarget = HeadPeak(away.state.awayFromTarget, phase(away.time, swing)),
            rise = HeadPeak(rise.state.rise, phase(rise.time, swing)),
            tooMuch = swayed || rose,
            towardTarget = untilImpact.towardTarget(swing),
        )
        val faultMs = when (summary.mainFault()) {
            HeadFault.SWAY -> away.time
            HeadFault.LIFT -> rise.time
            null -> null
        }
        return SwingSummary(summary, keyMoments(swing, samples, faultMs), swing.tempo, samples.hipSlide(swing))
    }

    private fun List<HeadSample>.peakSample(
        causedWarning: Boolean,
        value: (SwayState.Tracking) -> Float,
    ) = if (causedWarning) largestInWarningDirection(value) else largestInAnyDirection(value)

    private fun List<HeadSample>.largestInWarningDirection(value: (SwayState.Tracking) -> Float) =
        maxBy { value(it.state) }

    private fun List<HeadSample>.largestInAnyDirection(value: (SwayState.Tracking) -> Float) =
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
