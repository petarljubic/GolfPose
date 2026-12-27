package com.example.golfpose.ui.history

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.golfpose.R
import com.example.golfpose.history.SwingRecord
import com.example.golfpose.pose.BodyPoint
import com.example.golfpose.swing.HeadMark
import com.example.golfpose.swing.SwingMoment
import com.example.golfpose.ui.components.GolfPanel
import com.example.golfpose.ui.components.HeadLimits
import com.example.golfpose.ui.components.HipSlideRow
import com.example.golfpose.ui.components.MarkedPhoto
import com.example.golfpose.ui.components.ScreenHeader
import com.example.golfpose.ui.components.TempoDetails
import com.example.golfpose.ui.components.TowardTargetRow
import com.example.golfpose.ui.components.ValueRow
import com.example.golfpose.ui.components.Verdict
import com.example.golfpose.ui.components.clubLabel
import com.example.golfpose.ui.theme.GolfColors
import com.example.golfpose.ui.theme.Spacing

class ShownPhoto(
    val moment: SwingMoment,
    val image: ImageBitmap,
    val head: HeadMark?,
    val body: List<BodyPoint>? = null,
)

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
            val towardTarget = swing.head?.towardTarget
            if (listOfNotNull(swing.club, towardTarget, swing.hips, swing.tempo).isNotEmpty()) {
                GolfPanel {
                    swing.club?.let { ValueRow(stringResource(R.string.golf_club), stringResource(clubLabel(it))) }
                    TowardTargetRow(towardTarget)
                    HipSlideRow(swing.hips)
                    swing.tempo?.let { TempoDetails(it) }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.Photos(photos: List<ShownPhoto>) {
    val middle = photos.indexOfFirst { it.moment == SwingMoment.TOP || it.moment == SwingMoment.FURTHEST }
    var selected by rememberSaveable { mutableIntStateOf(maxOf(0, middle)) }
    var showBody by rememberSaveable { mutableStateOf(true) }
    val photo = photos[selected]
    Box(Modifier.weight(1f)) {
        MarkedPhoto(
            photo.image,
            photo.head,
            photo.body.takeIf { showBody },
            stringResource(R.string.golf_photo_of, stringResource(momentLabel(photo.moment))),
        )
        if (photo.body != null) BodySwitch(showBody, { showBody = it }, Modifier.align(Alignment.TopEnd))
    }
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
private fun BodySwitch(isOn: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier) {
    FilledIconToggleButton(
        checked = isOn,
        onCheckedChange = onChange,
        modifier = modifier.size(48.dp),
        colors = with(MaterialTheme.colorScheme) {
            IconButtonDefaults.filledIconToggleButtonColors(surface, onSurface, checkedContainerColor = GolfColors.lime)
                .copy(checkedContentColor = GolfColors.ink)
        },
    ) {
        Icon(painterResource(R.drawable.ic_body), stringResource(R.string.golf_photo_body))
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
