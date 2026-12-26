package com.example.golfpose.ui.history

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.stringResource
import com.example.golfpose.R
import com.example.golfpose.history.SwingRecord
import com.example.golfpose.swing.HeadMark
import com.example.golfpose.swing.SwingMoment
import com.example.golfpose.ui.components.GolfPanel
import com.example.golfpose.ui.components.HeadLimits
import com.example.golfpose.ui.components.MarkedPhoto
import com.example.golfpose.ui.components.ScreenHeader
import com.example.golfpose.ui.components.TempoDetails
import com.example.golfpose.ui.components.Verdict
import com.example.golfpose.ui.theme.Spacing

class ShownPhoto(val moment: SwingMoment, val image: ImageBitmap, val head: HeadMark?)

/** [photos] is null while they are loading. */
@Composable
fun SwingDetailsScreen(swing: SwingRecord, photos: List<ShownPhoto>?, onBack: () -> Unit) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.safeDrawingPadding().padding(horizontal = Spacing.medium).padding(bottom = Spacing.medium),
            Arrangement.spacedBy(Spacing.small),
        ) {
            ScreenHeader(dayAndTime(swing), onBack)
            when {
                photos == null -> Spacer(Modifier.weight(1f))
                photos.isEmpty() -> NoPhotos(Modifier.weight(1f))
                else -> Photos(photos)
            }
            GolfPanel {
                Verdict(swing.head)
                HeadLimits(swing.head)
            }
            swing.tempo?.let { GolfPanel { TempoDetails(it) } }
        }
    }
}

@Composable
private fun ColumnScope.Photos(photos: List<ShownPhoto>) {
    val middle = photos.indexOfFirst { it.moment == SwingMoment.TOP || it.moment == SwingMoment.FURTHEST }
    var selected by rememberSaveable { mutableIntStateOf(maxOf(0, middle)) }
    val photo = photos[selected]
    MarkedPhoto(
        photo.image,
        photo.head,
        stringResource(R.string.golf_photo_of, stringResource(momentLabel(photo.moment))),
        Modifier.weight(1f),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
        photos.forEachIndexed { index, choice ->
            FilterChip(
                selected = index == selected,
                onClick = { selected = index },
                label = { Text(stringResource(momentLabel(choice.moment))) },
            )
        }
    }
}

@Composable
private fun NoPhotos(modifier: Modifier) {
    Text(
        stringResource(R.string.golf_photos_none),
        modifier.padding(top = Spacing.medium),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyLarge,
    )
}

@StringRes
private fun momentLabel(moment: SwingMoment) = when (moment) {
    SwingMoment.ADDRESS -> R.string.golf_video_address
    SwingMoment.TOP -> R.string.golf_video_top
    SwingMoment.FURTHEST -> R.string.golf_moment_furthest
    SwingMoment.IMPACT -> R.string.golf_video_impact
}
