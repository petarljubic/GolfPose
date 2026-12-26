package com.example.golfpose.swing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class HipSlideTest {

    /** The hips move away from the target until the top, then reach their impact position just before it. */
    private fun swingWithHips(away: Float, atImpact: Float) = swing().map {
        val hips = when {
            it.ms <= 1_000 -> 0f
            it.ms <= 1_900 -> away
            else -> atImpact
        }
        PoseInBodyHeights(it.ms, it.toward, it.up, it.back, it.rise, hips)
    }

    private fun live(simulation: Simulation, path: List<PoseInBodyHeights>, left: Boolean, mirrored: Boolean) =
        AutomaticSwingDetector(left).let { detector ->
            simulation.film(path).firstNotNullOf { detector.update(it, mirrored) }
        }

    @Test
    fun measuresTheBackswingAndImpactForBothHandsAndCameras() {
        for (left in listOf(false, true)) {
            for (mirrored in listOf(false, true)) {
                val simulation = Simulation(frameMs = 16, targetIsLeft = left != mirrored)
                val hips = live(simulation, swingWithHips(0.06f, -0.08f), left, mirrored).hips!!
                assertEquals(0.06f, hips.furthestInBackswing, 0.005f)
                assertEquals(-0.08f, hips.atImpact, 0.005f)
            }
        }
    }

    @Test
    fun measuresRecordingsLikeLiveSwings() {
        val path = swingWithHips(0.06f, -0.08f)
        val recorded = analyzeRecording(Simulation().film(path)).swings.single().hips
        assertNotNull(recorded)
        assertEquals(live(Simulation(), path, left = false, mirrored = false).hips, recorded)
    }

    @Test
    fun saysWhenTheHipsAreStillAwayAtImpact() {
        val hips = analyzeRecording(Simulation().film(swingWithHips(0.06f, 0.04f))).swings.single().hips!!
        assertEquals(0.04f, hips.atImpact, 0.005f)
    }

    @Test
    fun hipsOnlyMovingTowardTheTargetHaveNoBackswingSlide() {
        val hips = analyzeRecording(Simulation().film(swingWithHips(-0.05f, -0.08f))).swings.single().hips!!
        assertEquals(0f, hips.furthestInBackswing, 0.005f)
    }

    @Test
    fun aLargeSlideIsNotAHeadFault() {
        val head = analyzeRecording(Simulation().film(swingWithHips(0.2f, -0.2f))).swings.single().head!!
        assertFalse(head.tooMuch)
    }

    @Test
    fun hiddenHipsDoNotStopTheHeadMeasurement() {
        val hidden = listOf<(Long) -> Boolean>({ false }, { it > 1_000 }, { it < 1_950 })
        for (hipsVisible in hidden) {
            val frames = Simulation(hipsVisible = hipsVisible).film(swingWithHips(0.06f, -0.08f))
            val swing = analyzeRecording(frames).swings.single()
            assertNull(swing.hips)
            assertNotNull(swing.head)
        }
    }

    @Test
    fun oneBadFrameDoesNotCount() {
        val frames = Simulation().film(swing())
        val bad = frames.indexOfFirst { it.timeMs > 3_500 }
        val jumped = Simulation().film(swing().map { PoseInBodyHeights(it.ms, it.toward, it.up, hips = 0.3f) })[bad]
        val swing = analyzeRecording(frames.toMutableList().also { it[bad] = jumped }).swings.single()
        assertEquals(0f, swing.hips!!.furthestInBackswing, 0.005f)
    }
}
