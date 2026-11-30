package com.nmd.eventCalendar.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nmd.eventCalendar.compose.model.Event
import com.nmd.eventCalendar.compose.model.EventTimeRange
import com.nmd.eventCalendar.compose.ui.components.TimeGridView
import com.nmd.eventCalendar.compose.ui.config.CalendarOptions
import com.nmd.eventCalendar.compose.ui.config.CalendarStyle
import com.nmd.eventCalendar.compose.ui.config.defaultCalendarOptions
import com.nmd.eventCalendar.compose.ui.config.defaultCalendarStyle
import com.nmd.eventCalendar.compose.ui.events.CalendarEventsStore
import com.nmd.eventCalendar.compose.ui.events.PreviewCalendarEventsStore
import com.nmd.eventCalendar.compose.util.isAllDayInTimeGrid
import com.nmd.eventCalendar.compose.util.rememberToday
import com.nmd.eventCalendar.compose.util.visibleTimeGridDays
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import kotlin.time.Clock

/**
 * A time-based week/day calendar view entry point.
 *
 * This view displays a time grid where events are positioned vertically according to their
 * start and end times. It supports displaying 1, 3, or 7 consecutive days: the 7-day view shows the
 * current week (aligned to [CalendarOptions.weekStart]); shorter views start with today, so today
 * is always visible. Events without a (valid) time range, including multi-day events, are shown in
 * an all-day row above the hour grid. Initially the grid scrolls to the earliest visible event (or
 * 08:00 if there is none).
 *
 * @param modifier Modifier applied to the root layout.
 * @param calendarStyle Custom styling for colors and typography.
 * @param calendarOptions Functional configuration (e.g., week start, number of visible days).
 * @param calendarEventsStore Store providing the events to be displayed.
 * @param onDaySelected Callback triggered when a day (background) is selected.
 * @param onEventSelected Callback triggered when a specific event is selected.
 */
@Composable
fun EventCalendarWeekTime(
    modifier: Modifier = Modifier,
    calendarStyle: CalendarStyle = defaultCalendarStyle(),
    calendarOptions: CalendarOptions = defaultCalendarOptions(),
    calendarEventsStore: CalendarEventsStore,
    onDaySelected: (LocalDate) -> Unit = {},
    onEventSelected: (Event) -> Unit = {}
) {
    val events by calendarEventsStore.eventsFlow.collectAsStateWithLifecycle()
    val today = rememberToday()

    val days = remember(today, calendarOptions.weekStart, calendarOptions.noOfVisibleDays) {
        visibleTimeGridDays(
            today = today,
            weekStart = calendarOptions.weekStart,
            noOfVisibleDays = calendarOptions.noOfVisibleDays
        )
    }

    // The hour grid positions timed events within a single day, so it keys them by their start day.
    // All-day events (incl. multi-day ones) go to the all-day row on every day they cover. Built
    // only for the visible days, so the cost stays bounded.
    val eventsByDate = remember(events, days) {
        days.associateWith { day -> events.filter { !isAllDayInTimeGrid(it) && it.date == day } }
    }
    val allDayEventsByDate = remember(events, days) {
        days.associateWith { day -> events.filter { isAllDayInTimeGrid(it) && it.occursOn(day) } }
    }

    TimeGridView(
        modifier = modifier,
        days = days,
        eventsByDate = eventsByDate,
        allDayEventsByDate = allDayEventsByDate,
        calendarStyle = calendarStyle,
        onDaySelected = onDaySelected,
        onEventSelected = onEventSelected,
        scrollBarVisible = calendarOptions.scrollBarVisible
    )
}

@Preview(showBackground = true)
@Composable
internal fun EventCalendarWeekTimePreview() {
    val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
    val store = remember {
        PreviewCalendarEventsStore(
            initialEvents = listOf(
                Event(
                    today,
                    "Meeting",
                    shapeColor = Color.Blue,
                    textColor = Color.White,
                    timeRange = EventTimeRange(9, 0, 10, 30)
                ),
                Event(
                    today,
                    "Workshop",
                    shapeColor = Color.Red,
                    textColor = Color.White,
                    timeRange = EventTimeRange(10, 0, 12, 0)
                ),
                Event(
                    today.plus(1, DateTimeUnit.DAY),
                    "Lunch",
                    shapeColor = Color.Green,
                    textColor = Color.Black,
                    timeRange = EventTimeRange(12, 0, 13, 0)
                )
            )
        )
    }

    EventCalendarWeekTime(
        calendarEventsStore = store,
        calendarOptions = defaultCalendarOptions().copy(noOfVisibleDays = 3)
    )
}