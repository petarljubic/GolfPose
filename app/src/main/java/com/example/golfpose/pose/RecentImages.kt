package com.example.golfpose.pose

import android.graphics.Bitmap
import java.io.ByteArrayOutputStream
import kotlin.math.abs

/** Keeps the last seconds of the camera in memory, because a swing is only recognized once it is over. */
class RecentImages {

    private class Shot(val timeMs: Long, val jpeg: ByteArray)

    private val shots = ArrayDeque<Shot>()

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

    fun jpegAt(timeMs: Long): ByteArray? = synchronized(shots) {
        shots.minByOrNull { abs(it.timeMs - timeMs) }?.takeIf { abs(it.timeMs - timeMs) <= MAX_GAP_MS }?.jpeg
    }

    fun clear() = synchronized(shots) { shots.clear() }

    private companion object {
        /** The longest swing that is counted, with its follow-through. */
        const val KEEP_MS = 7_000L
        const val MAX_GAP_MS = 150L
        const val QUALITY = 85
    }
}
