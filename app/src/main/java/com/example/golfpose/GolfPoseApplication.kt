package com.example.golfpose

import android.app.Application
import com.example.golfpose.history.SwingHistory

class GolfPoseApplication : Application() {
    val history by lazy { SwingHistory(filesDir.resolve("swings.jsonl")) }
}
