package com.example.golfpose.ui.video

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.golfpose.pose.PoseFrame
import com.example.golfpose.swing.RecordingAnalysis
import com.example.golfpose.swing.analyzeRecording
import com.example.golfpose.video.VideoPoseReader
import com.example.golfpose.video.VideoStills
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class VideoViewModel(application: Application) : AndroidViewModel(application) {

    private val reader = VideoPoseReader(application)
    private var work: Job? = null
    private var stillLoading: Job? = null
    private var stills: VideoStills? = null
    private var frames = emptyList<PoseFrame>()

    var state by mutableStateOf<VideoState>(VideoState.Empty)
        private set

    fun analyze(video: Uri) {
        clear()
        state = VideoState.Analyzing(0f)
        work = launchOrFail {
            val found = reader.read(video) { progress ->
                viewModelScope.launch { showProgress(progress) }
            }
            val analysis = withContext(Dispatchers.Default) { analyzeRecording(found) }
            frames = found
            stills = VideoStills(getApplication(), video)
            showResult(analysis)
        }
    }

    fun clear() {
        work?.cancel()
        stillLoading?.cancel()
        stills?.close()
        stills = null
        frames = emptyList()
        state = VideoState.Empty
    }

    fun selectSwing(index: Int) {
        val review = state as? VideoState.Review ?: return
        state = review.copy(selected = index)
        showMoment(review.swings[index].times.impactMs)
    }

    fun showMoment(timeMs: Long) {
        val review = state as? VideoState.Review ?: return
        state = review.copy(timeMs = timeMs)
        if (stillLoading?.isActive != true) stillLoading = launchOrFail { loadLatestStill() }
    }

    private fun showProgress(progress: Float) {
        if (state is VideoState.Analyzing) state = VideoState.Analyzing(progress)
    }

    private fun showResult(analysis: RecordingAnalysis) {
        if (analysis.swings.isEmpty()) {
            state = VideoState.NoSwings(analysis.problem)
        } else {
            state = VideoState.Review(analysis.swings, analysis.problem)
            selectSwing(0)
        }
    }

    private suspend fun loadLatestStill() {
        var loaded: Long? = null
        while (true) {
            val wanted = (state as? VideoState.Review)?.timeMs
            if (wanted == null || wanted == loaded) return
            loadStill(wanted)
            loaded = wanted
        }
    }

    private suspend fun loadStill(timeMs: Long) {
        val frame = frames.minByOrNull { abs(it.timeMs - timeMs) } ?: return
        val image = stills?.at(frame.timeMs, frame.imageWidth, frame.imageHeight) ?: return
        val review = state as? VideoState.Review ?: return
        state = review.copy(still = Still(image.asImageBitmap(), frame))
    }

    private fun launchOrFail(action: suspend () -> Unit) = viewModelScope.launch {
        try {
            action()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("GolfPose", "Video error", e)
            state = VideoState.Failed(e.message.orEmpty())
        }
    }

    override fun onCleared() = clear()
}
