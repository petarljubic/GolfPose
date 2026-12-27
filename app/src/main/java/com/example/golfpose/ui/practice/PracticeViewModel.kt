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
import com.example.golfpose.pose.PoseCamera
import com.example.golfpose.pose.PoseFrame
import com.example.golfpose.pose.RecentImages
import com.example.golfpose.sway.SwayState
import com.example.golfpose.swing.Club
import com.example.golfpose.swing.LivePractice
import com.example.golfpose.swing.SwingSummary
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch

data class PracticeState(
    val frame: PoseFrame? = null,
    val sway: SwayState = SwayState.NoSetup,
    val lastSwing: SwingSummary? = null,
    val usesSavedSetup: Boolean = false,
    val club: Club = Club.OTHER,
    val error: String? = null,
)

class PracticeViewModel(application: Application) : AndroidViewModel(application) {

    private val settings = (application as GolfPoseApplication).settings
    private var leftHanded = settings.read().leftHanded
    private var practice = LivePractice(leftHanded)
    private val sounds = SoundCues()
    private val images = RecentImages()
    private val saver = with(application as GolfPoseApplication) { SwingSaver(history, photos, images) }
    private val camera = PoseCamera(
        context = application,
        images = images,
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
        sounds.settings = saved
        images.isOn = saved.swingPhotos
        if (saved.leftHanded != leftHanded) {
            leftHanded = saved.leftHanded
            startAgain()
        }
        showClub(saved.club)
    }

    fun changeClub(club: Club) {
        settings.save(settings.read().copy(club = club))
        showClub(club)
    }

    /** Each club has its own stance, so a setup saved with another one no longer fits. */
    private fun showClub(club: Club) {
        if (club == state.club) return
        if (state.usesSavedSetup) clearSetup()
        state = state.copy(club = club)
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
        startAgain()
        useFrontCamera = !useFrontCamera
    }

    private fun startAgain() {
        practice = LivePractice(leftHanded)
        state = PracticeState(club = state.club)
    }

    fun saveSetup() {
        practice.saveSetup(SystemClock.uptimeMillis())
        state = state.copy(usesSavedSetup = true, lastSwing = null, error = null)
    }

    fun clearSetup() {
        practice.clearSetup()
        state = state.copy(usesSavedSetup = false)
    }

    private fun onFrame(frame: PoseFrame) {
        val (sway, swing) = practice.update(frame, useFrontCamera)
        sounds.update(sway, swing)
        state = state.copy(frame = frame, sway = sway, lastSwing = swing ?: state.lastSwing)
        if (swing != null) save(swing)
    }

    private fun save(swing: SwingSummary) = viewModelScope.launch {
        try {
            saver.save(swing, System.currentTimeMillis(), state.club)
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
