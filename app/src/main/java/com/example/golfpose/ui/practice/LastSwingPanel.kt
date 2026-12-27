package com.example.golfpose.ui.practice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import com.example.golfpose.R
import com.example.golfpose.swing.HeadFault
import com.example.golfpose.swing.HeadSummary
import com.example.golfpose.swing.SwingSummary
import com.example.golfpose.swing.mainFault
import com.example.golfpose.swing.peakOf
import com.example.golfpose.ui.components.GolfPanel
import com.example.golfpose.ui.components.HeadPeaks
import com.example.golfpose.ui.components.HipSlideRow
import com.example.golfpose.ui.components.TempoRow
import com.example.golfpose.ui.components.TowardTargetRow
import com.example.golfpose.ui.components.heightLabel
import com.example.golfpose.ui.components.percent
import com.example.golfpose.ui.components.phaseLabel
import com.example.golfpose.ui.components.sideLabel
import com.example.golfpose.ui.components.verdictColor
import com.example.golfpose.ui.components.verdictLabel
import com.example.golfpose.ui.theme.Spacing

/** Large enough to read from where the golfer stands. */
@Composable
internal fun LastSwingPanel(swing: SwingSummary) {
    val head = swing.head
    val fault = head?.mainFault()
    GolfPanel {
        when {
            head == null -> {
                BigVerdict(null)
                HeadPeaks(null)
            }
            fault == null -> {
                BigVerdict(head)
                BothPeaks(head)
            }
            else -> {
                Fault(head, fault)
                BothPeaks(head)
            }
        }
        TowardTargetRow(head?.towardTarget)
        HipSlideRow(swing.hips)
        TempoRow(swing.tempo)
    }
}

@Composable
private fun BigVerdict(head: HeadSummary?) {
    val style = with(MaterialTheme.typography) { if (head == null) displaySmall else displayLarge }
    Text(stringResource(verdictLabel(head)), color = verdictColor(head), style = style)
}

@Composable
private fun Fault(head: HeadSummary, fault: HeadFault) {
    val peak = head.peakOf(fault)
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.golf_percent, percent(peak.value)),
            color = verdictColor(head),
            style = MaterialTheme.typography.displayLarge,
        )
        Column {
            Text(stringResource(verdictLabel(head)), style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(phaseLabel(peak.phase)), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun BothPeaks(head: HeadSummary) = Text(
    stringResource(
        R.string.golf_both_peaks,
        stringResource(sideLabel(head.awayFromTarget.value)),
        percent(head.awayFromTarget.value),
        stringResource(heightLabel(head.rise.value)),
        percent(head.rise.value),
    ),
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    style = MaterialTheme.typography.bodyMedium,
)
