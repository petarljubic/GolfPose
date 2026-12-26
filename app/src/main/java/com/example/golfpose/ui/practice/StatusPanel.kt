package com.example.golfpose.ui.practice

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.example.golfpose.R
import com.example.golfpose.sway.SwayState
import com.example.golfpose.ui.components.GolfPanel
import com.example.golfpose.ui.components.Metric
import com.example.golfpose.ui.components.heightLabel
import com.example.golfpose.ui.components.percent
import com.example.golfpose.ui.components.sideLabel

@Composable
internal fun StatusPanel(state: PracticeState) {
    val sway = state.sway
    val message = state.error?.let { stringResource(R.string.golf_error, it) } ?: message(sway)
    GolfPanel(isWarning = sway is SwayState.Tracking && sway.isWarning) {
        if (message != null) {
            Text(
                message,
                Modifier.fillMaxWidth(),
                color = if (sway is SwayState.Ready) MaterialTheme.colorScheme.primary else Color.Unspecified,
                style = with(MaterialTheme.typography) { if (sway is SwayState.Ready) displaySmall else headlineSmall },
                textAlign = TextAlign.Center,
            )
        } else if (sway is SwayState.Tracking) {
            LiveMovement(sway)
        }
    }
}

@Composable
private fun message(sway: SwayState): String? = when (sway) {
    SwayState.NoSetup -> stringResource(R.string.golf_stand_still)
    SwayState.Ready -> stringResource(R.string.golf_ready)
    SwayState.NoBody -> stringResource(R.string.golf_no_body)
    SwayState.HoldStill -> stringResource(R.string.golf_hold)
    is SwayState.Countdown -> stringResource(R.string.golf_countdown, sway.seconds)
    is SwayState.Tracking ->
        if (sway.feetMoved) stringResource(R.string.golf_feet_moved) else null
}

@Composable
private fun LiveMovement(sway: SwayState.Tracking) {
    Row(Modifier.fillMaxWidth()) {
        Metric(
            label = stringResource(sideLabel(sway.awayFromTarget)),
            value = stringResource(R.string.golf_percent, percent(sway.awayFromTarget)),
            modifier = Modifier.weight(1f),
            color = metricColor(sway.warnSway),
        )
        Metric(
            label = stringResource(heightLabel(sway.rise)),
            value = stringResource(R.string.golf_percent, percent(sway.rise)),
            modifier = Modifier.weight(1f),
            color = metricColor(sway.warnRise),
        )
    }
}

@Composable
private fun metricColor(warn: Boolean) =
    if (warn) MaterialTheme.colorScheme.error else Color.Unspecified
