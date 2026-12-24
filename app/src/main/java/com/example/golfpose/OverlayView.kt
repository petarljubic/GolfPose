package com.example.golfpose

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import kotlin.math.min

/** Draws the body points and the setup cross. Matches PreviewView's FIT_CENTER scaling. */
class OverlayView(context: Context) : View(context) {

    private var frame: PoseFrame? = null
    private var state: SwayState = SwayState.Idle
    private val density = resources.displayMetrics.density

    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3 * density
        color = Color.CYAN
    }
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val cross = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2 * density
    }

    fun show(frame: PoseFrame, state: SwayState) {
        this.frame = frame
        this.state = state
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val f = frame ?: return
        val scale = min(width / f.imageWidth.toFloat(), height / f.imageHeight.toFloat())
        val left = (width - f.imageWidth * scale) / 2
        val top = (height - f.imageHeight * scale) / 2
        fun sx(x: Float) = left + x * scale
        fun sy(y: Float) = top + y * scale

        f.points?.let { p ->
            for ((a, b) in BONES) {
                if (p[a].visibility > MIN_VISIBILITY && p[b].visibility > MIN_VISIBILITY) {
                    canvas.drawLine(sx(p[a].x), sy(p[a].y), sx(p[b].x), sy(p[b].y), line)
                }
            }
            for (i in JOINTS) {
                if (p[i].visibility > MIN_VISIBILITY) {
                    canvas.drawCircle(sx(p[i].x), sy(p[i].y), 5 * density, dot)
                }
            }
        }

        val s = state as? SwayState.Tracking ?: return
        if (s.feetMoved) return
        cross.color = if (s.warnSway || s.warnRise) Color.RED else Color.GREEN
        val x = sx(s.targetX)
        val y = sy(s.targetY)
        val arm = s.bodyHeight * scale * 0.15f
        canvas.drawLine(x - arm, y, x + arm, y, cross)
        canvas.drawLine(x, y - arm, x, y + arm, cross)
        canvas.drawCircle(x, y, s.bodyHeight * scale * 0.095f, cross)
    }

    private companion object {
        const val MIN_VISIBILITY = 0.5f
        val BONES = listOf(
            11 to 12, 11 to 13, 13 to 15, 12 to 14, 14 to 16, 11 to 23, 12 to 24,
            23 to 24, 23 to 25, 25 to 27, 24 to 26, 26 to 28,
        )
        val JOINTS = listOf(7, 8, 11, 12, 13, 14, 15, 16, 23, 24, 25, 26, 27, 28)
    }
}
