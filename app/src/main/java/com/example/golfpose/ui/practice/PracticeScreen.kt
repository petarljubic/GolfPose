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
import com.example.golfpose.swing.Club
import com.example.golfpose.ui.components.ClubPicker
import com.example.golfpose.ui.components.IconAction
import com.example.golfpose.ui.components.PoseOverlay
import com.example.golfpose.ui.components.SecondaryButton
import com.example.golfpose.ui.theme.Spacing

class PracticeActions(
    val onSaveSetup: () -> Unit = {},
    val onClearSetup: () -> Unit = {},
    val onSwitchCamera: () -> Unit = {},
    val onChangeClub: (Club) -> Unit = {},
    val onBack: () -> Unit = {},
)

@Composable
fun PracticeRoute(onBack: () -> Unit, model: PracticeViewModel = viewModel()) {
    LaunchedEffect(Unit) { model.useSavedSettings() }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        CameraPreview(model)
        PoseOverlay({ model.state.frame }, Modifier.fillMaxSize(), { model.state.sway })
        PracticeControls(
            model.state,
            PracticeActions(
                onSaveSetup = model::saveSetup,
                onClearSetup = model::clearSetup,
                onSwitchCamera = model::switchCamera,
                onChangeClub = model::changeClub,
                onBack = onBack,
            ),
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
fun PracticeControls(state: PracticeState, actions: PracticeActions) {
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(Spacing.medium),
        Arrangement.spacedBy(Spacing.medium),
    ) {
        StatusPanel(state)
        Spacer(Modifier.weight(1f))
        state.lastSwing?.let { LastSwingPanel(it) }
        ClubPicker(state.club, actions.onChangeClub)
        Row(
            Modifier.fillMaxWidth(),
            Arrangement.spacedBy(Spacing.small),
            Alignment.CenterVertically,
        ) {
            IconAction(R.drawable.ic_back, stringResource(R.string.golf_navigate_back), actions.onBack)
            SecondaryButton(
                stringResource(if (state.usesSavedSetup) R.string.golf_clear_setup else R.string.golf_set),
                if (state.usesSavedSetup) actions.onClearSetup else actions.onSaveSetup,
                Modifier.weight(1f),
            )
            IconAction(
                R.drawable.ic_switch_camera,
                stringResource(R.string.golf_switch),
                actions.onSwitchCamera,
            )
        }
    }
}
