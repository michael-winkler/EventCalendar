package com.nmd.eventCalendar.compose.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nmd.eventCalendar.compose.EventCalendarCompose
import com.nmd.eventCalendar.compose.model.YearMonth
import com.nmd.eventCalendar.compose.ui.components.DayCellTestTag
import com.nmd.eventCalendar.compose.ui.components.HingeTopTestTag
import com.nmd.eventCalendar.compose.ui.components.MonthView
import com.nmd.eventCalendar.compose.ui.config.defaultCalendarOptions
import com.nmd.eventCalendar.compose.ui.config.defaultCalendarStyle
import com.nmd.eventCalendar.compose.ui.events.PreviewCalendarEventsStore
import com.nmd.eventCalendar.compose.util.CalendarHinge
import com.nmd.eventCalendar.compose.util.LocalCalendarHinge
import com.nmd.eventCalendar.compose.util.toStringRes
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.time.Clock

/**
 * Keyboard, mouse and large-screen behaviour of the month calendar: Page Up / Page Down / Home, the
 * arrow keys between days, the mouse wheel, the size of the touch targets and the break at a
 * foldable's hinge.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class CalendarInputUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
    private val thisMonth = YearMonth.from(today)

    private fun monthTitle(month: YearMonth): String {
        val name = composeRule.activity.getString(month.month.toStringRes())
        return if (month.year != today.year) "$name ${month.year}" else name
    }

    private lateinit var inputMode: InputModeManager

    private fun showCalendar(reported: MutableList<YearMonth> = mutableListOf()) {
        composeRule.setContent {
            inputMode = LocalInputModeManager.current
            EventCalendarCompose(
                calendarEventsStore = PreviewCalendarEventsStore(emptyList()),
                onDaySelected = {},
                onMonthChange = { reported += it }
            )
        }
    }

    /** Focuses a day as Tab would: a hardware key first takes the window out of touch mode. */
    private fun focusADay() {
        composeRule.runOnIdle { inputMode.requestInputMode(InputMode.Keyboard) }
        composeRule.onAllNodesWithTag(DayCellTestTag)[10].requestFocus()
        composeRule.waitForIdle()
    }

    @Test
    fun pageDownAndPageUpChangeTheMonthAndHomeComesBack() {
        val reported = mutableListOf<YearMonth>()
        showCalendar(reported)
        focusADay()

        composeRule.onNode(isFocused()).performKeyInput { pressKey(Key.PageDown) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(monthTitle(thisMonth.plusMonths(1))).assertExists()

        focusADay()
        composeRule.onNode(isFocused()).performKeyInput { pressKey(Key.PageDown) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(monthTitle(thisMonth.plusMonths(2))).assertExists()

        focusADay()
        composeRule.onNode(isFocused()).performKeyInput { pressKey(Key.PageUp) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(monthTitle(thisMonth.plusMonths(1))).assertExists()

        focusADay()
        composeRule.onNode(isFocused()).performKeyInput { pressKey(Key.MoveHome) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(monthTitle(thisMonth)).assertExists()
        assertEquals(thisMonth, reported.last())
    }

    @Test
    fun theArrowKeysMoveTheFocusFromDayToDay() {
        showCalendar()
        focusADay()
        val before = composeRule.onNode(isFocused()).fetchSemanticsNode()

        composeRule.onNode(isFocused()).performKeyInput { pressKey(Key.DirectionRight) }
        composeRule.waitForIdle()
        val right = composeRule.onNode(isFocused()).fetchSemanticsNode()
        assertNotEquals(before.id, right.id)
        assertTrue(right.boundsInRoot.left > before.boundsInRoot.left)

        composeRule.onNode(isFocused()).performKeyInput { pressKey(Key.DirectionDown) }
        composeRule.waitForIdle()
        val below = composeRule.onNode(isFocused()).fetchSemanticsNode()
        assertTrue(below.boundsInRoot.top > right.boundsInRoot.top)
        assertEquals(DayCellTestTag, below.config.getOrNull(SemanticsProperties.TestTag))
    }

    @Test
    fun theMouseWheelPagesOneMonthPerNotch() {
        showCalendar()

        composeRule.onAllNodesWithTag(DayCellTestTag)[10].performMouseInput { moveTo(center); scroll(1f) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(monthTitle(thisMonth.plusMonths(1))).assertExists()

        composeRule.onAllNodesWithTag(DayCellTestTag)[10].performMouseInput { moveTo(center); scroll(-1f) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(monthTitle(thisMonth)).assertExists()
    }

    @Test
    fun everyDayIsATouchTargetOfAtLeast48dp() {
        showCalendar()
        val density = composeRule.density
        val cells = composeRule.onAllNodesWithTag(DayCellTestTag).fetchSemanticsNodes()
        assertTrue(cells.size >= 35)
        cells.forEach { cell ->
            val width = with(density) { cell.size.width.toDp() }
            val height = with(density) { cell.size.height.toDp() }
            assertTrue("width $width", width >= 48.dp)
            assertTrue("height $height", height >= 48.dp)
        }
    }

    @Test
    fun onAHalfOpenedFoldableTheGridBreaksBetweenTwoWeeksAtTheFold() {
        val hingeTop = 1000f
        composeRule.setContent {
            CompositionLocalProvider(LocalCalendarHinge provides CalendarHinge(false, hingeTop, hingeTop + 40f)) {
                MonthView(
                    yearMonth = thisMonth,
                    calendarOptions = defaultCalendarOptions(),
                    calendarStyle = defaultCalendarStyle(),
                    events = emptyList(),
                    onDaySelected = {}
                )
            }
        }
        composeRule.waitForIdle()

        val top = composeRule.onNodeWithTag(HingeTopTestTag).fetchSemanticsNode()
        assertEquals(hingeTop, top.boundsInWindow.bottom, 1.5f)
        // No day cell lies on the fold.
        composeRule.onAllNodesWithTag(DayCellTestTag).fetchSemanticsNodes().forEach { cell ->
            val bounds = cell.boundsInWindow
            assertTrue("$bounds", bounds.bottom <= hingeTop + 1f || bounds.top >= hingeTop + 40f - 1f)
        }
    }
}
