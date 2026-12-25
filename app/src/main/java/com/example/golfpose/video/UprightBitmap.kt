package com.example.golfpose.video

import android.graphics.Bitmap
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.media.Image

/** Makes a small upright copy. The pose model needs far less detail than a phone video has. */
internal fun Image.toSmallUprightBitmap(rotationDegrees: Int): Bitmap {
    val step = maxOf(1, maxOf(cropRect.width(), cropRect.height()) / MAX_SIDE)
    val width = cropRect.width() / step
    val height = cropRect.height() / step
    val luma = PlaneReader(planes[0], format)
    val blue = PlaneReader(planes[1], format)
    val red = PlaneReader(planes[2], format)

    val pixels = IntArray(width * height)
    for (row in 0 until height) {
        val y = cropRect.top + row * step
        for (column in 0 until width) {
            val x = cropRect.left + column * step
            pixels[row * width + column] =
                rgb(luma.at(x, y), blue.at(x / 2, y / 2), red.at(x / 2, y / 2))
        }
    }
    val stored = Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    if (rotationDegrees == 0) return stored
    val rotation = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
    return Bitmap.createBitmap(stored, 0, 0, width, height, rotation, true)
}

private class PlaneReader(plane: Image.Plane, format: Int) {
    private val buffer = plane.buffer
    private val rowStride = plane.rowStride
    private val pixelStride = plane.pixelStride

    // HDR video has two bytes per value. The second one holds the part that matters here.
    private val offset = if (format == ImageFormat.YCBCR_P010) 1 else 0

    fun at(x: Int, y: Int) = buffer.get(y * rowStride + x * pixelStride + offset).toInt() and 0xFF
}

private fun rgb(luma: Int, blue: Int, red: Int): Int {
    val y = 1.164f * (luma - 16)
    val u = blue - 128
    val v = red - 128
    val r = (y + 1.596f * v).toInt().coerceIn(0, 255)
    val g = (y - 0.392f * u - 0.813f * v).toInt().coerceIn(0, 255)
    val b = (y + 2.017f * u).toInt().coerceIn(0, 255)
    return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
}

private const val MAX_SIDE = 960
