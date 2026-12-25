package com.example.golfpose

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Feeds simulated swings through the real [SwayTracker] and [SwingDetector]. */
class SwingDetectorTest {

    /** Hands and head at one moment, in body heights. Values between moments are interpolated. */
    private class Pose(
        val ms: Long,
        val toward: Float,
        val up: Float,
        val back: Float = 0f,
        val rise: Float = 0f,
    )

    private val address = Pose(0, 0f, 0.5f)

    private fun swing(topBack: Float = 0f, topRise: Float = 0f, finishRise: Float = 0f) = listOf(
        address,
        Pose(1_000, 0f, 0.5f),
        Pose(1_400, -0.35f, 0.65f, topBack / 2, topRise / 2),
        Pose(1_800, -0.2f, 0.95f, topBack, topRise),
        Pose(1_900, -0.2f, 0.95f, topBack, topRise),
        Pose(2_050, -0.3f, 0.7f),
        Pose(2_150, 0.03f, 0.5f),
        Pose(2_250, 0.35f, 0.7f, 0f, finishRise),
        Pose(2_500, 0.2f, 0.95f, 0f, finishRise),
        Pose(4_000, 0.2f, 0.95f, 0f, finishRise),
    )

    private fun run(
        path: List<Pose>,
        frameMs: Long = 33,
        leftHanded: Boolean = false,
        mirrored: Boolean = false,
        handsVisible: (Long) -> Boolean = { true },
        headVisible: (Long) -> Boolean = { true },
    ): List<SwingSummary> {
        val tracker = SwayTracker(leftHanded, countdownMs = 0, captureMs = 500)
        val detector = SwingDetector()
        val sign = if (leftHanded != mirrored) -1f else 1f
        tracker.startSetup(0)
        val found = mutableListOf<SwingSummary>()
        // Two extra seconds at the start to save the setup.
        for (now in 0L..path.last().ms + 2_000 step frameMs) {
            val t = maxOf(0L, now - 2_000)
            val next = path.firstOrNull { it.ms > t } ?: path.last()
            val prev = path.last { it.ms <= t }
            val part = if (next.ms > prev.ms) (t - prev.ms).toFloat() / (next.ms - prev.ms) else 0f
            fun mix(value: (Pose) -> Float) = value(prev) + part * (value(next) - value(prev))

            val points = MutableList(33) { BodyPoint(0f, 0f, 0f) }
            fun put(index: Int, toward: Float, up: Float, visible: Boolean = true) {
                points[index] =
                    BodyPoint(500 + sign * toward * 400, 900 - up * 400, if (visible) 1f else 0f)
            }
            for (i in 7..8) put(i, -mix { it.back }, 1 + mix { it.rise }, headVisible(t))
            for (i in 15..16) put(i, mix { it.toward }, mix { it.up }, handsVisible(t))
            for (i in 27..28) put(i, 0f, 0f)

            val state = tracker.update(points, now, mirrored)
            detector.update(points, now, tracker.targetSign(mirrored), state)?.let { found += it }
        }
        return found
    }

    @Test
    fun steadySwingIsFoundOnce() {
        val result = run(swing()).single()
        assertFalse(result.tooMuch)
        assertEquals(0f, result.back!!.value, 0.01f)
    }

    @Test
    fun reportsHeadMovementAtTheTop() {
        val result = run(swing(topBack = 0.15f, topRise = -0.08f)).single()
        assertTrue(result.tooMuch)
        assertEquals(0.15f, result.back!!.value, 0.01f)
        assertEquals(SwingPhase.TOP, result.back.phase)
        assertEquals(-0.08f, result.rise!!.value, 0.01f)
    }

    @Test
    fun ignoresHeadMovementAfterImpact() {
        val result = run(swing(finishRise = 0.2f)).single()
        assertFalse(result.tooMuch)
        assertEquals(0f, result.rise!!.value, 0.03f)
    }

    @Test
    fun worksForBothHandsAndCameras() {
        for (left in listOf(false, true)) for (mirrored in listOf(false, true)) {
            val result = run(swing(topBack = 0.08f), leftHanded = left, mirrored = mirrored).single()
            assertEquals(0.08f, result.back!!.value, 0.01f)
        }
    }

    @Test
    fun worksAtLowFrameRates() {
        for (frameMs in listOf(16L, 50L, 66L, 80L, 100L)) {
            assertEquals("$frameMs ms per frame", 1, run(swing(), frameMs).size)
        }
    }

    @Test
    fun findsTwoSwingsInARow() {
        val second = swing().map { Pose(it.ms + 5_000, it.toward, it.up) }
        assertEquals(2, run(swing() + second).size)
    }

    @Test
    fun findsSwingWhenHandsAreHiddenAfterImpact() {
        assertEquals(1, run(swing(), handsVisible = { it !in 2_180L..4_000L }).size)
    }

    @Test
    fun reportsWhenHeadWasHidden() {
        val result = run(swing(), headVisible = { it < 1_000 }).single()
        assertNull(result.back)
        assertNull(result.rise)
    }

    @Test
    fun waggleIsNotASwingAndDoesNotBlockTheNextOne() {
        val waggle = listOf(
            address,
            Pose(1_000, 0f, 0.5f),
            Pose(1_300, -0.15f, 0.55f),
            Pose(1_600, -0.01f, 0.5f),
        )
        assertTrue(run(waggle + Pose(4_000, 0f, 0.5f)).isEmpty())
        val next = swing().drop(1).map { Pose(it.ms + 700, it.toward, it.up) }
        assertNotNull(run(waggle + next).singleOrNull())
    }

    @Test
    fun chipIsNotASwing() {
        val chip = listOf(
            address,
            Pose(1_000, 0f, 0.5f),
            Pose(1_400, -0.25f, 0.6f),
            Pose(1_700, 0.25f, 0.6f),
            Pose(3_500, 0.25f, 0.6f),
        )
        assertTrue(run(chip).isEmpty())
    }

    @Test
    fun slowRehearsalIsNotASwing() {
        val slow = swing().map { Pose(it.ms * 3, it.toward, it.up) }
        assertTrue(run(slow).isEmpty())
    }

    @Test
    fun stoppingAtTheBallIsNotASwing() {
        val stop = swing().takeWhile { it.ms <= 2_150 } + Pose(5_000, 0.03f, 0.5f)
        assertTrue(run(stop).isEmpty())
    }
}
