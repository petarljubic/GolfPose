package com.example.golfpose.swing

import com.example.golfpose.sway.MAX_HEAD_LIFT
import com.example.golfpose.sway.MAX_HEAD_SWAY

enum class HeadFault { SWAY, LIFT }

/** The movement furthest over its limit, or null for a steady swing. */
fun HeadSummary.mainFault(): HeadFault? = when {
    !tooMuch -> null
    awayFromTarget.value / MAX_HEAD_SWAY >= rise.value / MAX_HEAD_LIFT -> HeadFault.SWAY
    else -> HeadFault.LIFT
}

fun HeadSummary.peakOf(fault: HeadFault) = when (fault) {
    HeadFault.SWAY -> awayFromTarget
    HeadFault.LIFT -> rise
}
