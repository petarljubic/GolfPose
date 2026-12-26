package com.example.golfpose.swing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TempoTest {

    private fun tempoOf(
        path: List<PoseInBodyHeights>,
        frameMs: Long = 16,
        handsVisible: (Long) -> Boolean = { true },
        fromMs: Long = 0,
    ): Tempo? {
        val frames = Simulation(frameMs, handsVisible = handsVisible).film(path).filter { it.timeMs >= fromMs }
        return analyzeRecording(frames).swings.single().times.tempo
    }

    /** The hands leave the ball at 1 s, pause from 1.8 to 1.9 s, and are back at 2.14 s. */
    @Test
    fun comparesBackswingWithDownswing() {
        val tempo = tempoOf(swing())!!
        assertEquals(800f, tempo.backswingMs.toFloat(), 60f)
        assertEquals(291f, tempo.downswingMs.toFloat(), 30f)
        assertEquals(2.75f, tempo.ratio, 0.4f)
    }

    @Test
    fun aSlowerBackswingGivesAHigherRatio() {
        val slower = swing().map { if (it.ms > 1_000) PoseInBodyHeights(it.ms + 400, it.toward, it.up) else it }
        assertEquals(tempoOf(swing())!!.ratio + 1.2f, tempoOf(slower)!!.ratio, 0.4f)
    }

    @Test
    fun aWaggleIsNotPartOfTheBackswing() {
        val waggle = listOf(
            address,
            PoseInBodyHeights(1_000, 0f, 0.5f),
            PoseInBodyHeights(1_300, -0.15f, 0.55f),
            PoseInBodyHeights(1_600, -0.01f, 0.5f),
        )
        val next = swing().drop(1).map { PoseInBodyHeights(it.ms + 700, it.toward, it.up) }
        assertEquals(tempoOf(swing())!!.ratio, tempoOf(waggle + next)!!.ratio, 0.3f)
    }

    @Test
    fun liveAndRecordedSwingsHaveTheSameTempo() {
        val frames = Simulation().film(swing())
        val detector = AutomaticSwingDetector(leftHanded = false)
        val live = frames.mapNotNull { detector.update(it, mirrored = false) }.single().tempo
        assertNotNull(live)
        assertEquals(analyzeRecording(frames).swings.single().times.tempo, live)
    }

    @Test
    fun doesNotGuessWhenTheHandsWereHidden() {
        assertNull(tempoOf(swing(), handsVisible = { it !in 1_950L..2_080L }))
    }

    @Test
    fun doesNotGuessWhenThePhoneIsTooSlow() {
        assertNotNull(tempoOf(swing(), frameMs = 66))
        assertNull(tempoOf(swing(), frameMs = 100))
    }

    @Test
    fun doesNotGuessWhenTheVideoStartsDuringTheBackswing() {
        assertNull(tempoOf(swing(), fromMs = 3_150))
    }
}
