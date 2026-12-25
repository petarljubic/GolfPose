package com.example.golfpose.ui.practice

import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.golfpose.R
import com.example.golfpose.swing.SwingSummary
import com.example.golfpose.ui.components.GolfPanel
import com.example.golfpose.ui.components.HeadPeaks
import com.example.golfpose.ui.components.IconAction
import com.example.golfpose.ui.components.PoseOverlay
import com.example.golfpose.ui.components.PrimaryButton
import com.example.golfpose.ui.components.Verdict
import com.example.golfpose.ui.theme.Spacing

@Composable
fun PracticeRoute(
    onHistory: () -> Unit,
    onVideo: () -> Unit,
    model: PracticeViewModel = viewModel(),
) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        CameraPreview(model)
        PoseOverlay({ model.state.frame }, Modifier.fillMaxSize(), { model.state.sway })
        PracticeControls(
            state = model.state,
            onSaveSetup = model::saveSetup,
            onSwitchCamera = model::switchCamera,
            onHistory = onHistory,
            onVideo = onVideo,
        )
    }
}

@Composable
private fun CameraPreview(model: PracticeViewModel) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val preview = remember {
        PreviewView(context).apply { scaleType = PreviewView.ScaleType.FIT_CENTER }
    }
    LaunchedEffect(owner, model.useFrontCamera) {
        model.startCamera(owner, preview.surfaceProvider)
    }
    DisposableEffect(Unit) { onDispose { model.stopCamera() } }
    AndroidView({ preview }, Modifier.fillMaxSize())
}

@Composable
fun PracticeControls(
    state: PracticeState,
    onSaveSetup: () -> Unit,
    onSwitchCamera: () -> Unit,
    onHistory: () -> Unit,
    onVideo: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(Spacing.medium),
        Arrangement.spacedBy(Spacing.medium),
    ) {
        StatusPanel(state)
        Spacer(Modifier.weight(1f))
        state.lastSwing?.let { LastSwingPanel(it) }
        Row(
            Modifier.fillMaxWidth(),
            Arrangement.spacedBy(Spacing.small),
            Alignment.CenterVertically,
        ) {
            IconAction(R.drawable.ic_history, stringResource(R.string.golf_history), onHistory)
            IconAction(R.drawable.ic_video, stringResource(R.string.golf_video), onVideo)
            PrimaryButton(stringResource(R.string.golf_set), onSaveSetup, Modifier.weight(1f))
            IconAction(
                R.drawable.ic_switch_camera,
                stringResource(R.string.golf_switch),
                onSwitchCamera,
            )
        }
    }
}

@Composable
private fun LastSwingPanel(swing: SwingSummary) {
    GolfPanel {
        Row(Modifier.fillMaxWidth().padding(bottom = Spacing.small)) {
            Text(
                stringResource(R.string.golf_last_swing),
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
            )
            Verdict(swing.head)
        }
        HeadPeaks(swing.head)
    }
}
