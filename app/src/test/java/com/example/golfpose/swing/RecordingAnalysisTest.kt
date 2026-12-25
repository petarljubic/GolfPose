package com.example.golfpose.swing

import com.example.golfpose.pose.PoseFrame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordingAnalysisTest {

    @Test
    fun findsTheSwingAndItsMoments() {
        val result = analyzeRecording(Simulation().film(swing()))
        val times = result.swings.single().times
        assertNull(result.problem)
        assertEquals(3_000f, times.addressMs.toFloat(), 100f)
        assertEquals(3_900f, times.topMs.toFloat(), 50f)
        assertEquals(4_141f, times.impactMs.toFloat(), 10f)
    }

    @Test
    fun measuresHeadForBothSidesWithoutASetting() {
        for (targetIsLeft in listOf(false, true)) {
            val frames = Simulation(targetIsLeft = targetIsLeft).film(swing(topBack = 0.15f))
            val head = analyzeRecording(frames).swings.single().head!!
            assertTrue(head.tooMuch)
            assertEquals(0.15f, head.awayFromTarget.value, 0.01f)
            assertEquals(SwingPhase.TOP, head.awayFromTarget.phase)
        }
    }

    @Test
    fun worksAtVideoFrameRates() {
        for (frameMs in listOf(16L, 33L, 41L)) {
            val swings = analyzeRecording(Simulation(frameMs).film(swing())).swings
            assertFalse("$frameMs ms per frame", swings.single().head!!.tooMuch)
        }
    }

    @Test
    fun measuresEachSwingFromItsOwnAddress() {
        val stepAside = 0.3f
        val second = swing().map {
            PoseInBodyHeights(it.ms + 6_000, it.toward, it.up, it.back + stepAside, it.rise)
        }
        val swings = analyzeRecording(Simulation().film(swing() + second)).swings
        assertEquals(2, swings.size)
        assertFalse(swings.last().head!!.tooMuch)
    }

    @Test
    fun keepsTheSwingWhenTheHeadWasHidden() {
        val frames = Simulation(headVisible = { it !in 500L..2_300L }).film(swing())
        assertNull(analyzeRecording(frames).swings.single().head)
    }

    @Test
    fun saysWhenNobodyIsVisible() {
        val frames = List(30) { PoseFrame(null, 1_000, 1_000, it * 33L) }
        assertEquals(RecordingProblem.BODY_NOT_VISIBLE, analyzeRecording(frames).problem)
        assertEquals(RecordingProblem.BODY_NOT_VISIBLE, analyzeRecording(emptyList()).problem)
    }

    @Test
    fun saysWhenFilmedFromTheSide() {
        val frames = Simulation(shoulderWidth = 0.05f).film(swing())
        assertEquals(RecordingProblem.FILMED_FROM_THE_SIDE, analyzeRecording(frames).problem)
    }
}
