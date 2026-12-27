package com.example.golfpose.history

import com.example.golfpose.swing.Club
import com.example.golfpose.swing.HeadSummary
import com.example.golfpose.swing.HipSlide
import com.example.golfpose.swing.Tempo
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** New fields need a default value, so older swings can still be read. */
@Serializable
data class SwingRecord(
    @SerialName("timeMs") val timeMs: Long,
    @SerialName("head") val head: HeadSummary? = null,
    @SerialName("tempo") val tempo: Tempo? = null,
    @SerialName("hips") val hips: HipSlide? = null,
    /** Null for swings saved before the club could be chosen. */
    @SerialName("club") val club: Club? = null,
)
