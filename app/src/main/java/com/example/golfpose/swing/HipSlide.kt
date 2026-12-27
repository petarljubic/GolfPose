package com.example.golfpose.swing

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Away from the target is positive and toward it is negative, like the head. */
@Serializable
data class HipSlide(
    @SerialName("backswing") val furthestInBackswing: Float,
    @SerialName("impact") val atImpact: Float,
)

/** Null when the hips were hidden before the swing, in the backswing or near impact. */
internal fun List<HeadSample>.hipSlide(swing: SwingTimes): HipSlide? {
    val seen = filter { it.state.hipsAwayFromTarget != null && it.time <= swing.impactMs }
    val backswing = seen.filter { it.time <= swing.topMs }.mapNotNull { it.state.hipsAwayFromTarget }
    val atImpact = seen.lastOrNull()?.takeIf { swing.impactMs - it.time <= MAX_IMPACT_GAP_MS } ?: return null

    // The middle of three frames, so one bad detection doesn't become the result.
    val furthest = backswing.windowed(SMOOTHED_FRAMES).mapNotNull(::median).maxOrNull() ?: return null
    return HipSlide(furthest.coerceAtLeast(0f), checkNotNull(atImpact.state.hipsAwayFromTarget))
}

private const val SMOOTHED_FRAMES = 3

internal const val MAX_IMPACT_GAP_MS = 100L
