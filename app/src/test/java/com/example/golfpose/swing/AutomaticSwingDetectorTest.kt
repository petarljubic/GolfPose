package com.example.golfpose.swing

import com.example.golfpose.pose.BodyPoint
import com.example.golfpose.pose.PoseFrame
import com.example.golfpose.sway.SwayState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AutomaticSwingDetectorTest {

    private fun run(
        frames: List<PoseFrame>,
        leftHanded: Boolean = false,
        mirrored: Boolean = false,
        onState: (SwayState) -> Unit = {},
    ): List<SwingSummary> {
        val detector = AutomaticSwingDetector(leftHanded)
        return frames.mapNotNull { frame -> detector.update(frame, mirrored).also { onState(detector.state) } }
    }

    private fun List<PoseFrame>.moved(laterMs: Long, right: Float) = map { frame ->
        val points = frame.points?.map { BodyPoint(it.x + right, it.y, it.visibility) }
        PoseFrame(points, frame.imageWidth, frame.imageHeight, frame.timeMs + laterMs)
    }

    @Test
    fun measuresASwingWithoutASavedSetup() {
        val result = run(Simulation().film(swing(topBack = 0.15f, topRise = -0.08f))).single()
        assertTrue(result.head!!.tooMuch)
        assertEquals(0.15f, result.head.awayFromTarget.value, 0.01f)
        assertEquals(SwingPhase.TOP, result.head.awayFromTarget.phase)
        assertEquals(-0.08f, result.head.rise.value, 0.01f)
    }

    @Test
    fun worksForBothHandsAndCameras() {
        for (left in listOf(false, true)) {
            for (mirrored in listOf(false, true)) {
                val frames = Simulation(targetIsLeft = left != mirrored).film(swing(topBack = 0.08f))
                val result = run(frames, left, mirrored).single()
                assertEquals(0.08f, result.head!!.awayFromTarget.value, 0.01f)
            }
        }
    }

    @Test
    fun worksOnSlowPhones() {
        for (frameMs in listOf(16L, 33L, 66L, 100L)) {
            val result = run(Simulation(frameMs).film(swing(topBack = 0.15f))).single()
            assertTrue("$frameMs ms per frame", result.head!!.tooMuch)
        }
    }

    @Test
    fun eachSwingStartsFromItsOwnFeetAndHeadPosition() {
        val first = Simulation().film(swing())
        val second = Simulation().film(swing(topBack = 0.12f)).moved(first.last().timeMs + 33, right = 150f)
        val result = run(first + second)
        assertEquals(listOf(false, true), result.map { it.head!!.tooMuch })
        assertEquals(0.12f, result[1].head!!.awayFromTarget.value, 0.01f)
    }

    @Test
    fun marksTheHeadAtAddressFurthestMovementAndImpact() {
        val (address, furthest, impact) = run(Simulation().film(swing(topBack = 0.15f))).single().moments
        assertEquals(
            listOf(SwingMoment.ADDRESS, SwingMoment.FURTHEST, SwingMoment.IMPACT),
            listOf(address, furthest, impact).map { it.moment },
        )
        assertTrue(address.timeMs < furthest.timeMs && furthest.timeMs < impact.timeMs)
        assertEquals(500f, address.head!!.headX, 1f)
        assertEquals(500f - 0.15f * 400, furthest.head!!.headX, 4f)
        assertEquals(500f, furthest.head.setupX, 1f)
        assertTrue(furthest.head.tooMuch)
    }

    @Test
    fun aSteadySwingIsMarkedAtTheTop() {
        val moments = run(Simulation().film(swing())).single().moments
        assertEquals(listOf(SwingMoment.ADDRESS, SwingMoment.TOP, SwingMoment.IMPACT), moments.map { it.moment })
        assertFalse(moments.any { it.head!!.tooMuch })
    }

    @Test
    fun keepsTheMomentsOfASwingWithoutAMeasuredHead() {
        val moments = run(Simulation(headVisible = { it < 1_100 }).film(swing())).single().moments
        assertEquals(3, moments.size)
    }

    @Test
    fun ignoresHeadMovementAfterImpact() {
        val result = run(Simulation().film(swing(finishRise = 0.2f))).single()
        assertFalse(result.head!!.tooMuch)
    }

    @Test
    fun saysWhenTheHeadWasNotMeasured() {
        val frames = Simulation(headVisible = { it < 1_100 }).film(swing())
        assertNull(run(frames).single().head)
    }

    @Test
    fun walkingAwayIsNotASwing() {
        val standing = Simulation().film(listOf(address, PoseInBodyHeights(1_000, 0f, 0.5f)))
        val end = standing.last()
        val walking = (1..90).flatMap { listOf(end).moved(it * 33L, right = -it * 12f) }
        val states = mutableListOf<SwayState>()
        assertEquals(emptyList<SwingSummary>(), run(standing + walking) { states += it })
        assertFalse(states.any { it is SwayState.Tracking && it.feetMoved })
    }

    @Test
    fun isReadyAtTheBallAndMeasuresDuringTheSwing() {
        val states = mutableListOf<SwayState>()
        run(Simulation().film(swing(topBack = 0.15f))) { states += it }
        val order = states.map { it::class }.fold(emptyList<Any>()) { seen, now ->
            if (seen.lastOrNull() == now) seen else seen + now
        }
        assertEquals(
            listOf(
                SwayState.NoSetup::class,
                SwayState.Ready::class,
                SwayState.Tracking::class,
                SwayState.NoSetup::class,
            ),
            order.take(4),
        )
        assertTrue(states.any { it is SwayState.Tracking && it.warnSway })
    }
}
