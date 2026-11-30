package com.nmd.eventCalendar.compose.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nmd.eventCalendar.compose.model.CalendarDay
import com.nmd.eventCalendar.compose.model.Event
import com.nmd.eventCalendar.compose.model.MonthHeaderLayout
import com.nmd.eventCalendar.compose.model.YearMonth
import com.nmd.eventCalendar.compose.ui.components.MonthHeader
import com.nmd.eventCalendar.compose.ui.components.MonthView
import com.nmd.eventCalendar.compose.ui.components.WeekHeader
import com.nmd.eventCalendar.compose.ui.config.CalendarOptions
import com.nmd.eventCalendar.compose.ui.config.CalendarStyle
import com.nmd.eventCalendar.compose.ui.config.calendarBody
import com.nmd.eventCalendar.compose.ui.config.calendarMonthGrid
import com.nmd.eventCalendar.compose.ui.config.calendarRoot
import com.nmd.eventCalendar.compose.ui.config.defaultCalendarOptions
import com.nmd.eventCalendar.compose.ui.config.defaultCalendarStyle
import com.nmd.eventCalendar.compose.ui.controller.CalendarController
import com.nmd.eventCalendar.compose.ui.controller.rememberCalendarController
import com.nmd.eventCalendar.compose.ui.events.CalendarEventsStore
import com.nmd.eventCalendar.compose.ui.events.PreviewCalendarEventsStore
import com.nmd.eventCalendar.compose.ui.input.calendarKeys
import com.nmd.eventCalendar.compose.ui.input.monthWheel
import com.nmd.eventCalendar.compose.util.isPhoneLandscapeWindow
import kotlin.time.Clock
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

private val MonthHeaderWidthLandscape = 48.dp

/**
 * Root composable that renders the full calendar UI.
 *
 * This composable adapts its layout based on the current window size:
 * - In **portrait** mode a vertical layout is used with the month header at the top.
 * - In **phone landscape** mode a horizontal layout is used with the month header rendered as a
 *   side bar on the leading edge.
 *
 * Internally, [CalendarScreen] wires together:
 * - [MonthHeader] for month title and previous/next navigation.
 * - [WeekHeader] for the weekday label row (Mon–Sun).
 * - A [HorizontalPager] backed by [CalendarController] for month-to-month swiping.
 * - [MonthView] for the actual 6×7 day grid inside each pager page, including the optional ISO
 *   week-number column (rendered per page so it swipes together with the grid it labels).
 *
 * Event data is consumed from [calendarEventsStore] via its [CalendarEventsStore.eventsFlow]
 * and resolved per date on each composition.
 *
 * @param modifier Modifier applied to the root layout container.
 * @param calendarController Controller that owns the [PagerState] and provides navigation helpers.
 * @param calendarEventsStore Store that exposes events grouped by date as a [kotlinx.coroutines.flow.StateFlow].
 * @param calendarOptions Configuration options (week start, header/week-number visibility, date bounds).
 * @param calendarStyle Styling configuration (colors, typography sizes).
 * @param onDaySelected Callback invoked when the user taps a day cell.
 * @param onMonthChange Callback invoked whenever the visible month changes (paging or programmatic navigation).
 */
@Composable
internal fun CalendarScreen(
    modifier: Modifier,
    calendarController: CalendarController,
    calendarEventsStore: CalendarEventsStore,
    calendarOptions: CalendarOptions,
    calendarStyle: CalendarStyle,
    onDaySelected: (CalendarDay) -> Unit,
    onMonthChange: (YearMonth) -> Unit
) {
    val onMonthChangeState = rememberUpdatedState(onMonthChange)
    val onDaySelectedState = rememberUpdatedState(onDaySelected)

    val pagerState = calendarController.pagerState

    val currentMonth by remember(calendarController, pagerState) {
        derivedStateOf { calendarController.pageToMonth(pagerState.currentPage) }
    }

    LaunchedEffect(pagerState, calendarController) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .map { page -> calendarController.pageToMonth(page) }
            .distinctUntilChanged()
            .collect { month -> onMonthChangeState.value(month) }
    }

    // Each month page picks its own events from this flat list in a single pass (see MonthView).
    val events = calendarEventsStore.eventsFlow.collectAsStateWithLifecycle().value

    val onPrevMonth: () -> Unit =
        remember(calendarController) { { calendarController.goToPreviousMonth() } }
    val onNextMonth: () -> Unit =
        remember(calendarController) { { calendarController.goToNextMonth() } }

    val phoneLandscape = isPhoneLandscapeWindow()

    // Page Up / Page Down / Home change the month while the focus is inside the calendar; a single
    // week has no months to page through.
    val keys =
        if (calendarOptions.isCurrentWeekOnly) Modifier else Modifier.calendarKeys(calendarController)

    if (phoneLandscape) {
        val rootModifier = modifier
            .calendarRoot(options = calendarOptions, isPhoneLandscape = true)
            .then(keys)

        Row(modifier = rootModifier) {
            if (calendarOptions.headerVisible) {
                Column(
                    modifier = Modifier
                        .width(MonthHeaderWidthLandscape)
                        .then(if (calendarOptions.isCurrentWeekOnly) Modifier.wrapContentHeight() else Modifier.fillMaxHeight()),
                    verticalArrangement = Arrangement.Top
                ) {
                    MonthHeader(
                        currentMonth = currentMonth,
                        onPreviousMonth = onPrevMonth,
                        onNextMonth = onNextMonth,
                        calendarStyle = calendarStyle,
                        layout = MonthHeaderLayout.SideBar,
                        showNavigation = !calendarOptions.isCurrentWeekOnly
                    )
                }
            }

            Column(
                modifier = Modifier
                    .then(
                        if (calendarOptions.isCurrentWeekOnly) Modifier
                            .fillMaxWidth()
                            .wrapContentHeight() else Modifier
                            .fillMaxHeight()
                            .weight(1f)
                    )
            ) {
                CalendarPagerSection(
                    modifier = Modifier.calendarMonthGrid(
                        options = calendarOptions,
                        isPhoneLandscape = true
                    ),
                    pagerState = pagerState,
                    calendarController = calendarController,
                    calendarOptions = calendarOptions,
                    calendarStyle = calendarStyle,
                    currentMonth = currentMonth,
                    events = events,
                    onDaySelected = { day -> onDaySelectedState.value(day) },
                    phoneLandscape = true
                )
            }
        }
    } else {
        val rootModifier = modifier
            .calendarRoot(options = calendarOptions, isPhoneLandscape = false)
            .then(keys)

        Column(modifier = rootModifier) {
            if (calendarOptions.headerVisible) {
                MonthHeader(
                    currentMonth = currentMonth,
                    onPreviousMonth = onPrevMonth,
                    onNextMonth = onNextMonth,
                    calendarStyle = calendarStyle,
                    layout = MonthHeaderLayout.TopBar,
                    showNavigation = !calendarOptions.isCurrentWeekOnly
                )
            } else {
                Column(Modifier.height(0.dp)) {}
            }

            CalendarPagerSection(
                modifier = Modifier.calendarMonthGrid(
                    options = calendarOptions,
                    isPhoneLandscape = false
                ),
                pagerState = pagerState,
                calendarController = calendarController,
                calendarOptions = calendarOptions,
                calendarStyle = calendarStyle,
                currentMonth = currentMonth,
                events = events,
                onDaySelected = { day -> onDaySelectedState.value(day) },
                phoneLandscape = false
            )
        }
    }
}

/**
 * Section that contains the [WeekHeader] and the [MonthPager] (whose pages include the optional
 * week-number column).
 *
 * @param modifier Modifier applied to the section.
 * @param pagerState The state of the horizontal pager.
 * @param calendarController Controller for calendar navigation and page-to-month mapping.
 * @param calendarOptions Configuration options for the calendar.
 * @param calendarStyle Styling configuration for the calendar.
 * @param currentMonth The currently visible month.
 * @param events All events, in display order.
 * @param onDaySelected Callback when a day is selected.
 * @param phoneLandscape Whether the device is in phone landscape mode.
 */
@Composable
private fun ColumnScope.CalendarPagerSection(
    modifier: Modifier = Modifier,
    pagerState: PagerState,
    calendarController: CalendarController,
    calendarOptions: CalendarOptions,
    calendarStyle: CalendarStyle,
    currentMonth: YearMonth,
    events: List<Event>,
    onDaySelected: (CalendarDay) -> Unit,
    phoneLandscape: Boolean
) {
    val scrollState = rememberScrollState()
    Column(
        modifier = modifier.calendarBody(
            columnScope = this,
            options = calendarOptions,
            isPhoneLandscape = phoneLandscape,
            scrollState = scrollState
        )
    ) {
        WeekHeader(
            currentMonth = currentMonth,
            calendarOptions = calendarOptions,
            calendarStyle = calendarStyle
        )

        Column(
            modifier = Modifier.calendarMonthGrid(
                options = calendarOptions,
                isPhoneLandscape = phoneLandscape
            )
        ) {
            // The week numbers are part of each page (see MonthView) rather than a separate column
            // next to the pager: a fixed column would keep showing the previous month's numbers while
            // the grid is being swiped and only switch once the pager passes the halfway point.
            MonthPager(
                modifier = Modifier.calendarMonthGrid(
                    options = calendarOptions,
                    isPhoneLandscape = phoneLandscape
                ),
                pagerState = pagerState,
                calendarController = calendarController,
                calendarOptions = calendarOptions,
                calendarStyle = calendarStyle,
                events = events,
                onDaySelected = onDaySelected,
                phoneLandscape = phoneLandscape
            )
        }
    }
}

/**
 * Horizontal pager that allows swiping between months.
 *
 * @param modifier Modifier applied to the pager.
 * @param pagerState The state of the horizontal pager.
 * @param calendarController Controller for calendar navigation and page-to-month mapping.
 * @param calendarOptions Configuration options for the calendar.
 * @param calendarStyle Styling configuration for the calendar.
 * @param events All events, in display order.
 * @param onDaySelected Callback when a day is selected.
 * @param phoneLandscape Whether the device is in phone landscape mode.
 */
@Composable
private fun MonthPager(
    modifier: Modifier,
    pagerState: PagerState,
    calendarController: CalendarController,
    calendarOptions: CalendarOptions,
    calendarStyle: CalendarStyle,
    events: List<Event>,
    onDaySelected: (CalendarDay) -> Unit,
    phoneLandscape: Boolean
) {
    HorizontalPager(
        // The mouse wheel pages the months too, unless the weeks scroll vertically themselves.
        modifier = if (calendarOptions.isCurrentWeekOnly) modifier
        else modifier.monthWheel(calendarController, scrollsVertically = phoneLandscape),
        state = pagerState,
        pageSize = PageSize.Fill,
        beyondViewportPageCount = 0,
        key = { page -> calendarController.pageToMonth(page).let { "${it.year}-${it.monthValue}" } }
    ) { page ->
        val month = calendarController.pageToMonth(page)

        MonthView(
            yearMonth = month,
            calendarOptions = calendarOptions,
            calendarStyle = calendarStyle,
            events = events,
            onDaySelected = onDaySelected,
            phoneLandscape = phoneLandscape
        )
    }
}

@Preview(showBackground = true)
@Composable
internal fun CalendarScreenPreview() {
    val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
    val store = remember {
        PreviewCalendarEventsStore(
            initialEvents = listOf(
                Event(today, "Cooking", shapeColor = Color(0xFFEF6C00), textColor = Color.White),
                Event(
                    today,
                    "Board Games",
                    shapeColor = Color(0xFF43A047),
                    textColor = Color.White
                ),
                Event(today, "Volunteer", shapeColor = Color(0xFF3949AB), textColor = Color.White),
                Event(
                    today,
                    "Movie Night",
                    shapeColor = Color(0xFFFDD835),
                    textColor = Color.Black
                ),
                Event(today, "Vacation", shapeColor = Color(0xFF039BE5), textColor = Color.White)
            )
        )
    }

    CalendarScreen(
        modifier = Modifier.fillMaxSize(),
        calendarController = rememberCalendarController(defaultCalendarOptions()),
        calendarEventsStore = store,
        onDaySelected = {},
        onMonthChange = {},
        calendarOptions = defaultCalendarOptions().copy(calendarWeekVisible = true),
        calendarStyle = defaultCalendarStyle()
    )
}