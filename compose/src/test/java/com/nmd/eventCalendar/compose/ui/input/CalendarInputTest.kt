package com.nmd.eventCalendar.compose.ui.input

import androidx.compose.ui.input.key.Key
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalendarInputTest {

    @Test
    fun pageKeysChangeTheMonthAndHomeGoesBackToToday() {
        assertEquals(CalendarKey.PREVIOUS_MONTH, calendarKeyOf(Key.PageUp, withModifier = false))
        assertEquals(CalendarKey.NEXT_MONTH, calendarKeyOf(Key.PageDown, withModifier = false))
        assertEquals(CalendarKey.TODAY, calendarKeyOf(Key.MoveHome, withModifier = false))
    }

    @Test
    fun otherKeysAndShortcutsAreLeftToTheFocusSystemAndTheApp() {
        // Arrow keys move the focus between the days (Compose's own focus search).
        assertNull(calendarKeyOf(Key.DirectionRight, withModifier = false))
        assertNull(calendarKeyOf(Key.Tab, withModifier = false))
        // Ctrl/Alt/Meta + Page Up is the app's or the system's (e.g. switching tabs).
        assertNull(calendarKeyOf(Key.PageUp, withModifier = true))
    }

    @Test
    fun aVerticalWheelTurnPagesOneMonthAHorizontalOneIsLeftToThePager() {
        assertEquals(1, monthStepForWheel(dx = 0f, dy = 1f, scrollsVertically = false))
        assertEquals(-1, monthStepForWheel(dx = 0f, dy = -1f, scrollsVertically = false))
        assertEquals(1, monthStepForWheel(dx = 0.2f, dy = 3f, scrollsVertically = false))
        assertEquals(0, monthStepForWheel(dx = 1f, dy = 0.5f, scrollsVertically = false))
        assertEquals(0, monthStepForWheel(dx = 0f, dy = 0f, scrollsVertically = false))
    }

    @Test
    fun theWheelScrollsTheWeeksWhenTheGridScrollsVertically() {
        assertEquals(0, monthStepForWheel(dx = 0f, dy = 1f, scrollsVertically = true))
    }
}
