package com.example.golfpose.ui.practice

import android.app.Application
import android.os.SystemClock
import android.util.Log
import androidx.camera.core.Preview
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.viewModelScope
import com.example.golfpose.GolfPoseApplication
import com.example.golfpose.history.SwingRecord
import com.example.golfpose.pose.PoseCamera
import com.example.golfpose.pose.PoseFrame
import com.example.golfpose.sway.SwayState
import com.example.golfpose.sway.SwayTracker
import com.example.golfpose.swing.SwingDetector
import com.example.golfpose.swing.SwingSummary
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch

data class PracticeState(
    val frame: PoseFrame? = null,
    val sway: SwayState = SwayState.NoSetup,
    val lastSwing: SwingSummary? = null,
    val error: String? = null,
)

class PracticeViewModel(application: Application) : AndroidViewModel(application) {

    private val settings = (application as GolfPoseApplication).settings
    private var leftHanded = settings.read().leftHanded
    private var tracker = SwayTracker(leftHanded)
    private val swingDetector = SwingDetector()
    private val sounds = SoundCues()
    private val history = (application as GolfPoseApplication).history
    private val camera = PoseCamera(
        context = application,
        // The pose model answers on its own thread.
        onFrame = { frame -> viewModelScope.launch { onFrame(frame) } },
        onError = { error -> viewModelScope.launch { showError(error) } },
    )

    var state by mutableStateOf(PracticeState())
        private set
    var useFrontCamera by mutableStateOf(true)
        private set

    fun useSavedSettings() {
        val saved = settings.read()
        sounds.isOn = saved.soundOn
        if (saved.leftHanded == leftHanded) return
        leftHanded = saved.leftHanded
        tracker = SwayTracker(leftHanded)
        forgetSetup()
    }

    suspend fun startCamera(owner: LifecycleOwner, surface: Preview.SurfaceProvider) = try {
        useFrontCamera = camera.start(owner, surface, preferFront = useFrontCamera)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        showError(e)
    }

    fun stopCamera() = camera.stop()

    fun switchCamera() {
        forgetSetup()
        useFrontCamera = !useFrontCamera
    }

    private fun forgetSetup() {
        tracker.reset()
        swingDetector.reset()
        state = PracticeState()
    }

    fun saveSetup() {
        tracker.startSetup(SystemClock.uptimeMillis())
        swingDetector.reset()
        state = state.copy(lastSwing = null, error = null)
    }

    private fun onFrame(frame: PoseFrame) {
        val sway = tracker.update(frame.points, frame.timeMs, useFrontCamera)
        sounds.update(sway)
        val swing = swingDetector.update(frame, tracker.targetSign(useFrontCamera), sway)
        state = state.copy(frame = frame, sway = sway, lastSwing = swing ?: state.lastSwing)
        if (swing != null) save(swing)
    }

    private fun save(swing: SwingSummary) = viewModelScope.launch {
        try {
            history.add(SwingRecord(System.currentTimeMillis(), swing.head))
        } catch (e: IOException) {
            showError(e)
        }
    }

    private fun showError(e: Exception) {
        Log.e("GolfPose", "Practice error", e)
        state = state.copy(error = e.message ?: e.javaClass.simpleName)
    }

    override fun onCleared() {
        camera.close()
        sounds.close()
    }
}
