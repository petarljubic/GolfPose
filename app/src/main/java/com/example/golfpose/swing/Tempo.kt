package com.example.golfpose.swing

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Tempo(
    @SerialName("backswingMs") val backswingMs: Long,
    @SerialName("downswingMs") val downswingMs: Long,
) {
    val ratio get() = backswingMs.toFloat() / downswingMs
}

/** Null when the hands were not seen well enough, because a short gap already changes the ratio a lot. */
internal fun measureTempo(path: List<Hands>, address: Hands, impactMs: Long): Tempo? {
    val untilImpact = path.filter { it.time in address.time..impactMs }
    val highest = untilImpact.maxByOrNull { it.up } ?: return null
    val startMs = untilImpact.takeWhile { it.time < highest.time }.lastTimeAtTheBall(address) ?: return null
    if (!path.showsAll(startMs, impactMs)) return null

    // The hands slow down around the top. The middle of that is steadier than one highest frame.
    val nearTop = untilImpact.filter { it.time > startMs && it.up >= highest.up - NEAR_TOP }
    val topMs = (nearTop.first().time + nearTop.last().time) / 2
    return Tempo(backswingMs = topMs - startMs, downswingMs = impactMs - topMs)
}

/** Hands that waggled come back to about the same place, so only their last visit counts. */
private fun List<Hands>.lastTimeAtTheBall(address: Hands): Long? {
    val lastVisit = dropLastWhile { it.distanceTo(address) >= MAX_STILL_MOVEMENT }
        .takeLastWhile { it.distanceTo(address) < MAX_STILL_MOVEMENT }
    val closest = lastVisit.minOfOrNull { it.distanceTo(address) } ?: return null
    return lastVisit.last { it.distanceTo(address) <= closest + STARTED_MOVING }.time
}

private fun List<Hands>.showsAll(startMs: Long, impactMs: Long): Boolean {
    if (first().time > startMs - MIN_SEEN_BEFORE_START_MS) return false
    val afterImpact = firstOrNull { it.time >= impactMs } ?: return false
    return filter { it.time in startMs..afterImpact.time }
        .zipWithNext()
        .all { (one, next) -> next.time - one.time <= MAX_GAP_MS }
}

private const val STARTED_MOVING = 0.02f

private const val NEAR_TOP = 0.03f

private const val MIN_SEEN_BEFORE_START_MS = 100L

private const val MAX_GAP_MS = 80L
