package com.example.golfpose.ui.start

import android.app.Application
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.golfpose.GolfPoseApplication
import com.example.golfpose.settings.PracticeSettings
import java.io.IOException
import kotlinx.coroutines.launch

class StartViewModel(application: Application) : AndroidViewModel(application) {

    private val store = (application as GolfPoseApplication).settings
    private val photos = (application as GolfPoseApplication).photos

    var settings by mutableStateOf(store.read())
        private set

    var hasPhotos by mutableStateOf(false)
        private set

    fun change(changed: PracticeSettings) {
        settings = changed
        store.save(changed)
    }

    suspend fun lookForPhotos() {
        hasPhotos = !photos.isEmpty()
    }

    fun deletePhotos() {
        viewModelScope.launch {
            try {
                photos.deleteAll()
            } catch (e: IOException) {
                Log.e("GolfPose", "Couldn't delete the photos", e)
            }
            lookForPhotos()
        }
    }
}
