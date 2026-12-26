package com.example.golfpose.settings

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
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
    fun startsRightHandedWithSound() {
        assertEquals(
            PracticeSettings(leftHanded = false, soundOn = true),
            SettingsStore(preferences).read(),
        )
    }

    @Test
    fun remembersBothChoices() {
        val changed = PracticeSettings(leftHanded = true, soundOn = false)
        SettingsStore(preferences).save(changed)
        assertEquals(changed, SettingsStore(preferences).read())
    }
}
