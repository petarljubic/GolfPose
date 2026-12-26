package com.example.golfpose.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.golfpose.R
import com.example.golfpose.swing.Tempo

@Composable
fun ratioLabel(ratio: Float) = stringResource(R.string.golf_tempo_ratio, ratio)

@Composable
fun TempoRow(tempo: Tempo?) {
    if (tempo != null) ValueRow(stringResource(R.string.golf_tempo), ratioLabel(tempo.ratio))
}

@Composable
fun TempoDetails(tempo: Tempo) {
    Column {
        TempoRow(tempo)
        Text(
            stringResource(R.string.golf_tempo_times, tempo.backswingMs / 1_000f, tempo.downswingMs / 1_000f),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
