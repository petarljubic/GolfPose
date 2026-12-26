package com.example.golfpose.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.example.golfpose.pose.BodyPoint
import com.example.golfpose.pose.MediaPipeLandmark
import com.example.golfpose.pose.PoseFrame
import com.example.golfpose.pose.anklesOrNull
import com.example.golfpose.pose.earsOrNull
import com.example.golfpose.sway.SwayState
import com.example.golfpose.ui.theme.GolfColors
import kotlin.math.min

@Composable
fun PoseOverlay(
    readFrame: () -> PoseFrame?,
    modifier: Modifier = Modifier,
    readSway: () -> SwayState = { SwayState.NoSetup },
) {
    Canvas(modifier) {
        val frame = readFrame() ?: return@Canvas
        val sway = readSway()
        val image = FitCenterScaling(frame.imageWidth, frame.imageHeight, size)
        frame.points?.let { drawSkeleton(it, image) }
        when {
            sway is SwayState.Tracking && !sway.feetMoved -> drawHead(sway, frame, image)
            sway is SwayState.Ready -> drawReadyHead(frame, image)
        }
    }
}

internal class FitCenterScaling(imageWidth: Int, imageHeight: Int, space: Size) {
    val scale = min(space.width / imageWidth, space.height / imageHeight)
    private val left = (space.width - imageWidth * scale) / 2
    private val top = (space.height - imageHeight * scale) / 2

    fun point(x: Float, y: Float) = Offset(left + x * scale, top + y * scale)
    fun point(p: BodyPoint) = point(p.x, p.y)
}

internal fun DrawScope.drawSkeleton(points: List<BodyPoint>, image: FitCenterScaling) {
    for ((a, b) in BONES) {
        if (points[a].isVisible && points[b].isVisible) {
            drawLine(
                Color.White,
                image.point(points[a]),
                image.point(points[b]),
                strokeWidth = 2.dp.toPx(),
            )
        }
    }
    for (joint in JOINTS) {
        if (points[joint].isVisible) drawCircle(GolfColors.lime, 4.dp.toPx(), image.point(points[joint]))
    }
}

private fun DrawScope.drawHead(sway: SwayState.Tracking, frame: PoseFrame, image: FitCenterScaling) {
    val setup = image.point(sway.targetX, sway.targetY)
    val radius = sway.bodyHeight * image.scale * HEAD_RADIUS
    val ears = frame.points?.earsOrNull()
    if (sway.isWarning && ears != null) {
        drawMovedHead(setup, image.point(ears.x, ears.y), radius)
    } else {
        drawSteadyHead(setup, radius)
    }
}

private fun DrawScope.drawReadyHead(frame: PoseFrame, image: FitCenterScaling) {
    val ears = frame.points?.earsOrNull() ?: return
    val ankles = frame.points.anklesOrNull() ?: return
    drawSteadyHead(image.point(ears.x, ears.y), (ankles.y - ears.y) * image.scale * HEAD_RADIUS)
}

/** As a part of the ear-to-ankle height. */
internal const val HEAD_RADIUS = 0.11f

private val BONES = with(MediaPipeLandmark) {
    listOf(
        LEFT_SHOULDER to RIGHT_SHOULDER,
        LEFT_SHOULDER to LEFT_ELBOW,
        LEFT_ELBOW to LEFT_WRIST,
        RIGHT_SHOULDER to RIGHT_ELBOW,
        RIGHT_ELBOW to RIGHT_WRIST,
        LEFT_SHOULDER to LEFT_HIP,
        RIGHT_SHOULDER to RIGHT_HIP,
        LEFT_HIP to RIGHT_HIP,
        LEFT_HIP to LEFT_KNEE,
        LEFT_KNEE to LEFT_ANKLE,
        RIGHT_HIP to RIGHT_KNEE,
        RIGHT_KNEE to RIGHT_ANKLE,
    )
}

private val JOINTS =
    BONES.flatMap { it.toList() }.distinct() + listOf(MediaPipeLandmark.LEFT_EAR, MediaPipeLandmark.RIGHT_EAR)
