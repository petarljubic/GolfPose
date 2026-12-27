package com.example.golfpose.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.golfpose.R
import com.example.golfpose.history.SwingRecord
import com.example.golfpose.history.byClub
import com.example.golfpose.history.recentSteadyRate
import com.example.golfpose.history.recentTempo
import com.example.golfpose.ui.components.GolfPanel
import com.example.golfpose.ui.components.Metric
import com.example.golfpose.ui.components.clubLabel
import com.example.golfpose.ui.components.ratioLabel
import com.example.golfpose.ui.theme.Spacing

@Composable
internal fun HistoryTotals(swings: List<SwingRecord>) {
    val clubs = remember(swings) { swings.byClub() }
    GolfPanel {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.medium)) {
            clubs.forEach { (club, swings) ->
                Column {
                    if (club != null || clubs.size > 1) {
                        Text(stringResource(clubLabel(club)), style = MaterialTheme.typography.titleMedium)
                    }
                    Totals(swings)
                }
            }
        }
    }
}

@Composable
private fun Totals(swings: List<SwingRecord>) {
    Row(Modifier.fillMaxWidth()) {
        Metric(
            stringResource(R.string.golf_history_total),
            swings.size.toString(),
            Modifier.weight(1f),
        )
        swings.recentSteadyRate()?.let { rate ->
            Metric(
                stringResource(R.string.golf_history_steady, rate.measured),
                stringResource(R.string.golf_percent, rate.percent),
                Modifier.weight(1f),
            )
        }
        swings.recentTempo()?.let { tempo ->
            Metric(
                stringResource(R.string.golf_history_tempo, tempo.measured),
                ratioLabel(tempo.ratio),
                Modifier.weight(1f),
            )
        }
    }
}
