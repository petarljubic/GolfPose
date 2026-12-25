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
    fun turnedShouldersAfterTheSwingAreNotASideView() {
        val frames = Simulation(shoulderWidth = { if (it > 1_400) 0.05f else 0.24f }).film(swing())
        assertNull(analyzeRecording(frames.startingAt(2_900)).problem)
        assertNull(analyzeRecording(frames.filter { it.timeMs !in 4_000L..4_300L }).problem)
    }

    @Test
    fun findsASwingThatStartsSoonAfterTheVideo() {
        for (targetIsLeft in listOf(false, true)) {
            val frames = Simulation(targetIsLeft = targetIsLeft).film(swing(topBack = 0.15f))
            val swing = analyzeRecording(frames.startingAt(2_780)).swings.single()
            assertEquals(4_141f, swing.times.impactMs.toFloat(), 10f)
            assertEquals(0.15f, swing.head!!.awayFromTarget.value, 0.01f)
        }
    }

    @Test
    fun doesNotGuessTheHeadWhenTheVideoStartsDuringTheBackswing() {
        val frames = Simulation().film(swing(topBack = 0.15f)).startingAt(3_150)
        val swing = analyzeRecording(frames).swings.single()
        assertEquals(4_141f, swing.times.impactMs.toFloat(), 70f)
        assertNull(swing.head)
    }

    @Test
    fun aSlowRehearsalAtTheStartIsNotASwing() {
        val slow = swing().map { PoseInBodyHeights(it.ms * 3, it.toward, it.up) }
        assertTrue(analyzeRecording(Simulation().film(slow).startingAt(4_900)).swings.isEmpty())
    }

    @Test
    fun aRehearsalAtTheStartDoesNotHideTheNextSwing() {
        val rehearsal = listOf(
            PoseInBodyHeights(0, -0.15f, 0.6f),
            PoseInBodyHeights(600, -0.25f, 0.8f),
            PoseInBodyHeights(1_500, 0f, 0.5f),
        )
        val next = swing().drop(1).map { PoseInBodyHeights(it.ms + 1_100, it.toward, it.up) }
        val swing = analyzeRecording(Simulation().film(rehearsal + next).startingAt(2_000)).swings.single()
        assertEquals(5_241f, swing.times.impactMs.toFloat(), 10f)
        assertFalse(swing.head!!.tooMuch)
    }

    private fun List<PoseFrame>.startingAt(ms: Long) = filter { it.timeMs >= ms }

    @Test
    fun saysWhenFilmedFromTheSide() {
        val frames = Simulation(shoulderWidth = { 0.05f }).film(swing())
        assertEquals(RecordingProblem.FILMED_FROM_THE_SIDE, analyzeRecording(frames).problem)
    }
}
