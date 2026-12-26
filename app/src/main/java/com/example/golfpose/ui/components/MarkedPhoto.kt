package com.example.golfpose.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import com.example.golfpose.swing.HeadMark

@Composable
fun MarkedPhoto(image: ImageBitmap, head: HeadMark?, description: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth()) {
        Image(image, description, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        if (head != null) {
            Canvas(Modifier.fillMaxSize()) {
                drawMark(head, FitCenterScaling(image.width, image.height, size))
            }
        }
    }
}

private fun DrawScope.drawMark(head: HeadMark, image: FitCenterScaling) {
    val setup = image.point(head.setupX, head.setupY)
    val radius = head.bodyHeight * image.scale * HEAD_RADIUS
    if (head.tooMuch) {
        drawMovedHead(setup, image.point(head.headX, head.headY), radius)
    } else {
        drawSteadyHead(setup, radius)
    }
}
