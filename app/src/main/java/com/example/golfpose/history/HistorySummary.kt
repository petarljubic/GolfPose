package com.example.golfpose.history

import com.example.golfpose.swing.Club
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class SwingDay(val date: LocalDate, val swings: List<SwingRecord>)

fun List<SwingRecord>.byDay(zone: ZoneId): List<SwingDay> = sortedByDescending { it.timeMs }
    .groupBy { Instant.ofEpochMilli(it.timeMs).atZone(zone).toLocalDate() }
    .map { (date, swings) -> SwingDay(date, swings) }

data class ClubSwings(val club: Club?, val swings: List<SwingRecord>)

/** Clubs have their own usual numbers, so they are not mixed. Swings without a known club come last. */
fun List<SwingRecord>.byClub(): List<ClubSwings> = (Club.entries + null)
    .map { club -> ClubSwings(club, filter { it.club == club }) }
    .filter { it.swings.isNotEmpty() }

data class SteadyRate(val steady: Int, val measured: Int) {
    val percent get() = steady * 100 / measured
}

fun List<SwingRecord>.recentSteadyRate(limit: Int = 20): SteadyRate? {
    val recent = sortedByDescending { it.timeMs }.mapNotNull { it.head }.take(limit)
    if (recent.isEmpty()) return null
    return SteadyRate(steady = recent.count { !it.tooMuch }, measured = recent.size)
}

data class UsualTempo(val ratio: Float, val measured: Int)

/** The middle value, so one badly timed swing doesn't change it. */
fun List<SwingRecord>.recentTempo(limit: Int = 20): UsualTempo? {
    val recent = sortedByDescending { it.timeMs }.mapNotNull { it.tempo?.ratio }.take(limit).sorted()
    if (recent.isEmpty()) return null
    val middle = recent.size / 2
    val ratio = if (recent.size % 2 == 0) (recent[middle - 1] + recent[middle]) / 2 else recent[middle]
    return UsualTempo(ratio, recent.size)
}
