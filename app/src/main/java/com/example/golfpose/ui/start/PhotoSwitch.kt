package com.example.golfpose.ui.start

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.example.golfpose.R
import com.example.golfpose.history.SwingPhotos
import com.example.golfpose.ui.components.ConfirmDialog
import com.example.golfpose.ui.components.SwitchPanel

private enum class Question { TURN_ON, DELETE_SAVED }

@Composable
internal fun PhotoSwitch(
    isOn: Boolean,
    hasPhotos: Boolean,
    onChange: (Boolean) -> Unit,
    onDeletePhotos: () -> Unit,
) {
    var question by rememberSaveable { mutableStateOf<Question?>(null) }
    val hint = if (isOn) R.string.golf_photos_on_hint else R.string.golf_photos_off_hint
    SwitchPanel(stringResource(R.string.golf_photos), stringResource(hint, SwingPhotos.KEPT_SWINGS), isOn) { turnOn ->
        if (turnOn) {
            question = Question.TURN_ON
        } else {
            onChange(false)
            if (hasPhotos) question = Question.DELETE_SAVED
        }
    }
    val close = { question = null }
    when (question) {
        Question.TURN_ON -> TurnOnDialog(onConfirm = {
            onChange(true)
            close()
        }, onDismiss = close)
        Question.DELETE_SAVED -> DeleteSavedDialog(onConfirm = {
            onDeletePhotos()
            close()
        }, onDismiss = close)
        null -> Unit
    }
}

@Composable
private fun TurnOnDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) = ConfirmDialog(
    title = stringResource(R.string.golf_photos_question),
    text = stringResource(R.string.golf_photos_info, SwingPhotos.KEPT_SWINGS),
    confirm = stringResource(R.string.golf_photos_turn_on),
    onConfirm = onConfirm,
    onDismiss = onDismiss,
)

@Composable
private fun DeleteSavedDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) = ConfirmDialog(
    title = stringResource(R.string.golf_photos_delete_question),
    text = stringResource(R.string.golf_photos_delete_info),
    confirm = stringResource(R.string.golf_photos_delete),
    dismiss = stringResource(R.string.golf_photos_keep),
    onConfirm = onConfirm,
    onDismiss = onDismiss,
)
