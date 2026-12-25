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
import com.example.golfpose.ui.video.VideoRoute

private enum class Screen { PRACTICE, HISTORY, VIDEO }

@Composable
fun GolfPoseApp() {
    var screen by rememberSaveable { mutableStateOf(Screen.PRACTICE) }
    val goBack = { screen = Screen.PRACTICE }
    BackHandler(enabled = screen != Screen.PRACTICE, onBack = goBack)
    when (screen) {
        Screen.PRACTICE -> CameraPermission {
            PracticeRoute(onHistory = { screen = Screen.HISTORY }, onVideo = { screen = Screen.VIDEO })
        }
        Screen.HISTORY -> HistoryRoute(onBack = goBack)
        Screen.VIDEO -> VideoRoute(onBack = goBack)
    }
}
