package com.example.golfpose.swing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TowardTargetTest {

    /** The head is away from the target at the top. It holds its impact position from just before impact. */
    private fun swingWithHead(atTop: Float, atImpact: Float) = swing(topBack = atTop).flatMap {
        when (it.ms) {
            2_050L -> listOf(it.withHead(atImpact))
            2_150L -> listOf(it.withHead(atImpact), PoseInBodyHeights(2_160, 0.07f, 0.5f, atImpact))
            else -> listOf(it)
        }
    }

    private fun PoseInBodyHeights.withHead(back: Float) = PoseInBodyHeights(ms, toward, up, back)

    private fun live(simulation: Simulation, path: List<PoseInBodyHeights>, left: Boolean, mirrored: Boolean) =
        AutomaticSwingDetector(left).let { detector ->
            simulation.film(path).firstNotNullOf { detector.update(it, mirrored) }.head!!
        }

    @Test
    fun aLargerMoveAwayDoesNotHideTheMoveToward() {
        for (left in listOf(false, true)) {
            for (mirrored in listOf(false, true)) {
                val simulation = Simulation(frameMs = 16, targetIsLeft = left != mirrored)
                val head = live(simulation, swingWithHead(0.08f, -0.06f), left, mirrored)
                assertEquals(0.08f, head.awayFromTarget.value, 0.01f)
                assertEquals(-0.06f, head.towardTarget!!.furthest, 0.01f)
                assertEquals(-0.06f, head.towardTarget.atImpact, 0.01f)
            }
        }
    }

    @Test
    fun headStayingBehindTheBallNeverMovedToward() {
        val head = live(Simulation(frameMs = 16), swingWithHead(0.08f, 0.04f), left = false, mirrored = false)
        assertEquals(0f, head.towardTarget!!.furthest, 0.005f)
        assertEquals(0.04f, head.towardTarget.atImpact, 0.01f)
    }

    @Test
    fun movingTowardTheTargetIsNoWarningYet() {
        val head = live(Simulation(), swingWithHead(0f, -0.2f), left = false, mirrored = false)
        assertFalse(head.tooMuch)
    }

    @Test
    fun recordingsAreMeasuredLikeLiveSwings() {
        val path = swingWithHead(0.08f, -0.06f)
        val recorded = analyzeRecording(Simulation().film(path)).swings.single().head
        assertEquals(live(Simulation(), path, left = false, mirrored = false), recorded)
    }

    @Test
    fun leftOutWhenTheHeadWasHiddenNearImpact() {
        val frames = Simulation(headVisible = { it < 1_950 }).film(swing())
        val head = analyzeRecording(frames).swings.single().head
        assertNotNull(head)
        assertNull(head!!.towardTarget)
    }
}
