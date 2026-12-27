package com.example.golfpose.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.golfpose.R
import com.example.golfpose.swing.Club

/** One button for each choice, with the label it shows. */
@Composable
fun <T> ChoiceRow(choices: List<Pair<T, Int>>, selected: T, onChange: (T) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        choices.forEachIndexed { index, (choice, label) ->
            SegmentedButton(
                selected = choice == selected,
                onClick = { onChange(choice) },
                shape = SegmentedButtonDefaults.itemShape(index, choices.size),
                modifier = Modifier.heightIn(min = 56.dp),
                colors = SegmentedButtonDefaults.colors(inactiveContainerColor = MaterialTheme.colorScheme.surface),
            ) { Text(stringResource(label), style = MaterialTheme.typography.bodyLarge) }
        }
    }
}

@Composable
fun ClubPicker(club: Club, onChange: (Club) -> Unit) =
    ChoiceRow(Club.entries.map { it to clubLabel(it) }, club, onChange)

@StringRes
fun clubLabel(club: Club?) = when (club) {
    Club.DRIVER -> R.string.golf_club_driver
    Club.OTHER -> R.string.golf_club_other
    null -> R.string.golf_club_unknown
}
