package com.example.golfpose.ui.video

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.golfpose.R
import com.example.golfpose.swing.RecordingProblem
import com.example.golfpose.ui.components.PrimaryButton
import com.example.golfpose.ui.components.ScreenHeader
import com.example.golfpose.ui.theme.Spacing

class VideoActions(
    val onBack: () -> Unit = {},
    val onChoose: () -> Unit = {},
    val onCancel: () -> Unit = {},
    val onSelectSwing: (Int) -> Unit = {},
    val onShowMoment: (Long) -> Unit = {},
)

@Composable
fun VideoRoute(onBack: () -> Unit, model: VideoViewModel = viewModel()) {
    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { video: Uri? ->
        video?.let(model::analyze)
    }
    val leave = {
        model.clear()
        onBack()
    }
    val actions = VideoActions(
        onBack = leave,
        onChoose = { picker.launch(PickVisualMediaRequest(PickVisualMedia.VideoOnly)) },
        onCancel = model::clear,
        onSelectSwing = model::selectSwing,
        onShowMoment = model::showMoment,
    )
    VideoScreen(model.state, actions)
}

@Composable
fun VideoScreen(state: VideoState, actions: VideoActions) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.safeDrawingPadding().padding(horizontal = Spacing.medium).padding(bottom = Spacing.medium),
            Arrangement.spacedBy(Spacing.medium),
        ) {
            ScreenHeader(stringResource(R.string.golf_video), actions.onBack)
            when (state) {
                VideoState.Empty -> Intro(actions.onChoose)
                is VideoState.Analyzing -> Progress(state.progress, actions.onCancel)
                is VideoState.Failed ->
                    Retry(stringResource(R.string.golf_video_failed, state.reason), actions.onChoose)
                is VideoState.NoSwings -> NoSwings(state.problem, actions.onChoose)
                is VideoState.Review -> SwingReview(state, actions)
            }
        }
    }
}

@Composable
private fun Intro(onChoose: () -> Unit) {
    Text(stringResource(R.string.golf_video_intro), style = MaterialTheme.typography.bodyLarge)
    Text(
        stringResource(R.string.golf_video_private),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
    PrimaryButton(stringResource(R.string.golf_video_choose), onChoose, Modifier.fillMaxWidth())
}

@Composable
private fun Progress(progress: Float, onCancel: () -> Unit) {
    Text(
        stringResource(R.string.golf_video_analyzing, (progress * 100).toInt()),
        style = MaterialTheme.typography.bodyLarge,
    )
    LinearProgressIndicator(
        { progress },
        Modifier.fillMaxWidth().height(Spacing.small),
        trackColor = MaterialTheme.colorScheme.surfaceVariant,
    )
    PrimaryButton(stringResource(R.string.golf_cancel), onCancel, Modifier.fillMaxWidth())
}

@Composable
private fun NoSwings(problem: RecordingProblem?, onChoose: () -> Unit) {
    val message = when (problem) {
        RecordingProblem.BODY_NOT_VISIBLE -> R.string.golf_video_no_body
        RecordingProblem.FILMED_FROM_THE_SIDE, null -> R.string.golf_video_no_swings
    }
    if (problem == RecordingProblem.FILMED_FROM_THE_SIDE) SideViewWarning()
    Retry(stringResource(message), onChoose)
}

@Composable
private fun Retry(message: String, onChoose: () -> Unit) {
    Text(message, style = MaterialTheme.typography.bodyLarge)
    PrimaryButton(stringResource(R.string.golf_video_choose_other), onChoose, Modifier.fillMaxWidth())
}
