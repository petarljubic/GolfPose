package com.example.golfpose.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.golfpose.R
import com.example.golfpose.swing.HeadFault
import com.example.golfpose.swing.HeadPeak
import com.example.golfpose.swing.HeadSummary
import com.example.golfpose.swing.SwingPhase
import com.example.golfpose.swing.mainFault
import com.example.golfpose.swing.peakOf
import com.example.golfpose.ui.theme.Spacing
import kotlin.math.abs
import kotlin.math.roundToInt

@StringRes
fun sideLabel(back: Float) = if (back >= 0) R.string.golf_back else R.string.golf_forward

@StringRes
fun heightLabel(rise: Float) = if (rise >= 0) R.string.golf_up else R.string.golf_down

fun percent(value: Float) = (abs(value) * 100).roundToInt()

@Composable
fun Verdict(head: HeadSummary?, modifier: Modifier = Modifier) {
    val fault = head?.mainFault()
    val text = stringResource(verdictLabel(head))
    Text(
        if (fault == null) text else stringResource(R.string.golf_fault, text, percent(head.peakOf(fault).value)),
        modifier,
        verdictColor(head),
        style = MaterialTheme.typography.titleMedium,
    )
}

@StringRes
internal fun verdictLabel(head: HeadSummary?) = when (head?.mainFault()) {
    HeadFault.SWAY -> R.string.golf_head_sway
    HeadFault.LIFT -> R.string.golf_head_lift
    null -> if (head == null) R.string.golf_swing_unknown else R.string.golf_swing_steady
}

@Composable
internal fun verdictColor(head: HeadSummary?) = when {
    head == null -> MaterialTheme.colorScheme.onSurfaceVariant
    head.tooMuch -> MaterialTheme.colorScheme.error
    else -> MaterialTheme.colorScheme.primary
}

@Composable
fun HeadPeaks(head: HeadSummary?, modifier: Modifier = Modifier) {
    if (head == null) {
        Text(
            stringResource(R.string.golf_swing_no_head),
            modifier,
            style = MaterialTheme.typography.bodyMedium,
        )
        return
    }
    Column(modifier) {
        PeakRow(sideLabel(head.awayFromTarget.value), head.awayFromTarget)
        PeakRow(heightLabel(head.rise.value), head.rise)
    }
}

@Composable
internal fun PeakRow(@StringRes label: Int, peak: HeadPeak) = ValueRow(
    stringResource(label),
    stringResource(R.string.golf_peak, percent(peak.value), stringResource(phaseLabel(peak.phase))),
)

@Composable
internal fun ValueRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Spacing.small)) {
        Text(
            label,
            Modifier.weight(1f),
            MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@StringRes
internal fun phaseLabel(phase: SwingPhase) = when (phase) {
    SwingPhase.BACKSWING -> R.string.golf_phase_backswing
    SwingPhase.TOP -> R.string.golf_phase_top
    SwingPhase.DOWNSWING -> R.string.golf_phase_downswing
    SwingPhase.IMPACT -> R.string.golf_phase_impact
}
