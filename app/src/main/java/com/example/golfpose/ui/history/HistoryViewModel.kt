package com.example.golfpose.ui.history

import android.app.Application
import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.golfpose.GolfPoseApplication
import com.example.golfpose.history.SwingPhoto
import com.example.golfpose.history.SwingRecord
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HistoryViewModel(application: Application) : AndroidViewModel(application) {

    private val history = (application as GolfPoseApplication).history
    private val photos = (application as GolfPoseApplication).photos
    val swings = history.swings

    init {
        change { history.load() }
    }

    fun delete(swing: SwingRecord) = change {
        photos.delete(swing.timeMs)
        history.remove(swing)
    }

    suspend fun photosOf(swing: SwingRecord): List<ShownPhoto> = try {
        val saved = photos.load(swing.timeMs)
        withContext(Dispatchers.Default) { saved.mapNotNull { it.decode() } }
    } catch (e: IOException) {
        Log.e("GolfPose", "Couldn't read the photos", e)
        emptyList()
    }

    private fun SwingPhoto.decode() = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size)
        ?.let { ShownPhoto(moment, it.asImageBitmap(), head, body) }

    private fun change(action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
            } catch (e: IOException) {
                Log.e("GolfPose", "Swing history error", e)
            }
        }
    }
}
