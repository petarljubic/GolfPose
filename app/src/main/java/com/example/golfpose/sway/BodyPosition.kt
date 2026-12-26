package com.example.golfpose.sway

import com.example.golfpose.pose.BodyPoint
import com.example.golfpose.pose.anklesOrNull
import com.example.golfpose.pose.earsOrNull
import com.example.golfpose.pose.hipsOrNull

internal class BodyPosition(
    val time: Long,
    val headOffsetX: Float,
    val height: Float,
    val ankleX: Float,
    val ankleY: Float,
    val hipOffsetX: Float?,
)

internal fun List<BodyPoint>.bodyPosition(time: Long): BodyPosition? {
    val ears = earsOrNull() ?: return null
    val ankles = anklesOrNull() ?: return null
    val height = ankles.y - ears.y
    if (height <= 0f) return null
    return BodyPosition(time, ears.x - ankles.x, height, ankles.x, ankles.y, hipsOrNull()?.let { it.x - ankles.x })
}
