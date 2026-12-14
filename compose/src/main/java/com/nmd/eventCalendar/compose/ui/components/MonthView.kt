package com.nmd.eventCalendar.compose.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nmd.eventCalendar.compose.model.CalendarDay
import com.nmd.eventCalendar.compose.model.Event
import com.nmd.eventCalendar.compose.model.WeekItemPosition
import com.nmd.eventCalendar.compose.model.YearMonth
import com.nmd.eventCalendar.compose.ui.config.CalendarOptions
import com.nmd.eventCalendar.compose.ui.config.CalendarScale
import com.nmd.eventCalendar.compose.ui.config.CalendarStyle
import com.nmd.eventCalendar.compose.ui.config.CompactCalendarScale
import com.nmd.eventCalendar.compose.ui.config.LocalCalendarScale
import com.nmd.eventCalendar.compose.ui.config.calendarMonthGrid
import com.nmd.eventCalendar.compose.ui.config.calendarRow
import com.nmd.eventCalendar.compose.ui.config.defaultCalendarOptions
import com.nmd.eventCalendar.compose.ui.config.defaultCalendarStyle
import com.nmd.eventCalendar.compose.ui.shapes.rememberDayCornerShapes
import com.nmd.eventCalendar.compose.util.CalendarHinge
import com.nmd.eventCalendar.compose.util.EventSegment
import com.nmd.eventCalendar.compose.util.LocalCalendarHinge
import com.nmd.eventCalendar.compose.util.assignEventLanes
import com.nmd.eventCalendar.compose.util.eventsInRange
import com.nmd.eventCalendar.compose.util.generateMonthDays
import com.nmd.eventCalendar.compose.util.isoWeekNumberOfRow
import com.nmd.eventCalendar.compose.util.mergeAdjacentEvents
import com.nmd.eventCalendar.compose.util.rememberToday
import com.nmd.eventCalendar.compose.util.rowsAboveHinge
import com.nmd.eventCalendar.compose.util.segmentsForWeek
import kotlin.time.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn

/** A week row is never lower than this when the grid breaks at a foldable's hinge. */
private val MinWeekRowHeight: Dp = 48.dp

/** Test tag of the part of the month grid above a tabletop hinge. */
internal const val HingeTopTestTag = "EventCalendar.HingeTop"

/**
 * Renders a month grid view (6 weeks x 7 days) or a single week if restricted.
 *
 * In phone landscape mode, each week row uses a fixed height ([com.nmd.eventCalendar.compose.ui.config.CalendarRowHeight]) so the
 * whole month can extend beyond the viewport and be scrolled by a parent container.
 *
 * @param yearMonth The month to display.
 * @param calendarOptions Calendar configuration options (week start, week numbers visibility, single week mode, etc.).
 * @param calendarStyle Styling configuration (colors, typography sizes, etc.).
 * @param events All events of the calendar, in display order (see [com.nmd.eventCalendar.compose.ui.events.CalendarEventsStore.eventsFlow]).
 * @param onDaySelected Callback invoked when a day is tapped.
 * @param phoneLandscape If true, uses a fixed row height optimized for phone landscape layouts.
 */
@Composable
internal fun MonthView(
    yearMonth: YearMonth,
    calendarOptions: CalendarOptions,
    calendarStyle: CalendarStyle,
    events: List<Event>,
    onDaySelected: (calendarDay: CalendarDay) -> Unit,
    phoneLandscape: Boolean = false
) {
    val today = rememberToday()

    val gridDays = remember(
        yearMonth,
        calendarOptions.weekStart,
        calendarOptions.isCurrentWeekOnly,
        today
    ) {
        generateMonthDays(
            yearMonth = yearMonth,
            weekStart = calendarOptions.weekStart,
            isCurrentWeekOnly = calendarOptions.isCurrentWeekOnly,
            today = today
        )
    }

    // One pass over all events (instead of filtering them once per day): only the events of this
    // page are kept and put on the days they cover, so the cost of a page barely grows with the
    // total number of events.
    val pageEvents = remember(gridDays, events) {
        eventsInRange(events, firstDay = gridDays.first().date, dayCount = gridDays.size)
    }

    val baseDays = remember(gridDays, pageEvents) {
        gridDays.mapIndexed { index, day -> day.copy(events = pageEvents.byDay[index]) }
    }

    val weeks: List<List<CalendarDay>> = remember(baseDays) { baseDays.chunked(7) }

    val weekNumbers = remember(weeks, calendarOptions.calendarWeekVisible) {
        if (!calendarOptions.calendarWeekVisible) emptyList()
        else weeks.map { week -> isoWeekNumberOfRow(week.first().date) }
    }

    // Distinct events across the whole visible grid get a stable lane so multi-day events keep the
    // same row across consecutive weeks and render as one continuous bar. Segments are then resolved
    // per week (a multi-day event crossing a week boundary yields one segment per week).
    val weekSegments: List<List<EventSegment>> =
        remember(weeks, pageEvents, calendarOptions.mergeAdjacentEvents) {
            // Each event of the page exactly once (a multi-day event is not repeated per day). Events
            // sharing an id, e.g. recurring ones built with copy(date = ...), stay separate bars.
            val distinctEvents = pageEvents.inRange
            // Optionally combine separate single-day, all-day events of the same type on consecutive
            // days into one continuous bar (see mergeAdjacentEvents for the safeguards).
            val renderEvents =
                if (calendarOptions.mergeAdjacentEvents) mergeAdjacentEvents(distinctEvents)
                else distinctEvents
            val lanes = assignEventLanes(renderEvents)
            weeks.map { week ->
                segmentsForWeek(
                    weekDates = week.map { it.date },
                    events = renderEvents
                ) { event -> lanes[event] ?: 0 }
            }
        }

    val cornerShapes = rememberDayCornerShapes(
        outerRadius = 16.dp,
        innerRadius = 4.dp
    )

    val weekColumnWidth = LocalCalendarScale.current.weekColumnWidth

    // A foldable half open like a laptop: the grid breaks between two weeks at the fold instead of
    // running a week through it (see rowsAboveHinge). Not while the grid scrolls or shows one week.
    // Held like a book, the day columns move to the fold instead (see dayColumnBounds in WeekRow).
    val hinge = LocalCalendarHinge.current
    val density = LocalDensity.current
    var gridTop by remember { mutableFloatStateOf(0f) }
    var gridHeight by remember { mutableFloatStateOf(0f) }
    val rowsAbove =
        if (phoneLandscape || calendarOptions.isCurrentWeekOnly) null
        else rowsAboveHinge(hinge, gridTop, gridHeight, weeks.size, with(density) { MinWeekRowHeight.toPx() })

    @Composable
    fun ColumnScope.WeekLine(weekIndex: Int) {
        val week = weeks[weekIndex]
        val segments = weekSegments[weekIndex]

        Row(
            modifier = Modifier.calendarRow(
                columnScope = this,
                options = calendarOptions,
                isPhoneLandscape = phoneLandscape
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (calendarOptions.calendarWeekVisible) {
                val weekNumber = weekNumbers[weekIndex]
                val position = when {
                    weeks.size == 1 -> WeekItemPosition.Middle
                    weekIndex == 0 -> WeekItemPosition.Top
                    weekIndex == weeks.lastIndex -> WeekItemPosition.Bottom
                    else -> WeekItemPosition.Middle
                }

                WeekItem(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(weekColumnWidth),
                    weekNumber = weekNumber,
                    position = position,
                    calendarStyle = calendarStyle,
                    isSingle = calendarOptions.isCurrentWeekOnly
                )
            }

            WeekRow(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(1f),
                week = week,
                segments = segments,
                weekIndex = weekIndex,
                lastWeekIndex = weeks.lastIndex,
                isSingleWeek = calendarOptions.isCurrentWeekOnly,
                visibleMonth = yearMonth,
                today = today,
                calendarStyle = calendarStyle,
                cornerShapes = cornerShapes,
                onDaySelected = onDaySelected
            )
        }
    }

    val scale = LocalCalendarScale.current
    val textMeasurer = rememberTextMeasurer()
    val textStyle = LocalTextStyle.current

    BoxWithConstraints(
        modifier = Modifier
            .calendarMonthGrid(
                options = calendarOptions,
                isPhoneLandscape = phoneLandscape
            )
            .onGloballyPositioned {
                gridTop = it.positionInWindow().y
                gridHeight = it.size.height.toFloat()
            }
    ) {
        // The large scale only where it costs no event bar: its taller day numbers and bars leave a
        // short week row (a small tablet in landscape, under an app bar) room for a single line, and
        // a week with two lanes then showed nothing but "+N". Such a month keeps the compact sizes in
        // its grid; the calendar-week column keeps its width so the head above still lines up.
        val gridScale = remember(scale, weekSegments, maxHeight, calendarStyle.textUnit, textStyle, density) {
            val fixedRows = phoneLandscape || calendarOptions.isCurrentWeekOnly
            if (!scale.large || fixedRows || maxHeight == Dp.Infinity || weeks.isEmpty()) return@remember scale
            val compact = CompactCalendarScale.copy(weekColumnWidth = scale.weekColumnWidth)
            val rowHeight = maxHeight / weeks.size
            fun dayLine(of: CalendarScale): Dp {
                val size = calendarStyle.textUnit * of.textFactor
                val measured = textMeasurer.measure("30", textStyle.merge(TextStyle(fontSize = size, lineHeight = size)))
                return with(density) { measured.size.height.toDp() } + DayNumberVerticalPadding * 2
            }
            val largeLine = dayLine(scale)
            val compactLine = dayLine(compact)
            val costsBars = weekSegments.any { segments ->
                val needed = segments.map { it.lane }.distinct().size
                needed > 0 &&
                    fitWeekRow(rowHeight, largeLine, needed, scale, density).bars(needed) <
                    fitWeekRow(rowHeight, compactLine, needed, compact, density).bars(needed)
            }
            if (costsBars) compact else scale
        }

        CompositionLocalProvider(LocalCalendarScale provides gridScale) {
            MonthGrid(
                fillsHeight = !(phoneLandscape || calendarOptions.isCurrentWeekOnly),
                weekCount = weeks.size,
                hinge = hinge,
                rowsAbove = rowsAbove,
                gridTop = gridTop,
                weekLine = { WeekLine(it) }
            )
        }
    }
}

/**
 * The week rows of [MonthView], broken at a tabletop hinge when [rowsAbove] says so.
 */
@Composable
private fun MonthGrid(
    fillsHeight: Boolean,
    weekCount: Int,
    hinge: CalendarHinge?,
    rowsAbove: Int?,
    gridTop: Float,
    weekLine: @Composable ColumnScope.(Int) -> Unit
) {
    val density = LocalDensity.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (fillsHeight) Modifier.fillMaxHeight() else Modifier)
    ) {
        if (hinge == null || rowsAbove == null) {
            (0 until weekCount).forEach { weekLine(it) }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(with(density) { (hinge.start - gridTop).toDp() })
                    .testTag(HingeTopTestTag)
            ) {
                (0 until rowsAbove).forEach { weekLine(it) }
            }
            Spacer(Modifier.height(with(density) { (hinge.end - hinge.start).toDp() }))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                (rowsAbove until weekCount).forEach { weekLine(it) }
            }
        }
    }
}

private fun monthPreviewEvents(previewToday: LocalDate): List<Event> = listOf(
    Event(previewToday, "Cooking", shapeColor = Color(0xFFEF6C00), textColor = Color.White),
    Event(previewToday, "Board Games", shapeColor = Color(0xFF43A047), textColor = Color.White),
    // Multi-day event spanning several days (and across a week boundary).
    Event(
        date = previewToday.minus(2, kotlinx.datetime.DateTimeUnit.DAY),
        name = "Vacation",
        shapeColor = Color(0xFF039BE5),
        textColor = Color.White,
        endDate = previewToday.plus(5, kotlinx.datetime.DateTimeUnit.DAY)
    ),
    Event(
        date = previewToday.plus(1, kotlinx.datetime.DateTimeUnit.DAY),
        name = "Conference",
        shapeColor = Color(0xFF3949AB),
        textColor = Color.White,
        endDate = previewToday.plus(3, kotlinx.datetime.DateTimeUnit.DAY)
    ),
)

@Preview(showBackground = true)
@Composable
internal fun MonthViewPreview() {
    val previewToday = Clock.System.todayIn(TimeZone.currentSystemDefault())
    val events = remember(previewToday) { monthPreviewEvents(previewToday) }

    MonthView(
        yearMonth = YearMonth.now(),
        calendarOptions = defaultCalendarOptions().copy(calendarWeekVisible = true),
        calendarStyle = defaultCalendarStyle(),
        events = events,
        onDaySelected = {},
        phoneLandscape = false
    )
}

@Preview(
    showBackground = true,
    widthDp = 740,
    heightDp = 360
)
@Composable
internal fun MonthViewPreviewLandscape() {
    val previewToday = Clock.System.todayIn(TimeZone.currentSystemDefault())
    val events = remember(previewToday) { monthPreviewEvents(previewToday) }

    MonthView(
        yearMonth = YearMonth.now(),
        calendarOptions = defaultCalendarOptions().copy(calendarWeekVisible = true),
        calendarStyle = defaultCalendarStyle(),
        events = events,
        onDaySelected = {},
        phoneLandscape = true
    )
}