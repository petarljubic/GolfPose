package com.example.golfpose.ui.practice

import android.media.AudioManager
import android.media.ToneGenerator
import com.example.golfpose.settings.PracticeSettings
import com.example.golfpose.sway.SwayState
import com.example.golfpose.swing.HeadSummary
import com.example.golfpose.swing.SwingSummary

class SoundCues : AutoCloseable {

    var settings = PracticeSettings()

    // Some devices fail to create a ToneGenerator. The app still works without sound.
    private val tone = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 100) }.getOrNull()
    private var previous: SwayState = SwayState.NoSetup

    fun update(state: SwayState, swing: SwingSummary?) {
        if (settings.beepDuringSwing && state.isWarning() && !previous.isWarning()) {
            play(ToneGenerator.TONE_CDMA_ABBR_ALERT, 200)
        }
        if (state is SwayState.Tracking && previous is SwayState.HoldStill) {
            play(ToneGenerator.TONE_PROP_BEEP, 150)
        }
        swing?.head?.let(::playResult)
        previous = state
    }

    private fun playResult(head: HeadSummary) =
        if (head.tooMuch) play(ToneGenerator.TONE_PROP_NACK, 400) else play(ToneGenerator.TONE_PROP_ACK, 400)

    private fun play(sound: Int, durationMs: Int) {
        if (settings.soundOn) tone?.startTone(sound, durationMs)
    }

    override fun close() {
        tone?.release()
    }

    private fun SwayState.isWarning() = this is SwayState.Tracking && isWarning
}
