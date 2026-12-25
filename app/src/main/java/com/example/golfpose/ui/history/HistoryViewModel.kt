package com.example.golfpose.ui.history

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.golfpose.GolfPoseApplication
import com.example.golfpose.history.SwingRecord
import java.io.IOException
import kotlinx.coroutines.launch

class HistoryViewModel(application: Application) : AndroidViewModel(application) {

    private val history = (application as GolfPoseApplication).history
    val swings = history.swings

    init {
        change { history.load() }
    }

    fun delete(swing: SwingRecord) = change { history.remove(swing) }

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
