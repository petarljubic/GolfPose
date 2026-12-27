package com.example.golfpose.settings

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import com.example.golfpose.swing.Club
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class SettingsStoreTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val preferences = context.getSharedPreferences("settings-test", Context.MODE_PRIVATE)

    @Before
    fun clear() {
        preferences.edit().clear().commit()
    }

    @Test
    fun startsRightHandedWithSoundAfterTheSwing() {
        assertEquals(
            PracticeSettings(
                leftHanded = false,
                soundOn = true,
                beepDuringSwing = false,
                swingPhotos = false,
                club = Club.OTHER,
            ),
            SettingsStore(preferences).read(),
        )
    }

    @Test
    fun remembersAllChoices() {
        val changed = PracticeSettings(
            leftHanded = true,
            soundOn = false,
            beepDuringSwing = true,
            swingPhotos = true,
            club = Club.DRIVER,
        )
        SettingsStore(preferences).save(changed)
        assertEquals(changed, SettingsStore(preferences).read())
    }
}
