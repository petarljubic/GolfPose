package com.example.golfpose.history

import com.example.golfpose.swing.Club
import com.example.golfpose.swing.HeadPeak
import com.example.golfpose.swing.HeadSummary
import com.example.golfpose.swing.HipSlide
import com.example.golfpose.swing.SwingPhase
import com.example.golfpose.swing.Tempo
import com.example.golfpose.swing.TowardTarget
import java.io.File
import java.time.ZoneOffset
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SwingHistoryTest {

    @get:Rule
    val folder = TemporaryFolder()
    private val file by lazy { File(folder.root, "swings.jsonl") }

    private fun swing(timeMs: Long, tooMuch: Boolean = false) = SwingRecord(
        timeMs,
        HeadSummary(HeadPeak(0.12f, SwingPhase.TOP), HeadPeak(-0.03f, SwingPhase.IMPACT), tooMuch),
    )

    private fun reload() = runBlocking { SwingHistory(file).apply { load() }.swings.value }

    @Test
    fun keepsSwingsAfterRestart() = runBlocking {
        val swings =
            listOf(swing(1).copy(tempo = Tempo(600, 250), hips = HipSlide(0.05f, -0.06f)), SwingRecord(2, head = null))
        val history = SwingHistory(file)
        swings.forEach { history.add(it) }
        assertEquals(swings, history.swings.value)
        assertEquals(swings, reload())
    }

    @Test
    fun addingBeforeLoadingKeepsOldSwings() = runBlocking {
        SwingHistory(file).add(swing(1))
        val history = SwingHistory(file)
        history.add(swing(2))
        assertEquals(listOf(swing(1), swing(2)), history.swings.value)
    }

    @Test
    fun readsSwingsSavedByEarlierVersions() {
        file.writeText(
            "\n{\"timeMs\":1,\"head\":{\"back\":{\"value\":0.12,\"phase\":\"TOP\"}," +
                "\"rise\":{\"value\":-0.03,\"phase\":\"IMPACT\"},\"tooMuch\":true}}" +
                "\n{\"timeMs\":2}",
        )
        assertEquals(listOf(swing(1, tooMuch = true), SwingRecord(2)), reload())
    }

    @Test
    fun removesOnlyTheChosenSwing() = runBlocking {
        val history = SwingHistory(file)
        for (time in 1L..3L) history.add(swing(time))
        history.remove(swing(2))
        assertEquals(listOf(swing(1), swing(3)), reload())
    }

    @Test
    fun halfWrittenLineLosesOnlyThatSwing() = runBlocking {
        SwingHistory(file).add(swing(1))
        file.appendText("\n{\"timeMs\":2,\"he")
        SwingHistory(file).add(swing(3))
        assertEquals(listOf(swing(1), swing(3)), reload())
    }

    @Test
    fun groupsByDayNewestFirst() {
        val day = 24 * 60 * 60 * 1000L
        val days = listOf(swing(1), swing(day), swing(day + 1)).byDay(ZoneOffset.UTC)
        assertEquals(listOf(listOf(swing(day + 1), swing(day)), listOf(swing(1))), days.map { it.swings })
    }

    @Test
    fun steadyRateUsesLatestMeasuredSwings() {
        val swings = listOf(swing(1, tooMuch = true), swing(2, tooMuch = true), swing(3), SwingRecord(4))
        assertEquals(SteadyRate(steady = 1, measured = 2), swings.recentSteadyRate(limit = 2))
        assertNull(listOf(SwingRecord(1)).recentSteadyRate())
    }

    @Test
    fun keepsTheClubAndTheMovementTowardTheTarget() = runBlocking {
        val head = swing(1).head!!.copy(towardTarget = TowardTarget(-0.06f, -0.04f))
        val driver = SwingRecord(1, head, club = Club.DRIVER)
        SwingHistory(file).add(driver)
        assertEquals(listOf(driver), reload())
    }

    @Test
    fun clubsAreNotMixed() {
        val old = swing(1)
        val driver = swing(2, tooMuch = true).copy(club = Club.DRIVER)
        val other = swing(3).copy(club = Club.OTHER)
        assertEquals(
            listOf(
                ClubSwings(Club.DRIVER, listOf(driver)),
                ClubSwings(Club.OTHER, listOf(other)),
                ClubSwings(null, listOf(old)),
            ),
            listOf(old, driver, other).byClub(),
        )
        assertEquals(listOf(ClubSwings(null, listOf(old))), listOf(old).byClub())
    }

    @Test
    fun usualTempoIsTheMiddleOfTheLatestMeasuredSwings() {
        fun timed(timeMs: Long, backswingMs: Long) = SwingRecord(timeMs, tempo = Tempo(backswingMs, 100))
        val swings = listOf(timed(1, 900), timed(2, 200), timed(3, 800), timed(4, 300), SwingRecord(5))
        assertEquals(UsualTempo(3f, measured = 3), swings.recentTempo(limit = 3))
        assertEquals(UsualTempo(2.5f, measured = 2), swings.filter { it.timeMs % 2 == 0L }.recentTempo())
        assertNull(listOf(SwingRecord(1)).recentTempo())
    }
}
