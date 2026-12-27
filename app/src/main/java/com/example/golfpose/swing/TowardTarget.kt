package com.example.golfpose.swing

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Head movement toward the target before impact. Toward is negative and away is positive, like the head peaks. */
@Serializable
data class TowardTarget(
    @SerialName("furthest") val furthest: Float,
    @SerialName("impact") val atImpact: Float,
)

/** Null when the head was hidden near impact. */
internal fun List<HeadSample>.towardTarget(swing: SwingTimes): TowardTarget? {
    val untilImpact = filter { it.time <= swing.impactMs }
    val atImpact = untilImpact.lastOrNull()?.takeIf { swing.impactMs - it.time <= MAX_IMPACT_GAP_MS } ?: return null
    val furthest = untilImpact.minOf { it.state.awayFromTarget }
    return TowardTarget(furthest.coerceAtMost(0f), atImpact.state.awayFromTarget)
}
