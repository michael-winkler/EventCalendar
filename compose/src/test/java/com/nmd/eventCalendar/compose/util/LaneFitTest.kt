package com.nmd.eventCalendar.compose.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LaneFitTest {

    // The large scale on a tablet: 20 dp bars, 16 dp on phones, 14 dp just holds the compact text.
    private fun fit(available: Float, needed: Int) =
        fitLanes(available, needed, spacing = 2f, preferred = 20f, compact = 16f, tight = 14f)

    @Test
    fun aTallRowKeepsTheLargeBars() {
        val fit = fit(available = 80f, needed = 2)
        assertEquals(20f, fit.laneHeight)
        assertFalse(fit.compactText)
        assertEquals(3, fit.lanes)
    }

    @Test
    fun aRowThatLosesABarWithTheLargeHeightTakesTheCompactOne() {
        // 36 dp: two large lanes need 42, two compact ones 34.
        val fit = fit(available = 36f, needed = 2)
        assertEquals(16f, fit.laneHeight)
        assertTrue(fit.compactText)
        assertEquals(2, fit.lanes)
    }

    @Test
    fun aSmallTabletInLandscapeShowsBothBarsInsteadOfOnlyPlusN() {
        // 31.5 dp (a 960 x 600 dp window): with 20 dp lanes only "+N" was left. The tight height
        // shows both lanes and grows into the room that is left.
        val fit = fit(available = 31.5f, needed = 2)
        assertEquals(2, fit.lanes)
        assertEquals(14.75f, fit.laneHeight, 0.001f)
        assertTrue(fit.compactText)
    }

    @Test
    fun whenNotEverythingFitsTheHeightWithTheMostBarsBesideThePlusNLineWins() {
        // 3 lanes in 31.5 dp: large and compact fit one line ("+N" only), tight fits two (bar + "+N").
        val fit = fit(available = 31.5f, needed = 3)
        assertEquals(14f, fit.laneHeight)
        assertEquals(2, fit.lanes)
    }

    @Test
    fun withoutAGainTheLargeHeightStays() {
        // 25 dp: every height fits one line only, so nothing is won by shrinking.
        val fit = fit(available = 25f, needed = 2)
        assertEquals(20f, fit.laneHeight)
        assertFalse(fit.compactText)
        assertEquals(0, fit(available = 10f, needed = 1).lanes)
    }

    @Test
    fun aRowTooLowForALargeLaneStillShowsThePlusNLine() {
        // 18 dp: no large lane fits, a compact one does - it carries the "+N" instead of nothing.
        val fit = fit(available = 18f, needed = 2)
        assertEquals(16f, fit.laneHeight)
        assertEquals(1, fit.lanes)
    }

    @Test
    fun onPhonesThePreferredAndCompactHeightAreTheSame() {
        val fit = fitLanes(available = 60f, needed = 2, spacing = 2f, preferred = 16f, compact = 16f, tight = 14f)
        assertEquals(16f, fit.laneHeight)
        assertFalse(fit.compactText)
    }
}
