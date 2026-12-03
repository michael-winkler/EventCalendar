package com.nmd.eventCalendar.compose.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nmd.eventCalendar.compose.EventCalendarCompose
import com.nmd.eventCalendar.compose.model.Event
import com.nmd.eventCalendar.compose.ui.config.defaultCalendarOptions
import com.nmd.eventCalendar.compose.ui.events.PreviewCalendarEventsStore
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.time.Clock

/**
 * A small tablet in landscape (960 x 600 dp) uses the large scale, but its week rows are short once
 * an app bar sits above the calendar. A week with two lanes must still show its bars there - with
 * the large lane height only the "+N" line was left.
 */
// Real font metrics: in the legacy graphics mode the text is smaller and the row looked roomier.
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w960dp-h600dp-land-320dpi")
class LaneFitUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun aWeekWithTwoLanesShowsBothBarsInAShortTabletRow() {
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        val events = listOf(
            Event(today, "Trip", Color.Blue, Color.White, endDate = today.plus(DatePeriod(days = 2))),
            Event(today.plus(DatePeriod(days = 1)), "Dentist", Color.Red, Color.White)
        )
        composeRule.setContent {
            // The room an app's top bar and the system bars leave on such a tablet.
            Box(Modifier.fillMaxWidth().height(460.dp)) {
                EventCalendarCompose(
                    calendarEventsStore = PreviewCalendarEventsStore(events),
                    calendarOptions = defaultCalendarOptions().copy(calendarWeekVisible = true),
                    onDaySelected = {},
                    onMonthChange = {}
                )
            }
        }
        composeRule.waitForIdle()

        fun shown(text: String) =
            composeRule.onAllNodesWithText(text, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        assertTrue("the trip bar is drawn", shown("Trip"))
        assertTrue("the dentist bar is drawn", shown("Dentist"))
        assertTrue("no event is hidden behind +N", !shown("+1"))
    }
}
