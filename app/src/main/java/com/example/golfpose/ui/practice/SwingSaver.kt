package com.example.golfpose.ui.practice

import com.example.golfpose.history.SwingHistory
import com.example.golfpose.history.SwingPhoto
import com.example.golfpose.history.SwingPhotos
import com.example.golfpose.history.SwingRecord
import com.example.golfpose.pose.RecentImages
import com.example.golfpose.swing.Club
import com.example.golfpose.swing.SwingSummary

/** Saves a swing, with photos if [images] has them. */
class SwingSaver(
    private val history: SwingHistory,
    private val photos: SwingPhotos,
    private val images: RecentImages,
) {
    suspend fun save(swing: SwingSummary, nowMs: Long, club: Club) {
        val taken = swing.moments.mapNotNull { moment ->
            images.at(moment.timeMs)?.let { SwingPhoto(moment.moment, moment.head, it.jpeg, it.body) }
        }
        history.add(SwingRecord(nowMs, swing.head, swing.tempo, swing.hips, club))
        if (taken.isNotEmpty()) photos.save(nowMs, taken)
    }
}
