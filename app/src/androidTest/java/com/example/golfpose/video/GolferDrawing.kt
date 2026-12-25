package com.example.golfpose.video

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader

/** A simple golfer who swings once. The hands pass the ball at [IMPACT_MS]. */
internal object GolferDrawing {
    const val WIDTH = 360
    const val HEIGHT = 640
    const val LENGTH_MS = 4_000L
    const val IMPACT_MS = 2_240L

    private class HandsAt(val ms: Long, val x: Float, val y: Float)

    private val path = listOf(
        HandsAt(0, 180f, 355f),
        HandsAt(1_200, 180f, 355f),
        HandsAt(1_600, 40f, 300f),
        HandsAt(1_900, 85f, 165f),
        HandsAt(2_000, 85f, 165f),
        HandsAt(2_140, 45f, 270f),
        HandsAt(2_240, 180f, 355f),
        HandsAt(2_360, 320f, 280f),
        HandsAt(2_600, 275f, 165f),
        HandsAt(LENGTH_MS, 275f, 165f),
    )

    fun at(timeMs: Long): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val next = path.firstOrNull { it.ms > timeMs } ?: path.last()
        val previous = path.last { it.ms <= timeMs }
        val length = (next.ms - previous.ms).coerceAtLeast(1)
        val part = (timeMs - previous.ms).toFloat() / length
        Canvas(bitmap).drawGolfer(
            handX = previous.x + part * (next.x - previous.x),
            handY = previous.y + part * (next.y - previous.y),
        )
        return bitmap
    }

    private fun Canvas.drawGolfer(handX: Float, handY: Float) {
        val sky = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, 520f, 0xFFB5CDE0.toInt(), 0xFFDCE6EA.toInt(), Shader.TileMode.CLAMP)
        }
        drawRect(0f, 0f, 360f, 520f, sky)
        drawRect(0f, 520f, 360f, 640f, fill(0xFF5F8F4E.toInt()))
        for ((hip, knee, foot) in listOf(Triple(158f, 146f, 138f), Triple(202f, 214f, 222f))) {
            drawLine(hip, 350f, knee, 460f, line(TROUSERS, 44f))
            drawLine(knee, 460f, foot, 570f, line(TROUSERS, 32f))
            val out = if (foot < 180) -14f else 14f
            drawLine(foot, 584f, foot + out, 592f, line(Color.WHITE, 20f))
        }
        drawLine(180f, 165f, 180f, 200f, line(SKIN, 30f))
        drawRoundRect(134f, 192f, 226f, 360f, 26f, 26f, fill(SHIRT))
        drawFace()
        for (shoulder in listOf(142f, 218f)) drawArm(shoulder, handX, handY)
        drawCircle(handX, handY, 14f, fill(SKIN))
    }

    private fun Canvas.drawArm(shoulder: Float, handX: Float, handY: Float) {
        val out = if (shoulder < 180) -10f else 10f
        val elbowX = (shoulder + handX) / 2 + out
        val elbowY = (210 + handY) / 2 + 8
        drawLine(shoulder, 210f, elbowX, elbowY, line(SKIN, 22f))
        drawLine(shoulder, 210f, (shoulder + elbowX) / 2, (210 + elbowY) / 2, line(SLEEVE, 30f))
        drawLine(elbowX, elbowY, handX, handY, line(SKIN, 18f))
    }

    private fun Canvas.drawFace() {
        for (x in listOf(149f, 211f)) drawOval(x - 6, 125f, x + 6, 146f, fill(SKIN))
        drawOval(150f, 92f, 210f, 176f, fill(SKIN))
        drawArc(147f, 84f, 213f, 150f, 180f, 180f, true, fill(HAIR))
        for (x in listOf(167f, 193f)) {
            drawOval(x - 7, 126f, x + 7, 135f, fill(Color.WHITE))
            drawCircle(x, 130.5f, 3.5f, fill(HAIR))
            drawLine(x - 8, 120f, x + 8, 120f, line(HAIR, 3f))
        }
        drawLine(180f, 132f, 177f, 147f, line(SHADOW, 3f))
        drawLine(170f, 159f, 190f, 159f, line(LIPS, 4f))
    }

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    private fun line(color: Int, width: Float) = fill(color).apply {
        strokeWidth = width
        strokeCap = Paint.Cap.ROUND
    }

    private const val SKIN = 0xFFD9A07C.toInt()
    private const val SHADOW = 0xFFB07A5A.toInt()
    private const val LIPS = 0xFFA85048.toInt()
    private const val HAIR = 0xFF3A2A20.toInt()
    private const val SHIRT = 0xFF2F4F8F.toInt()
    private const val SLEEVE = 0xFF294680.toInt()
    private const val TROUSERS = 0xFF3B3B40.toInt()
}
