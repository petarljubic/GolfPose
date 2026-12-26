package com.example.golfpose.ui.start

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.golfpose.R
import com.example.golfpose.settings.PracticeSettings
import com.example.golfpose.ui.components.GolfPanel
import com.example.golfpose.ui.components.IconAction
import com.example.golfpose.ui.components.PrimaryButton
import com.example.golfpose.ui.theme.Spacing

class StartActions(
    val onChange: (PracticeSettings) -> Unit = {},
    val onStart: () -> Unit = {},
    val onHistory: () -> Unit = {},
    val onVideo: () -> Unit = {},
)

@Composable
fun StartRoute(
    onStart: () -> Unit,
    onHistory: () -> Unit,
    onVideo: () -> Unit,
    model: StartViewModel = viewModel(),
) = StartScreen(model.settings, StartActions(model::change, onStart, onHistory, onVideo))

@Composable
fun StartScreen(settings: PracticeSettings, actions: StartActions) {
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
                Sounds(settings, actions.onChange)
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
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            sides.forEachIndexed { index, (isLeft, label) ->
                SegmentedButton(
                    selected = leftHanded == isLeft,
                    onClick = { onChange(isLeft) },
                    shape = SegmentedButtonDefaults.itemShape(index, sides.size),
                    modifier = Modifier.heightIn(min = 56.dp),
                ) { Text(stringResource(label), style = MaterialTheme.typography.bodyLarge) }
            }
        }
    }
}

@Composable
private fun Sounds(settings: PracticeSettings, onChange: (PracticeSettings) -> Unit) {
    val hint = if (settings.soundOn) R.string.golf_sound_on_hint else R.string.golf_sound_off_hint
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        SwitchPanel(R.string.golf_sound_alerts, hint, settings.soundOn) {
            onChange(settings.copy(soundOn = it))
        }
        if (settings.soundOn) {
            SwitchPanel(R.string.golf_beep_during_swing, R.string.golf_beep_hint, settings.beepDuringSwing) {
                onChange(settings.copy(beepDuringSwing = it))
            }
        }
    }
}

@Composable
private fun SwitchPanel(
    @StringRes title: Int,
    @StringRes hint: Int,
    isOn: Boolean,
    onChange: (Boolean) -> Unit,
) {
    GolfPanel(Modifier.toggleable(isOn, role = Role.Switch, onValueChange = onChange)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(hint),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Switch(checked = isOn, onCheckedChange = null)
        }
    }
}
