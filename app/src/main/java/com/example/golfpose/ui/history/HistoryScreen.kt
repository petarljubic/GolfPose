package com.example.golfpose.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.golfpose.R
import com.example.golfpose.history.SwingRecord
import com.example.golfpose.history.byDay
import com.example.golfpose.history.recentSteadyRate
import com.example.golfpose.ui.components.GolfPanel
import com.example.golfpose.ui.components.HeadPeaks
import com.example.golfpose.ui.components.IconAction
import com.example.golfpose.ui.components.Metric
import com.example.golfpose.ui.components.Verdict
import com.example.golfpose.ui.theme.Spacing
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun HistoryRoute(onBack: () -> Unit, model: HistoryViewModel = viewModel()) {
    val swings by model.swings.collectAsStateWithLifecycle()
    HistoryScreen(swings, onBack, onDelete = { model.delete(it) })
}

@Composable
fun HistoryScreen(
    swings: List<SwingRecord>,
    onBack: () -> Unit,
    onDelete: (SwingRecord) -> Unit,
) {
    var toDelete by remember { mutableStateOf<SwingRecord?>(null) }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.safeDrawingPadding().padding(horizontal = Spacing.medium)) {
            Header(onBack)
            if (swings.isEmpty()) {
                Text(
                    stringResource(R.string.golf_history_empty),
                    Modifier.padding(top = Spacing.large),
                    style = MaterialTheme.typography.bodyLarge,
                )
            } else {
                SwingList(swings, onDelete = { toDelete = it })
            }
        }
    }
    toDelete?.let { swing ->
        DeleteDialog(
            onConfirm = {
                onDelete(swing)
                toDelete = null
            },
            onDismiss = { toDelete = null },
        )
    }
}

@Composable
private fun Header(onBack: () -> Unit) {
    Row(
        Modifier.padding(vertical = Spacing.medium),
        Arrangement.spacedBy(Spacing.medium),
        Alignment.CenterVertically,
    ) {
        IconAction(R.drawable.ic_back, stringResource(R.string.golf_navigate_back), onBack)
        Text(stringResource(R.string.golf_history), style = MaterialTheme.typography.headlineSmall)
    }
}

@Composable
private fun SwingList(swings: List<SwingRecord>, onDelete: (SwingRecord) -> Unit) {
    val zone = remember { ZoneId.systemDefault() }
    val days = remember(swings) { swings.byDay(zone) }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        item { Totals(swings) }
        days.forEach { day ->
            item {
                Text(
                    dayLabel(day.date),
                    Modifier.padding(top = Spacing.medium),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            items(day.swings) { SwingItem(it, zone, onDelete) }
        }
    }
}

@Composable
private fun Totals(swings: List<SwingRecord>) {
    GolfPanel {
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
        }
    }
}

@Composable
private fun SwingItem(swing: SwingRecord, zone: ZoneId, onDelete: (SwingRecord) -> Unit) {
    val time = remember(swing) { TIME.format(Instant.ofEpochMilli(swing.timeMs).atZone(zone)) }
    GolfPanel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Verdict(swing.head, Modifier.weight(1f))
            Text(
                time,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            IconButton({ onDelete(swing) }) {
                Icon(
                    painterResource(R.drawable.ic_delete),
                    stringResource(R.string.golf_delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        HeadPeaks(swing.head)
    }
}

@Composable
private fun DeleteDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onConfirm) { Text(stringResource(R.string.golf_delete_confirm)) }
        },
        dismissButton = {
            TextButton(onDismiss) { Text(stringResource(R.string.golf_cancel)) }
        },
        title = { Text(stringResource(R.string.golf_delete_question)) },
    )
}

@Composable
private fun dayLabel(date: LocalDate) =
    if (date == LocalDate.now()) stringResource(R.string.golf_today) else DAY.format(date)

private val TIME = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
private val DAY = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
