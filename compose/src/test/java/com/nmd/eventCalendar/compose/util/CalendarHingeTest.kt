package com.nmd.eventCalendar.compose.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarHingeTest {

    @Test
    fun theRowsAreSharedInProportionToTheRoomAboveAndBelowTheFold() {
        // Grid from y=200 to y=1400, fold at 800..820: 600 px above, 580 below -> 3 + 3 rows.
        assertEquals(3, rowsAboveHinge(CalendarHinge(false, 800f, 820f), 200f, 1200f, rows = 6, minRowPx = 100f))
        // Fold lower down: more rows above.
        assertEquals(4, rowsAboveHinge(CalendarHinge(false, 1000f, 1000f), 200f, 1200f, rows = 6, minRowPx = 100f))
    }

    @Test
    fun eachSideKeepsAtLeastOneRow() {
        assertEquals(1, rowsAboveHinge(CalendarHinge(false, 260f, 260f), 200f, 1200f, rows = 6, minRowPx = 50f))
        assertEquals(5, rowsAboveHinge(CalendarHinge(false, 1340f, 1340f), 200f, 1200f, rows = 6, minRowPx = 50f))
    }

    @Test
    fun noBreakWithoutAFoldThroughTheGridOrWhenARowWouldBeTooLow() {
        assertNull(rowsAboveHinge(null, 200f, 1200f, rows = 6, minRowPx = 100f))
        assertNull(rowsAboveHinge(CalendarHinge(false, 100f, 120f), 200f, 1200f, rows = 6, minRowPx = 100f))
        assertNull(rowsAboveHinge(CalendarHinge(false, 1500f, 1500f), 200f, 1200f, rows = 6, minRowPx = 100f))
        assertNull(rowsAboveHinge(CalendarHinge(false, 800f, 820f), 200f, 1200f, rows = 1, minRowPx = 100f))
        // 60 px above the fold cannot hold a row of 100 px.
        assertNull(rowsAboveHinge(CalendarHinge(false, 260f, 260f), 200f, 1200f, rows = 6, minRowPx = 100f))
    }

    @Test
    fun heldLikeABookTheColumnBoundaryNearestTheFoldMovesOntoIt() {
        // Row 700 px wide from x=100, fold at x=450 (350 px into the row): 4 columns left, 3 right.
        val bounds = dayColumnBounds(700f, CalendarHinge(true, 450f, 450f), 100f, minColumnPx = 40f)
        assertEquals(0, bounds.first())
        assertEquals(700, bounds.last())
        assertTrue(350 in bounds.toList())
        // Each side shares its room evenly.
        val widths = (0 until 7).map { bounds[it + 1] - bounds[it] }
        assertTrue(widths.all { it > 0 })
        listOf(widths.take(4), widths.drop(4)).forEach { side -> assertTrue("$side", side.max() - side.min() <= 1) }
    }

    @Test
    fun withoutABookFoldTheColumnsAreEven() {
        val even = dayColumnBounds(700f, null, 0f, 40f).toList()
        assertEquals(listOf(0, 100, 200, 300, 400, 500, 600, 700), even)
        assertEquals(even, dayColumnBounds(700f, CalendarHinge(false, 300f, 300f), 0f, 40f).toList())
        // Fold outside the row.
        assertEquals(even, dayColumnBounds(700f, CalendarHinge(true, 900f, 900f), 0f, 40f).toList())
        // A column would get narrower than the minimum: no move.
        assertEquals(even, dayColumnBounds(700f, CalendarHinge(true, 30f, 30f), 0f, 40f).toList())
    }
}
