package com.example.golfpose.pose

import android.graphics.Bitmap
import java.io.ByteArrayOutputStream
import kotlin.math.abs

/** [body] is null when the pose model skipped this image or found nobody. */
class RecentImage(val jpeg: ByteArray, val body: List<BodyPoint>?)

/** Keeps the last seconds of the camera in memory, because a swing is only recognized once it is over. */
class RecentImages {

    private class Shot(val timeMs: Long, val jpeg: ByteArray)

    private class Body(val timeMs: Long, val points: List<BodyPoint>)

    private val shots = ArrayDeque<Shot>()
    private val bodies = ArrayDeque<Body>()

    @Volatile
    var isOn = false
        set(value) {
            field = value
            if (!value) clear()
        }

    fun add(image: Bitmap, timeMs: Long) {
        if (!isOn) return
        val jpeg = ByteArrayOutputStream().also { image.compress(Bitmap.CompressFormat.JPEG, QUALITY, it) }
        synchronized(shots) {
            if (!isOn) return
            shots.addLast(Shot(timeMs, jpeg.toByteArray()))
            while (shots.first().timeMs < timeMs - KEEP_MS) shots.removeFirst()
        }
    }

    /** The pose model answers on its own thread, before or after its image was added. */
    fun addBody(frame: PoseFrame) {
        val points = frame.points ?: return
        synchronized(shots) {
            if (!isOn) return
            bodies.addLast(Body(frame.timeMs, points))
            while (bodies.first().timeMs < frame.timeMs - KEEP_MS) bodies.removeFirst()
        }
    }

    /** Prefers an image with a body, unless that is clearly further from [timeMs]. */
    fun at(timeMs: Long): RecentImage? = synchronized(shots) {
        val closest = shots.closestTo(timeMs, MAX_GAP_MS) ?: return null
        val pointsByTime = bodies.associate { it.timeMs to it.points }
        val withBody = shots.filter { it.timeMs in pointsByTime }.closestTo(timeMs, MAX_GAP_WITH_BODY_MS)
        val shot = withBody ?: closest
        RecentImage(shot.jpeg, pointsByTime[shot.timeMs])
    }

    private fun List<Shot>.closestTo(timeMs: Long, maxGapMs: Long) =
        minByOrNull { abs(it.timeMs - timeMs) }?.takeIf { abs(it.timeMs - timeMs) <= maxGapMs }

    fun clear() = synchronized(shots) {
        shots.clear()
        bodies.clear()
    }

    private companion object {
        /** The longest swing that is counted, with its follow-through. */
        const val KEEP_MS = 7_000L
        const val MAX_GAP_MS = 150L
        const val MAX_GAP_WITH_BODY_MS = 50L
        const val QUALITY = 85
    }
}
