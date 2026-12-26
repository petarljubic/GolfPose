package com.example.golfpose.swing

import com.example.golfpose.pose.PoseFrame
import com.example.golfpose.sway.SwayState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LivePracticeTest {

    @Test
    fun savedSetupReplacesTheAutomaticOneUntilCleared() {
        val practice = LivePractice(leftHanded = false)
        val frame = Simulation().film(listOf(address, PoseInBodyHeights(100, 0f, 0.5f))).first()
        assertEquals(SwayState.NoSetup, practice.update(frame, false).sway)

        practice.saveSetup(frame.timeMs)
        assertTrue(practice.usesSavedSetup)
        assertEquals(SwayState.Countdown(5), practice.update(frame, false).sway)

        practice.clearSetup()
        assertFalse(practice.usesSavedSetup)
        assertEquals(SwayState.NoSetup, practice.update(frame, false).sway)
    }

    @Test
    fun aSwingInterruptedBySavingTheSetupIsNotCountedLater() {
        val frames = Simulation(handsVisible = { it < 2_160 }).film(swing())
        val finder = LivePractice(leftHanded = false)
        val foundMs = frames.first { finder.update(it, false).swing != null }.timeMs

        val practice = LivePractice(leftHanded = false)
        frames.filter { it.timeMs < foundMs }.forEach { practice.update(it, false) }
        practice.saveSetup(foundMs)
        practice.clearSetup()
        val later = frames.last().let { PoseFrame(it.points, it.imageWidth, it.imageHeight, foundMs + 10_000) }
        assertNull(practice.update(later, false).swing)
    }

    @Test
    fun bothWaysMeasureTheSameSwingAlike() {
        val path = listOf(address, PoseInBodyHeights(8_000, 0f, 0.5f)) +
            swing(topBack = 0.12f).drop(1).map { PoseInBodyHeights(it.ms + 8_000, it.toward, it.up, it.back, it.rise) }
        val (saved, automatic) = listOf(true, false).map { save ->
            val practice = LivePractice(leftHanded = false)
            if (save) practice.saveSetup(0)
            Simulation().film(path).mapNotNull { practice.update(it, false).swing }.single().head!!
        }
        assertEquals(saved.tooMuch, automatic.tooMuch)
        assertEquals(saved.awayFromTarget.value, automatic.awayFromTarget.value, 0.01f)
    }
}
