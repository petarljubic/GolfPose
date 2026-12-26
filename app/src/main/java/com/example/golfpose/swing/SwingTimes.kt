package com.example.golfpose.swing

data class SwingTimes(
    val addressMs: Long,
    val topMs: Long,
    val impactMs: Long,
    val tempo: Tempo? = null,
)
