package com.example.golfpose.swing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HeadFaultTest {

    private fun head(away: Float, rise: Float, tooMuch: Boolean = true) =
        HeadSummary(HeadPeak(away, SwingPhase.TOP), HeadPeak(rise, SwingPhase.DOWNSWING), tooMuch)

    @Test
    fun steadySwingHasNoFault() = assertNull(head(0.08f, 0.04f, tooMuch = false).mainFault())

    @Test
    fun namesTheOnlyMovementOverItsLimit() {
        assertEquals(HeadFault.SWAY, head(0.12f, 0.04f).mainFault())
        assertEquals(HeadFault.LIFT, head(0.09f, 0.06f).mainFault())
    }

    @Test
    fun namesTheMovementFurthestOverItsLimit() {
        assertEquals(HeadFault.LIFT, head(0.12f, 0.09f).mainFault())
        assertEquals(HeadFault.SWAY, head(0.20f, 0.06f).mainFault())
    }

    @Test
    fun largeMovementInADirectionWithoutLimitIsNotTheFault() {
        assertEquals(HeadFault.LIFT, head(-0.30f, 0.06f).mainFault())
        assertEquals(HeadFault.SWAY, head(0.11f, -0.20f).mainFault())
    }
}
