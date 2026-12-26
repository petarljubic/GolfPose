package com.example.golfpose.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.golfpose.ui.theme.GolfColors
import kotlin.math.atan2

private val outline = Color(0x80091D17)
private val fault = Color(0xFFFF7655)

/** Shows where the head should be. */
internal fun DrawScope.drawSteadyHead(setup: Offset, radius: Float) =
    drawBrackets(GolfColors.lime, setup, radius)

/** Shows where the head was at setup, where it is now, and the way it went. */
internal fun DrawScope.drawMovedHead(setup: Offset, head: Offset, radius: Float) {
    val dash = 6.dp.toPx()
    val dashes = PathEffect.dashPathEffect(floatArrayOf(dash, dash))
    drawCircle(outline, radius, setup, style = Stroke(4.dp.toPx(), pathEffect = dashes))
    drawCircle(Color.White, radius, setup, style = Stroke(2.dp.toPx(), pathEffect = dashes))
    drawBrackets(fault, head, radius)
    drawArrow(outline, setup, head, 7.dp.toPx())
    drawArrow(fault, setup, head, 4.dp.toPx())
}

private fun DrawScope.drawBrackets(color: Color, center: Offset, radius: Float) {
    fun corners(color: Color, width: Float) {
        for (corner in 0..3) {
            drawArc(
                color,
                startAngle = corner * 90f + CORNER_GAP / 2,
                sweepAngle = 90f - CORNER_GAP,
                useCenter = false,
                topLeft = center - Offset(radius, radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width, cap = StrokeCap.Round),
            )
        }
    }
    corners(outline, 7.dp.toPx())
    corners(color, 4.dp.toPx())
}

private fun DrawScope.drawArrow(color: Color, from: Offset, to: Offset, width: Float) {
    val way = to - from
    val length = way.getDistance()
    val tip = minOf(10.dp.toPx(), length / 2)
    rotate(Math.toDegrees(atan2(way.y, way.x).toDouble()).toFloat(), from) {
        val end = from + Offset(length, 0f)
        drawLine(color, from, end, width, StrokeCap.Round)
        for (side in listOf(-tip, tip)) drawLine(color, end, end + Offset(-tip, side), width, StrokeCap.Round)
    }
}

private const val CORNER_GAP = 36f
