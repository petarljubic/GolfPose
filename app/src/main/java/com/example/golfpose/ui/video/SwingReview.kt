package com.example.golfpose.ui.video

import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.golfpose.R
import com.example.golfpose.swing.RecordedSwing
import com.example.golfpose.swing.SwingTimes
import com.example.golfpose.ui.components.GolfPanel
import com.example.golfpose.ui.components.HeadPeaks
import com.example.golfpose.ui.components.HipSlideRow
import com.example.golfpose.ui.components.PoseOverlay
import com.example.golfpose.ui.components.PrimaryButton
import com.example.golfpose.ui.components.TempoRow
import com.example.golfpose.ui.components.TowardTargetRow
import com.example.golfpose.ui.components.Verdict
import com.example.golfpose.ui.theme.Spacing

@Composable
internal fun ColumnScope.SwingReview(review: VideoState.Review, actions: VideoActions) {
    if (review.problem != null) SideViewWarning()
    if (review.swings.size > 1) SwingPicker(review, actions.onSelectSwing)
    StillWithBody(review.still, Modifier.weight(1f))
    MomentPicker(review.swing.times, review.timeMs, actions.onShowMoment)
    ResultPanel(review.swing)
    PrimaryButton(
        stringResource(R.string.golf_video_choose_other),
        actions.onChoose,
        Modifier.fillMaxWidth(),
    )
}

@Composable
internal fun SideViewWarning() {
    Text(
        stringResource(R.string.golf_video_side),
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
private fun SwingPicker(review: VideoState.Review, onSelect: (Int) -> Unit) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        Arrangement.spacedBy(Spacing.small),
    ) {
        review.swings.indices.forEach { index ->
            FilterChip(
                selected = index == review.selected,
                onClick = { onSelect(index) },
                label = { Text(stringResource(R.string.golf_video_swing, index + 1)) },
            )
        }
    }
}

@Composable
private fun StillWithBody(still: Still?, modifier: Modifier) {
    Box(modifier.fillMaxWidth()) {
        if (still == null) return@Box
        Image(still.image, contentDescription = null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        PoseOverlay({ still.frame }, Modifier.fillMaxSize())
    }
}

@Composable
private fun MomentPicker(times: SwingTimes, timeMs: Long, onShow: (Long) -> Unit) {
    val moments = listOf(
        R.string.golf_video_address to times.addressMs,
        R.string.golf_video_top to times.topMs,
        R.string.golf_video_impact to times.impactMs,
    )
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Spacing.small), Alignment.CenterVertically) {
        moments.forEach { (label, moment) ->
            FilterChip(
                selected = timeMs == moment,
                onClick = { onShow(moment) },
                label = { Text(stringResource(label)) },
            )
        }
        Text(
            stringResource(R.string.golf_video_time, timeMs / 1_000f),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    val description = stringResource(R.string.golf_video_position)
    Slider(
        value = timeMs.toFloat(),
        onValueChange = { onShow(it.toLong()) },
        modifier = Modifier.semantics { contentDescription = description },
        valueRange = times.addressMs.toFloat()..(times.impactMs + FOLLOW_THROUGH_MS).toFloat(),
        colors = SliderDefaults.colors(inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant),
    )
}

@Composable
private fun ResultPanel(swing: RecordedSwing) {
    GolfPanel {
        Verdict(swing.head)
        HeadPeaks(swing.head)
        TowardTargetRow(swing.head?.towardTarget)
        HipSlideRow(swing.hips)
        TempoRow(swing.times.tempo)
    }
}

private const val FOLLOW_THROUGH_MS = 300L
