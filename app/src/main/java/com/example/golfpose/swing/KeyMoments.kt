package com.example.golfpose.swing

import com.example.golfpose.pose.Midpoint
import com.example.golfpose.sway.SwayState
import kotlin.math.abs
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class SwingMoment {
    @SerialName("ADDRESS") ADDRESS,
    @SerialName("TOP") TOP,
    @SerialName("FURTHEST") FURTHEST,
    @SerialName("IMPACT") IMPACT,
}

/** Where the head should be and where it is, in pixels of the camera image. */
@Serializable
data class HeadMark(
    @SerialName("setupX") val setupX: Float,
    @SerialName("setupY") val setupY: Float,
    @SerialName("headX") val headX: Float,
    @SerialName("headY") val headY: Float,
    @SerialName("bodyHeight") val bodyHeight: Float,
    @SerialName("tooMuch") val tooMuch: Boolean,
)

data class KeyMoment(val moment: SwingMoment, val timeMs: Long, val head: HeadMark? = null)

internal class HeadSample(val time: Long, val state: SwayState.Tracking, val head: Midpoint?)

/** The moments worth a photo. With a [faultMs], the furthest movement replaces the top. */
internal fun keyMoments(swing: SwingTimes, samples: List<HeadSample>, faultMs: Long?): List<KeyMoment> {
    val middle = if (faultMs == null) SwingMoment.TOP to swing.topMs else SwingMoment.FURTHEST to faultMs
    return listOf(
        KeyMoment(SwingMoment.ADDRESS, swing.addressMs, samples.firstOrNull()?.setupMark()),
        KeyMoment(middle.first, middle.second, samples.markAt(middle.second, isFault = faultMs != null)),
        KeyMoment(SwingMoment.IMPACT, swing.impactMs, samples.markAt(swing.impactMs, isFault = false)),
    )
}

private fun List<HeadSample>.markAt(timeMs: Long, isFault: Boolean): HeadMark? {
    val sample = minByOrNull { abs(it.time - timeMs) }?.takeIf { abs(it.time - timeMs) <= MAX_MARK_GAP_MS }
    val head = sample?.head ?: return null
    return with(sample.state) { HeadMark(targetX, targetY, head.x, head.y, bodyHeight, isFault || isWarning) }
}

private fun HeadSample.setupMark() =
    with(state) { HeadMark(targetX, targetY, targetX, targetY, bodyHeight, tooMuch = false) }

private const val MAX_MARK_GAP_MS = 100L
