package com.example.golfpose.swing

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class SwingPhase {
    @SerialName("BACKSWING") BACKSWING,
    @SerialName("TOP") TOP,
    @SerialName("DOWNSWING") DOWNSWING,
    @SerialName("IMPACT") IMPACT,
}

@Serializable
data class HeadPeak(
    @SerialName("value") val value: Float,
    @SerialName("phase") val phase: SwingPhase,
)

@Serializable
data class HeadSummary(
    @SerialName("back") val awayFromTarget: HeadPeak,
    @SerialName("rise") val rise: HeadPeak,
    @SerialName("tooMuch") val tooMuch: Boolean,
    @SerialName("toward") val towardTarget: TowardTarget? = null,
)

data class SwingSummary(
    val head: HeadSummary?,
    val moments: List<KeyMoment> = emptyList(),
    val tempo: Tempo? = null,
    val hips: HipSlide? = null,
)
