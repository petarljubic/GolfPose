package com.example.golfpose.swing

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The app can't see the club, so the golfer chooses it. */
@Serializable
enum class Club {
    @SerialName("DRIVER") DRIVER,
    @SerialName("OTHER") OTHER,
}
