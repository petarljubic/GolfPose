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

@Composable
fun GolfPoseApp() {
    var showHistory by rememberSaveable { mutableStateOf(false) }
    if (showHistory) {
        BackHandler { showHistory = false }
        HistoryRoute(onBack = { showHistory = false })
    } else {
        CameraPermission { PracticeRoute(onHistory = { showHistory = true }) }
    }
}
