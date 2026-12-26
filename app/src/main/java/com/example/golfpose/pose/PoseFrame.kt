package com.example.golfpose.pose

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class BodyPoint(
    @SerialName("x") val x: Float,
    @SerialName("y") val y: Float,
    @SerialName("visibility") val visibility: Float,
) {
    val isVisible get() = visibility >= MIN_VISIBILITY

    private companion object {
        const val MIN_VISIBILITY = 0.5f
    }
}

object MediaPipeLandmark {
    const val LEFT_EAR = 7
    const val RIGHT_EAR = 8
    const val LEFT_SHOULDER = 11
    const val RIGHT_SHOULDER = 12
    const val LEFT_ELBOW = 13
    const val RIGHT_ELBOW = 14
    const val LEFT_WRIST = 15
    const val RIGHT_WRIST = 16
    const val LEFT_HIP = 23
    const val RIGHT_HIP = 24
    const val LEFT_KNEE = 25
    const val RIGHT_KNEE = 26
    const val LEFT_ANKLE = 27
    const val RIGHT_ANKLE = 28
}

class PoseFrame(
    val points: List<BodyPoint>?,
    val imageWidth: Int,
    val imageHeight: Int,
    val timeMs: Long,
)

class Midpoint(a: BodyPoint, b: BodyPoint) {
    val x = (a.x + b.x) / 2
    val y = (a.y + b.y) / 2
}

fun List<BodyPoint>.anklesOrNull() = midpointOrNull(MediaPipeLandmark.LEFT_ANKLE, MediaPipeLandmark.RIGHT_ANKLE)

fun List<BodyPoint>.hipsOrNull() = midpointOrNull(MediaPipeLandmark.LEFT_HIP, MediaPipeLandmark.RIGHT_HIP)

fun List<BodyPoint>.earsOrNull() = midpointOrNull(MediaPipeLandmark.LEFT_EAR, MediaPipeLandmark.RIGHT_EAR)

fun List<BodyPoint>.handsFromAnyVisibleWrist(): Midpoint? {
    val left = getOrNull(MediaPipeLandmark.LEFT_WRIST)?.takeIf { it.isVisible }
    val right = getOrNull(MediaPipeLandmark.RIGHT_WRIST)?.takeIf { it.isVisible }
    return Midpoint(left ?: right ?: return null, right ?: left ?: return null)
}

private fun List<BodyPoint>.midpointOrNull(first: Int, second: Int): Midpoint? {
    val a = getOrNull(first)?.takeIf { it.isVisible } ?: return null
    val b = getOrNull(second)?.takeIf { it.isVisible } ?: return null
    return Midpoint(a, b)
}
