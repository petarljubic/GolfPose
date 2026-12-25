package com.example.golfpose.ui.practice

import android.media.AudioManager
import android.media.ToneGenerator
import com.example.golfpose.sway.SwayState

class SoundCues : AutoCloseable {

    // Some devices fail to create a ToneGenerator. The app still works without sound.
    private val tone = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 100) }.getOrNull()
    private var previous: SwayState = SwayState.NoSetup

    fun update(state: SwayState) {
        if (state.isWarning() && !previous.isWarning()) {
            tone?.startTone(ToneGenerator.TONE_CDMA_ABBR_ALERT, 200)
        }
        if (state is SwayState.Tracking && previous is SwayState.HoldStill) {
            tone?.startTone(ToneGenerator.TONE_PROP_BEEP, 150)
        }
        previous = state
    }

    override fun close() {
        tone?.release()
    }

    private fun SwayState.isWarning() = this is SwayState.Tracking && isWarning
}
