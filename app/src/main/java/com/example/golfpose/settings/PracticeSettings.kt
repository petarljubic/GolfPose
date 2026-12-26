package com.example.golfpose.settings

import android.content.SharedPreferences
import androidx.core.content.edit

data class PracticeSettings(val leftHanded: Boolean = false, val soundOn: Boolean = true)

class SettingsStore(private val preferences: SharedPreferences) {

    fun read(): PracticeSettings {
        val default = PracticeSettings()
        return PracticeSettings(
            leftHanded = preferences.getBoolean(LEFT_HANDED, default.leftHanded),
            soundOn = preferences.getBoolean(SOUND_ON, default.soundOn),
        )
    }

    fun save(settings: PracticeSettings) = preferences.edit {
        putBoolean(LEFT_HANDED, settings.leftHanded)
        putBoolean(SOUND_ON, settings.soundOn)
    }

    private companion object {
        const val LEFT_HANDED = "leftHanded"
        const val SOUND_ON = "soundOn"
    }
}
