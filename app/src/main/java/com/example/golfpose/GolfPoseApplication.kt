package com.example.golfpose

import android.app.Application
import com.example.golfpose.history.SwingHistory
import com.example.golfpose.settings.SettingsStore

class GolfPoseApplication : Application() {
    val history by lazy { SwingHistory(filesDir.resolve("swings.jsonl")) }
    val settings by lazy { SettingsStore(getSharedPreferences("settings", MODE_PRIVATE)) }
}
