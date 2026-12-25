package com.example.golfpose.swing

import com.example.golfpose.pose.BodyPoint
import com.example.golfpose.pose.anklesOrNull
import com.example.golfpose.pose.handsFromAnyVisibleWrist
import kotlin.math.hypot

internal class Hands(val time: Long, val toward: Float, val up: Float) {

    fun distanceTo(other: Hands) = hypot(toward - other.toward, up - other.up)

    fun crossing(line: Float, next: Hands): Hands {
        val part = (line - toward) / (next.toward - toward)
        return Hands(
            time = time + (part * (next.time - time)).toLong(),
            toward = line,
            up = up + part * (next.up - up),
        )
    }
}

internal fun List<BodyPoint>.hands(time: Long, bodyHeight: Float, targetSign: Float): Hands? {
    val ankles = anklesOrNull() ?: return null
    val hands = handsFromAnyVisibleWrist() ?: return null
    return Hands(
        time,
        toward = targetSign * (hands.x - ankles.x) / bodyHeight,
        up = (ankles.y - hands.y) / bodyHeight,
    )
}
