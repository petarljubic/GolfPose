package com.example.golfpose.ui.start

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.golfpose.R
import com.example.golfpose.settings.PracticeSettings
import com.example.golfpose.swing.Club
import com.example.golfpose.ui.components.ChoiceRow
import com.example.golfpose.ui.components.ClubPicker
import com.example.golfpose.ui.components.IconAction
import com.example.golfpose.ui.components.PrimaryButton
import com.example.golfpose.ui.components.SwitchPanel
import com.example.golfpose.ui.theme.Spacing

class StartActions(
    val onChange: (PracticeSettings) -> Unit = {},
    val onStart: () -> Unit = {},
    val onHistory: () -> Unit = {},
    val onVideo: () -> Unit = {},
    val onDeletePhotos: () -> Unit = {},
)

@Composable
fun StartRoute(
    onStart: () -> Unit,
    onHistory: () -> Unit,
    onVideo: () -> Unit,
    model: StartViewModel = viewModel(),
) {
    LaunchedEffect(Unit) {
        model.readSettings()
        model.lookForPhotos()
    }
    val actions = StartActions(model::change, onStart, onHistory, onVideo, model::deletePhotos)
    StartScreen(model.settings, actions, model.hasPhotos)
}

@Composable
fun StartScreen(settings: PracticeSettings, actions: StartActions, hasPhotos: Boolean = false) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.safeDrawingPadding().padding(Spacing.medium),
            Arrangement.spacedBy(Spacing.medium),
        ) {
            TopRow(actions)
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()),
                Arrangement.spacedBy(Spacing.large, Alignment.Bottom),
            ) {
                Intro()
                SwingSide(settings.leftHanded) { actions.onChange(settings.copy(leftHanded = it)) }
                ClubChoice(settings.club) { actions.onChange(settings.copy(club = it)) }
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
                    Sounds(settings, actions.onChange)
                    PhotoSwitch(
                        settings.swingPhotos,
                        hasPhotos,
                        onChange = { actions.onChange(settings.copy(swingPhotos = it)) },
                        onDeletePhotos = actions.onDeletePhotos,
                    )
                }
            }
            PrimaryButton(
                stringResource(R.string.golf_start_practice),
                actions.onStart,
                Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun TopRow(actions: StartActions) {
    Row(
        Modifier.fillMaxWidth(),
        Arrangement.spacedBy(Spacing.small),
        Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.app_name),
            Modifier.weight(1f),
            style = MaterialTheme.typography.headlineSmall,
        )
        IconAction(R.drawable.ic_video, stringResource(R.string.golf_video), actions.onVideo)
        IconAction(R.drawable.ic_history, stringResource(R.string.golf_history), actions.onHistory)
    }
}

@Composable
private fun Intro() {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Text(
            stringResource(R.string.golf_live_practice),
            style = MaterialTheme.typography.displaySmall,
        )
        Text(
            stringResource(R.string.golf_phone_position),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Composable
private fun SwingSide(leftHanded: Boolean, onChange: (Boolean) -> Unit) {
    val sides = listOf(true to R.string.golf_left_handed, false to R.string.golf_right_handed)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Text(
            stringResource(R.string.golf_swing_side),
            style = MaterialTheme.typography.titleMedium,
        )
        ChoiceRow(sides, leftHanded, onChange)
    }
}

@Composable
private fun ClubChoice(club: Club, onChange: (Club) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Text(
            stringResource(R.string.golf_club_question),
            style = MaterialTheme.typography.titleMedium,
        )
        ClubPicker(club, onChange)
    }
}

@Composable
private fun Sounds(settings: PracticeSettings, onChange: (PracticeSettings) -> Unit) {
    val hint = if (settings.soundOn) R.string.golf_sound_on_hint else R.string.golf_sound_off_hint
    SwitchPanel(stringResource(R.string.golf_sound_alerts), stringResource(hint), settings.soundOn) {
        onChange(settings.copy(soundOn = it))
    }
    if (settings.soundOn) {
        SwitchPanel(
            stringResource(R.string.golf_beep_during_swing),
            stringResource(R.string.golf_beep_hint),
            settings.beepDuringSwing,
        ) { onChange(settings.copy(beepDuringSwing = it)) }
    }
}
