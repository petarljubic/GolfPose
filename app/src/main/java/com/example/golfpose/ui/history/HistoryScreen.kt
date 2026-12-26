package com.example.golfpose.ui.history

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.golfpose.R
import com.example.golfpose.history.SwingRecord
import com.example.golfpose.history.byDay
import com.example.golfpose.history.recentSteadyRate
import com.example.golfpose.history.recentTempo
import com.example.golfpose.ui.components.ConfirmDialog
import com.example.golfpose.ui.components.GolfPanel
import com.example.golfpose.ui.components.HeadPeaks
import com.example.golfpose.ui.components.Metric
import com.example.golfpose.ui.components.ScreenHeader
import com.example.golfpose.ui.components.TempoRow
import com.example.golfpose.ui.components.Verdict
import com.example.golfpose.ui.components.ratioLabel
import com.example.golfpose.ui.theme.Spacing
import java.time.ZoneId

@Composable
fun HistoryRoute(onBack: () -> Unit, model: HistoryViewModel = viewModel()) {
    val swings by model.swings.collectAsStateWithLifecycle()
    var openedMs by rememberSaveable { mutableStateOf<Long?>(null) }
    val list = rememberLazyListState()
    val opened = swings.find { it.timeMs == openedMs }
    if (opened == null) {
        HistoryScreen(swings, onBack, model::delete, onOpen = { openedMs = it.timeMs }, list)
    } else {
        val photos by produceState<List<ShownPhoto>?>(null, opened) { value = model.photosOf(opened) }
        BackHandler { openedMs = null }
        SwingDetailsScreen(opened, photos, onBack = { openedMs = null })
    }
}

@Composable
fun HistoryScreen(
    swings: List<SwingRecord>,
    onBack: () -> Unit,
    onDelete: (SwingRecord) -> Unit,
    onOpen: (SwingRecord) -> Unit = {},
    list: LazyListState = rememberLazyListState(),
) {
    var toDelete by remember { mutableStateOf<SwingRecord?>(null) }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.safeDrawingPadding().padding(horizontal = Spacing.medium)) {
            ScreenHeader(stringResource(R.string.golf_history), onBack)
            if (swings.isEmpty()) {
                Text(
                    stringResource(R.string.golf_history_empty),
                    Modifier.padding(top = Spacing.large),
                    style = MaterialTheme.typography.bodyLarge,
                )
            } else {
                SwingList(swings, list, onOpen, onDelete = { toDelete = it })
            }
        }
    }
    toDelete?.let { swing ->
        ConfirmDialog(
            title = stringResource(R.string.golf_delete_question),
            confirm = stringResource(R.string.golf_delete_confirm),
            onConfirm = {
                onDelete(swing)
                toDelete = null
            },
            onDismiss = { toDelete = null },
        )
    }
}

@Composable
private fun SwingList(
    swings: List<SwingRecord>,
    list: LazyListState,
    onOpen: (SwingRecord) -> Unit,
    onDelete: (SwingRecord) -> Unit,
) {
    val zone = remember { ZoneId.systemDefault() }
    val days = remember(swings) { swings.byDay(zone) }
    LazyColumn(state = list, verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        item { Totals(swings) }
        days.forEach { day ->
            item {
                Text(
                    dayLabel(day.date),
                    Modifier.padding(top = Spacing.medium),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            items(day.swings) { SwingItem(it, zone, onOpen, onDelete) }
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
            swings.recentTempo()?.let { tempo ->
                Metric(
                    stringResource(R.string.golf_history_tempo, tempo.measured),
                    ratioLabel(tempo.ratio),
                    Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun SwingItem(
    swing: SwingRecord,
    zone: ZoneId,
    onOpen: (SwingRecord) -> Unit,
    onDelete: (SwingRecord) -> Unit,
) {
    val time = remember(swing) { timeLabel(swing, zone) }
    val open = Modifier.clip(MaterialTheme.shapes.large)
        .clickable(onClickLabel = stringResource(R.string.golf_details)) { onOpen(swing) }
    GolfPanel(open) {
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
        TempoRow(swing.tempo)
    }
}
