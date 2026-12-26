package com.example.golfpose.swing

import com.example.golfpose.pose.PoseFrame
import com.example.golfpose.sway.SwayState
import com.example.golfpose.sway.SwayTracker

data class LiveUpdate(val sway: SwayState, val swing: SwingSummary?)

/** Uses the saved setup if there is one. Otherwise each swing gets its own. */
class LivePractice(private val leftHanded: Boolean) {

    private val tracker = SwayTracker(leftHanded)
    private val withSavedSetup = SwingDetector()
    private var automatic = AutomaticSwingDetector(leftHanded)

    var usesSavedSetup = false
        private set

    fun saveSetup(nowMs: Long) {
        usesSavedSetup = true
        withSavedSetup.reset()
        tracker.startSetup(nowMs)
    }

    fun clearSetup() {
        usesSavedSetup = false
        automatic = AutomaticSwingDetector(leftHanded)
    }

    fun update(frame: PoseFrame, mirrored: Boolean): LiveUpdate {
        if (!usesSavedSetup) {
            val swing = automatic.update(frame, mirrored)
            return LiveUpdate(automatic.state, swing)
        }
        val sway = tracker.update(frame.points, frame.timeMs, mirrored)
        return LiveUpdate(sway, withSavedSetup.update(frame, tracker.targetSign(mirrored), sway))
    }
}
