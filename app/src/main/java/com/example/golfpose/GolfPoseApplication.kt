package com.example.golfpose

import android.app.Application
import com.example.golfpose.history.SwingHistory
import com.example.golfpose.history.SwingPhotos
import com.example.golfpose.settings.SettingsStore

class GolfPoseApplication : Application() {
    val history by lazy { SwingHistory(filesDir.resolve("swings.jsonl")) }

    /** Android leaves this folder out of backups. */
    val photos by lazy { SwingPhotos(noBackupFilesDir.resolve("swing-photos")) }
    val settings by lazy { SettingsStore(getSharedPreferences("settings", MODE_PRIVATE)) }
}
