package com.example.golfpose.sway

import com.example.golfpose.pose.BodyPoint
import kotlin.math.abs

class SwayTracker(
    private val leftHanded: Boolean = false,
    maxBack: Float = MAX_HEAD_SWAY,
    maxRise: Float = MAX_HEAD_LIFT,
    private val countdownMs: Long = 5_000,
    captureMs: Long = 1_000,
) {
    private val capture = SetupCapture(captureMs)
    private var countdownEnd: Long? = null
    private var setup: BodyPosition? = null
    private val sway = MovementAlarm(maxBack)
    private val rise = MovementAlarm(maxRise)

    fun startSetup(nowMs: Long) {
        reset()
        countdownEnd = nowMs + countdownMs
    }

    fun reset() {
        setup = null
        countdownEnd = null
        capture.reset()
        sway.reset()
        rise.reset()
    }

    fun targetSign(mirrored: Boolean) = if (leftHanded != mirrored) -1f else 1f

    fun update(points: List<BodyPoint>?, nowMs: Long, mirrored: Boolean): SwayState {
        val end = countdownEnd ?: return SwayState.NoSetup
        if (nowMs < end) return SwayState.Countdown(((end - nowMs + 999) / 1000).toInt())

        val now = points?.bodyPosition(nowMs)
        if (now == null) {
            capture.reset()
            return SwayState.NoBody
        }
        val base = setup
        if (base == null) {
            setup = capture.add(now)
            return SwayState.HoldStill
        }
        return compare(base, now, targetSign(mirrored))
    }

    private fun compare(base: BodyPosition, now: BodyPosition, targetSign: Float): SwayState {
        val feetMoved = abs(now.ankleX - base.ankleX) > MAX_FEET_MOVEMENT * base.height
        sway.update(-targetSign * (now.headOffsetX - base.headOffsetX) / base.height, enabled = !feetMoved)
        rise.update((now.height - base.height) / base.height, enabled = !feetMoved)

        return SwayState.Tracking(
            awayFromTarget = sway.value,
            rise = rise.value,
            feetMoved = feetMoved,
            warnSway = sway.isOn,
            warnRise = rise.isOn,
            targetX = now.ankleX + base.headOffsetX,
            targetY = now.ankleY - base.height,
            bodyHeight = base.height,
            hipsAwayFromTarget = hipsAwayFromTarget(base, now, targetSign),
        )
    }

    private fun hipsAwayFromTarget(base: BodyPosition, now: BodyPosition, targetSign: Float): Float? {
        val start = base.hipOffsetX ?: return null
        val hips = now.hipOffsetX ?: return null
        return -targetSign * (hips - start) / base.height
    }

    private companion object {
        const val MAX_FEET_MOVEMENT = 0.15f
    }
}
