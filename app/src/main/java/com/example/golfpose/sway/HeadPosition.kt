package com.example.golfpose.sway

import com.example.golfpose.pose.BodyPoint
import com.example.golfpose.pose.anklesOrNull
import com.example.golfpose.pose.earsOrNull

internal class HeadPosition(
    val time: Long,
    val headOffsetX: Float,
    val height: Float,
    val ankleX: Float,
    val ankleY: Float,
)

internal fun List<BodyPoint>.headPosition(time: Long): HeadPosition? {
    val ears = earsOrNull() ?: return null
    val ankles = anklesOrNull() ?: return null
    val height = ankles.y - ears.y
    if (height <= 0f) return null
    return HeadPosition(time, ears.x - ankles.x, height, ankles.x, ankles.y)
}
