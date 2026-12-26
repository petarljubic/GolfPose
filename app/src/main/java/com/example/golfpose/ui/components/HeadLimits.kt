package com.example.golfpose.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.golfpose.R
import com.example.golfpose.sway.MAX_HEAD_LIFT
import com.example.golfpose.sway.MAX_HEAD_SWAY
import com.example.golfpose.swing.HeadPeak
import com.example.golfpose.swing.HeadSummary
import com.example.golfpose.ui.theme.Spacing

/** Each movement as a bar, with its warning limit in the middle. */
@Composable
fun HeadLimits(head: HeadSummary?) {
    if (head == null) {
        HeadPeaks(null)
        return
    }
    Column(Modifier.padding(top = Spacing.small), Arrangement.spacedBy(Spacing.medium)) {
        LimitedPeak(sideLabel(head.awayFromTarget.value), head.awayFromTarget, MAX_HEAD_SWAY)
        LimitedPeak(heightLabel(head.rise.value), head.rise, MAX_HEAD_LIFT)
    }
}

@Composable
private fun LimitedPeak(label: Int, peak: HeadPeak, limit: Float) {
    val hasLimit = peak.value >= 0
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        PeakRow(label, peak)
        if (hasLimit) LimitBar(peak.value / limit)
        Text(
            if (hasLimit) {
                stringResource(R.string.golf_limit, percent(limit))
            } else {
                stringResource(R.string.golf_no_limit)
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun LimitBar(partOfLimit: Float) {
    val colors = MaterialTheme.colorScheme
    val fill = if (partOfLimit > 1) colors.error else colors.primary
    Canvas(Modifier.fillMaxWidth().height(16.dp)) {
        val bar = Size(size.width, 8.dp.toPx())
        val top = Offset(0f, (size.height - bar.height) / 2)
        val round = CornerRadius(bar.height / 2)
        drawRoundRect(colors.surfaceVariant, top, bar, round)
        drawRoundRect(fill, top, bar.copy(width = bar.width * (partOfLimit / 2).coerceAtMost(1f)), round)
        drawLine(colors.onSurface, Offset(center.x, 0f), Offset(center.x, size.height), 2.dp.toPx())
    }
}
