package com.example.golfpose.ui.practice

import android.media.AudioManager
import android.media.ToneGenerator
import com.example.golfpose.sway.SwayState

class SoundCues : AutoCloseable {

    // Some devices fail to create a ToneGenerator. The app still works without sound.
    private val tone = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 100) }.getOrNull()
    var isOn = true
    private var previous: SwayState = SwayState.NoSetup

    fun update(state: SwayState) {
        if (state.isWarning() && !previous.isWarning()) {
            play(ToneGenerator.TONE_CDMA_ABBR_ALERT, 200)
        }
        if (state is SwayState.Tracking && previous is SwayState.HoldStill) {
            play(ToneGenerator.TONE_PROP_BEEP, 150)
        }
        previous = state
    }

    private fun play(sound: Int, durationMs: Int) {
        if (isOn) tone?.startTone(sound, durationMs)
    }

    override fun close() {
        tone?.release()
    }

    private fun SwayState.isWarning() = this is SwayState.Tracking && isWarning
}
