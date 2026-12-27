package com.example.golfpose.settings

import android.content.SharedPreferences
import androidx.core.content.edit
import com.example.golfpose.swing.Club

data class PracticeSettings(
    val leftHanded: Boolean = false,
    val soundOn: Boolean = true,
    val beepDuringSwing: Boolean = false,
    val swingPhotos: Boolean = false,
    val club: Club = Club.OTHER,
)

class SettingsStore(private val preferences: SharedPreferences) {

    fun read(): PracticeSettings {
        val default = PracticeSettings()
        return PracticeSettings(
            leftHanded = preferences.getBoolean(LEFT_HANDED, default.leftHanded),
            soundOn = preferences.getBoolean(SOUND_ON, default.soundOn),
            beepDuringSwing = preferences.getBoolean(BEEP_DURING_SWING, default.beepDuringSwing),
            swingPhotos = preferences.getBoolean(SWING_PHOTOS, default.swingPhotos),
            club = preferences.getString(CLUB, null).let { saved -> Club.entries.find { it.name == saved } }
                ?: default.club,
        )
    }

    fun save(settings: PracticeSettings) = preferences.edit {
        putBoolean(LEFT_HANDED, settings.leftHanded)
        putBoolean(SOUND_ON, settings.soundOn)
        putBoolean(BEEP_DURING_SWING, settings.beepDuringSwing)
        putBoolean(SWING_PHOTOS, settings.swingPhotos)
        putString(CLUB, settings.club.name)
    }

    private companion object {
        const val LEFT_HANDED = "leftHanded"
        const val SOUND_ON = "soundOn"
        const val BEEP_DURING_SWING = "beepDuringSwing"
        const val SWING_PHOTOS = "swingPhotos"
        const val CLUB = "club"
    }
}
