package com.example.golfpose.swing

import com.example.golfpose.pose.BodyPoint
import com.example.golfpose.pose.PoseFrame

internal class PoseInBodyHeights(
    val ms: Long,
    val toward: Float,
    val up: Float,
    val back: Float = 0f,
    val rise: Float = 0f,
    val hips: Float = 0f,
)

internal val address = PoseInBodyHeights(0, 0f, 0.5f)

internal fun swing(topBack: Float = 0f, topRise: Float = 0f, finishRise: Float = 0f) = listOf(
    address,
    PoseInBodyHeights(1_000, 0f, 0.5f),
    PoseInBodyHeights(1_400, -0.35f, 0.65f, topBack / 2, topRise / 2),
    PoseInBodyHeights(1_800, -0.2f, 0.95f, topBack, topRise),
    PoseInBodyHeights(1_900, -0.2f, 0.95f, topBack, topRise),
    PoseInBodyHeights(2_050, -0.3f, 0.7f),
    PoseInBodyHeights(2_150, 0.03f, 0.5f),
    PoseInBodyHeights(2_250, 0.35f, 0.7f, 0f, finishRise),
    PoseInBodyHeights(2_500, 0.2f, 0.95f, 0f, finishRise),
    PoseInBodyHeights(4_000, 0.2f, 0.95f, 0f, finishRise),
)

/** Turns a path of the hands and head into frames. The golfer first stands still for [SETUP_MS]. */
internal class Simulation(
    private val frameMs: Long = 33,
    targetIsLeft: Boolean = false,
    private val handsVisible: (Long) -> Boolean = { true },
    private val headVisible: (Long) -> Boolean = { true },
    private val hipsVisible: (Long) -> Boolean = { true },
    private val shoulderWidth: (Long) -> Float = { 0.24f },
) {
    private val sign = if (targetIsLeft) -1f else 1f

    fun film(path: List<PoseInBodyHeights>) = (0L..path.last().ms + SETUP_MS step frameMs).map { now ->
        PoseFrame(points(path, maxOf(0L, now - SETUP_MS)), 1_000, 1_000, now)
    }

    private fun points(path: List<PoseInBodyHeights>, t: Long): List<BodyPoint> {
        val next = path.firstOrNull { it.ms > t } ?: path.last()
        val prev = path.last { it.ms <= t }
        val part = if (next.ms > prev.ms) (t - prev.ms).toFloat() / (next.ms - prev.ms) else 0f
        fun mix(value: (PoseInBodyHeights) -> Float) = value(prev) + part * (value(next) - value(prev))

        val points = MutableList(33) { BodyPoint(0f, 0f, 0f) }
        fun put(index: Int, toward: Float, up: Float, visible: Boolean = true) {
            points[index] =
                BodyPoint(500 + sign * toward * 400, 900 - up * 400, if (visible) 1f else 0f)
        }
        for (i in 7..8) put(i, -mix { it.back }, 1 + mix { it.rise }, headVisible(t))
        put(11, shoulderWidth(t) / 2, 0.85f)
        put(12, -shoulderWidth(t) / 2, 0.85f)
        put(23, 0.08f - mix { it.hips }, 0.5f, hipsVisible(t))
        put(24, -0.08f - mix { it.hips }, 0.5f, hipsVisible(t))
        for (i in 15..16) put(i, mix { it.toward }, mix { it.up }, handsVisible(t))
        for (i in 27..28) put(i, 0f, 0f)
        return points
    }

    companion object {
        const val SETUP_MS = 2_000L
    }
}
