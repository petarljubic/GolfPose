package com.example.golfpose.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.golfpose.ui.history.HistoryRoute
import com.example.golfpose.ui.practice.CameraPermission
import com.example.golfpose.ui.practice.PracticeRoute
import com.example.golfpose.ui.start.StartRoute
import com.example.golfpose.ui.theme.GolfTheme
import com.example.golfpose.ui.video.VideoRoute

private enum class Screen { START, PRACTICE, HISTORY, VIDEO }

@Composable
fun GolfPoseApp() {
    var screen by rememberSaveable { mutableStateOf(Screen.START) }
    val goBack = { screen = Screen.START }
    BackHandler(enabled = screen != Screen.START, onBack = goBack)
    GolfTheme(isCamera = screen == Screen.PRACTICE) {
        when (screen) {
            Screen.START -> StartRoute(
                onStart = { screen = Screen.PRACTICE },
                onHistory = { screen = Screen.HISTORY },
                onVideo = { screen = Screen.VIDEO },
            )
            Screen.PRACTICE -> CameraPermission(onBack = goBack) { PracticeRoute(onBack = goBack) }
            Screen.HISTORY -> HistoryRoute(onBack = goBack)
            Screen.VIDEO -> VideoRoute(onBack = goBack)
        }
    }
}
