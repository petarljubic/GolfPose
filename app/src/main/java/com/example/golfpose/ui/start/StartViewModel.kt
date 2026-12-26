package com.example.golfpose.ui.start

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.example.golfpose.GolfPoseApplication
import com.example.golfpose.settings.PracticeSettings

class StartViewModel(application: Application) : AndroidViewModel(application) {

    private val store = (application as GolfPoseApplication).settings

    var settings by mutableStateOf(store.read())
        private set

    fun change(changed: PracticeSettings) {
        settings = changed
        store.save(changed)
    }
}
