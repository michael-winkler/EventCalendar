package com.nmd.eventCalendar.compose.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.nmd.eventCalendar.compose.model.CalendarDay
import com.nmd.eventCalendar.compose.model.DayCornerPosition
import com.nmd.eventCalendar.compose.model.YearMonth
import com.nmd.eventCalendar.compose.ui.config.CalendarScale
import com.nmd.eventCalendar.compose.ui.config.CalendarStyle
import com.nmd.eventCalendar.compose.ui.config.CompactCalendarScale
import com.nmd.eventCalendar.compose.ui.config.LocalCalendarScale
import com.nmd.eventCalendar.compose.ui.input.handPointer
import com.nmd.eventCalendar.compose.ui.shapes.DayCornerShapes
import com.nmd.eventCalendar.compose.util.EventSegment
import com.nmd.eventCalendar.compose.util.LaneFit
import com.nmd.eventCalendar.compose.util.LocalCalendarHinge
import com.nmd.eventCalendar.compose.util.dayCellLabel
import com.nmd.eventCalendar.compose.util.dayColumnBounds
import com.nmd.eventCalendar.compose.util.fitLanes
import com.nmd.eventCalendar.compose.util.monthDisplayName
import kotlin.math.roundToInt
import kotlinx.datetime.LocalDate


// Vertical room a lane needs around its single text line.
private val LaneTextPadding = 4.dp
private val LaneSpacing = 2.dp
private val EventBarShapeRadius = 6.dp

// Inset around each day cell's background. Event bars use the same value at both ends so a bar sits
// exactly inside its day cells; a continuation across a week boundary is shown by a flat corner.
private val CellPadding = 2.dp

private const val DaysPerWeek = 7

// Space above and below a week row's content, and between its day numbers and its event lanes.
private val RowContentPadding = 4.dp
private val LaneTopPadding = 4.dp

/** No day column gets narrower than this when the columns move to a foldable's fold. */
internal val MinFoldColumnWidth = 40.dp

/** Width of the ring around the day cell that has the keyboard focus. */
private val FocusRingWidth = 2.dp

/** Test tag of every clickable day cell. */
internal const val DayCellTestTag = "EventCalendar.DayCell"

/*
 * Integer pixel boundaries of the 7 day columns: [x0, x1, ... x7], with x0 = 0 and x7 = full width
 * (dayColumnBounds; on a foldable held like a book one boundary lies on the fold).
 *
 * Both the day-cell backgrounds and the event bars are placed against these shared boundaries, so a
 * multi-day bar spanning columns a..b lines up pixel-exactly with cells a and b. (Using Compose
 * `weight` twice - once for the 7 equal cells, once for a wide multi-column bar - rounds the two
 * independently and drifts by a pixel or two.)
 */

/**
 * Renders a full calendar week: the day-cell backgrounds, the day numbers, and the event lanes.
 *
 * Events are drawn as continuous horizontal bars that can span several day columns. Multi-day
 * events keep the same lane across the whole week (and across weeks, thanks to the lane assignment
 * performed at the month level), so a bar that runs from e.g. Saturday into the next week appears
 * as one object rather than duplicated single-day chips.
 *
 * The day-cell backgrounds form the click layer: taps anywhere in a column (including on an event
 * bar) select that day, matching the previous behaviour.
 *
 * @param modifier Modifier applied to the week container (usually carries the row height).
 * @param week The 7 [CalendarDay]s of this week, ordered by the configured week start.
 * @param segments Precomputed event segments for this week (see [EventSegment]).
 * @param weekIndex Index of this week within the grid (used for corner rounding).
 * @param lastWeekIndex Index of the last week within the grid (used for corner rounding).
 * @param isSingleWeek Whether the calendar is rendering a single week only.
 * @param visibleMonth The month currently displayed (used to determine "today").
 * @param today The current date, used for the "today" badge.
 * @param calendarStyle Styling configuration (colors, typography sizes, etc.).
 * @param cornerShapes Prebuilt day-cell corner shapes.
 * @param onDaySelected Callback invoked when a day column is tapped.
 */
@Composable
internal fun WeekRow(
    modifier: Modifier = Modifier,
    week: List<CalendarDay>,
    segments: List<EventSegment>,
    weekIndex: Int,
    lastWeekIndex: Int,
    isSingleWeek: Boolean,
    visibleMonth: YearMonth,
    today: LocalDate,
    calendarStyle: CalendarStyle,
    cornerShapes: DayCornerShapes,
    onDaySelected: (calendarDay: CalendarDay) -> Unit
) {
    val hinge = LocalCalendarHinge.current
    var rowLeft by remember { mutableFloatStateOf(0f) }
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { rowLeft = it.positionInWindow().x }
    ) {
        val density = LocalDensity.current
        val totalWidthPx = with(density) { maxWidth.toPx() }
        val minColumnPx = with(density) { MinFoldColumnWidth.toPx() }
        val bounds = remember(totalWidthPx, hinge, rowLeft, minColumnPx) {
            dayColumnBounds(totalWidthPx, hinge, rowLeft, minColumnPx)
        }

        fun columnWidth(from: Int, to: Int) = with(density) { (bounds[to] - bounds[from]).toDp() }

        // Background + click layer: one rounded cell per day column.
        Row(modifier = Modifier.fillMaxSize()) {
            week.forEachIndexed { dayIndex, day ->
                val corner = dayCornerFor(
                    row = weekIndex,
                    col = dayIndex,
                    lastRow = lastWeekIndex
                )
                val shape = cornerShapes.forPosition(
                    position = corner,
                    isFirstInSingleWeek = isSingleWeek && dayIndex == 0,
                    isLastInSingleWeek = isSingleWeek && dayIndex == 6
                )
                // The day number and event bars live in a separate, non-interactive layer, so the
                // clickable cell has to carry its own label for screen readers (TalkBack).
                val label = dayCellLabel(day, monthDisplayName(day.date.month))
                val interaction = remember { MutableInteractionSource() }
                val focused by interaction.collectIsFocusedAsState()
                // The whole column is the touch target (the gaps between the cells included), so a
                // day stays easy to hit in narrow windows; the ripple and the keyboard focus ring are
                // drawn on the visible cell.
                Box(
                    modifier = Modifier
                        .width(columnWidth(dayIndex, dayIndex + 1))
                        .fillMaxHeight()
                        .handPointer()
                        .clickable(interactionSource = interaction, indication = null) {
                            onDaySelected(day)
                        }
                        .semantics { contentDescription = label }
                        .testTag(DayCellTestTag)
                        .padding(CellPadding)
                        .background(calendarStyle.dayItemBackgroundColor, shape)
                        .then(
                            if (focused) Modifier.border(FocusRingWidth, calendarStyle.dayItemTextColor, shape)
                            else Modifier
                        )
                        .clip(shape)
                        .indication(interaction, LocalIndication.current)
                )
            }
        }

        // Content layer: day numbers on top, event lanes below. This layer is not interactive, so
        // taps fall through to the background click layer above.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = RowContentPadding)
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEachIndexed { dayIndex, day ->
                    DayNumberCell(
                        modifier = Modifier.width(columnWidth(dayIndex, dayIndex + 1)),
                        calendarDay = day,
                        visibleMonth = visibleMonth,
                        today = today,
                        calendarStyle = calendarStyle
                    )
                }
            }

            EventLanes(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = LaneTopPadding),
                segments = segments,
                bounds = bounds,
                density = density,
                calendarStyle = calendarStyle
            )
        }
    }
}

/**
 * Lays out the event [segments] into stacked lanes, capping the number of visible lanes to what
 * fits in the available height and collapsing the remainder into a per-column "+N" indicator.
 */
@Composable
private fun EventLanes(
    modifier: Modifier,
    segments: List<EventSegment>,
    bounds: IntArray,
    density: Density,
    calendarStyle: CalendarStyle
) {
    if (segments.isEmpty()) {
        Box(modifier = modifier)
        return
    }

    BoxWithConstraints(modifier = modifier) {
        // The text scales with the user's font size, so the lane must grow with it (otherwise large
        // fonts clip the titles). At the default font scale this stays at MinLaneHeight.
        val scale = LocalCalendarScale.current

        // Lanes are assigned globally (so a bar keeps its row across weeks). For the visible-row /
        // overflow budget we only look at the lanes actually present in THIS week and compact them
        // (gaps removed): otherwise a bar on a high global lane could waste blank rows above it or
        // collapse into "+N" even in a week where it is the only event.
        val presentLanes = remember(segments) { segments.map { it.lane }.distinct().sorted() }
        val neededLanes = presentLanes.size

        // The taller bars of the large scale must not cost a bar: a short row falls back to the
        // compact height, or to the height that just holds the compact text (see fitLanes).
        val fit = fitLanes(maxHeight, neededLanes, scale, density)
        val laneHeight = fit.laneHeight.dp
        val eventText = if (fit.compactText) CompactCalendarScale.eventText else scale.eventText
        val overflowText = if (fit.compactText) CompactCalendarScale.overflowText else scale.overflowText
        val maxLanes = fit.lanes
        if (maxLanes == 0) return@BoxWithConstraints

        val overflow = neededLanes > maxLanes
        // Always keep a row for the "+N" indicator when not everything fits - even if that leaves no
        // room for a bar (e.g. landscape or a large font), so hidden events never vanish silently.
        val reserveOverflowRow = overflow
        val visibleRowCount =
            if (reserveOverflowRow) maxLanes - 1 else minOf(neededLanes, maxLanes)

        val visibleLanes = remember(presentLanes, visibleRowCount) {
            presentLanes.take(visibleRowCount)
        }
        val segmentsByRow = remember(segments, visibleLanes) {
            visibleLanes.map { lane -> segments.filter { it.lane == lane } }
        }

        val hiddenPerColumn = remember(segments, visibleLanes, reserveOverflowRow) {
            if (!reserveOverflowRow) IntArray(0)
            else {
                val shown = visibleLanes.toHashSet()
                IntArray(DaysPerWeek) { column ->
                    segments.count { it.lane !in shown && column in it.startColumn..it.endColumn }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(LaneSpacing)) {
            segmentsByRow.forEach { rowSegments ->
                LaneRow(
                    segments = rowSegments,
                    bounds = bounds,
                    density = density,
                    laneHeight = laneHeight,
                    eventText = eventText
                )
            }
            if (reserveOverflowRow) {
                OverflowRow(
                    hiddenPerColumn = hiddenPerColumn,
                    bounds = bounds,
                    density = density,
                    laneHeight = laneHeight,
                    overflowText = overflowText,
                    calendarStyle = calendarStyle
                )
            }
        }
    }
}

/** [fitLanes] for the lanes of a week row, [available] dp high, in [scale]. */
private fun fitLanes(available: Dp, needed: Int, scale: CalendarScale, density: Density): LaneFit {
    fun textLane(text: TextUnit): Dp = with(density) { text.toDp() } + LaneTextPadding
    return fitLanes(
        available = available.value,
        needed = needed,
        spacing = LaneSpacing.value,
        preferred = maxOf(scale.minLaneHeight, textLane(scale.eventText)).value,
        compact = maxOf(CompactCalendarScale.minLaneHeight, textLane(CompactCalendarScale.eventText)).value,
        tight = textLane(CompactCalendarScale.eventText).value
    )
}

/**
 * What the lanes of a week row [rowHeight] dp high show in [scale], below a day-number line of
 * [dayLineHeight] (the layout of [WeekRow]).
 */
internal fun fitWeekRow(rowHeight: Dp, dayLineHeight: Dp, needed: Int, scale: CalendarScale, density: Density): LaneFit =
    fitLanes(rowHeight - RowContentPadding * 2 - dayLineHeight - LaneTopPadding, needed, scale, density)

/**
 * Renders a single lane: each event segment is placed against the shared [bounds] so it lines up
 * exactly with the day cells, inset by the cell padding on both ends.
 */
@Composable
private fun LaneRow(
    segments: List<EventSegment>,
    bounds: IntArray,
    density: Density,
    laneHeight: Dp,
    eventText: TextUnit
) {
    val cellPadPx = remember(density) { with(density) { CellPadding.toPx() }.roundToInt() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(laneHeight)
    ) {
        segments.forEach { segment ->
            // Always inset both ends by the cell padding so a bar sits inside its day cells; a
            // continuation is shown by the flat (square) corner, not by overhanging the grid edge.
            val leftPx = bounds[segment.startColumn] + cellPadPx
            val rightPx = bounds[segment.endColumn + 1] - cellPadPx
            val widthDp = with(density) { (rightPx - leftPx).coerceAtLeast(0).toDp() }

            EventBar(
                modifier = Modifier
                    .offset { IntOffset(leftPx, 0) }
                    .width(widthDp)
                    .fillMaxHeight(),
                segment = segment,
                eventText = eventText
            )
        }
    }
}

/**
 * A single continuous event bar. Corners are rounded only on the ends that represent the real start
 * or end of the event; edges that continue into an adjacent week stay flat (square) so the bar reads
 * as one object spanning multiple weeks. Horizontal position/size is supplied by the caller.
 */
@Composable
private fun EventBar(
    modifier: Modifier,
    segment: EventSegment,
    eventText: TextUnit
) {
    val startRadius = if (segment.continuesBefore) 0.dp else EventBarShapeRadius
    val endRadius = if (segment.continuesAfter) 0.dp else EventBarShapeRadius
    val shape = remember(startRadius, endRadius) {
        RoundedCornerShape(
            topStart = startRadius,
            bottomStart = startRadius,
            topEnd = endRadius,
            bottomEnd = endRadius
        )
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(segment.event.shapeColor),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            text = segment.event.name,
            color = segment.event.effectiveTextColor,
            fontSize = eventText,
            lineHeight = eventText,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Renders the "+N more" indicators for events that did not fit into the visible lanes, one per day
 * column so the count stays associated with the correct day (aligned to the shared [bounds]).
 */
@Composable
private fun OverflowRow(
    hiddenPerColumn: IntArray,
    bounds: IntArray,
    density: Density,
    laneHeight: Dp,
    overflowText: TextUnit,
    calendarStyle: CalendarStyle
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(laneHeight)
    ) {
        for (column in 0 until DaysPerWeek) {
            val count = hiddenPerColumn.getOrElse(column) { 0 }
            if (count > 0) {
                val leftPx = bounds[column]
                val widthDp = with(density) { (bounds[column + 1] - bounds[column]).toDp() }
                Box(
                    modifier = Modifier
                        .offset { IntOffset(leftPx, 0) }
                        .width(widthDp)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "+$count",
                        color = calendarStyle.dayItemTextColor,
                        fontSize = overflowText,
                        lineHeight = overflowText,
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                }
            }
        }
    }
}

/**
 * Determines the corner rounding position of a day cell based on its position in the month grid.
 */
internal fun dayCornerFor(row: Int, col: Int, lastRow: Int): DayCornerPosition = when (row) {
    0 -> when (col) {
        0 -> DayCornerPosition.TopLeft
        6 -> DayCornerPosition.TopRight
        else -> DayCornerPosition.Default
    }
    lastRow -> when (col) {
        0 -> DayCornerPosition.BottomLeft
        6 -> DayCornerPosition.BottomRight
        else -> DayCornerPosition.Default
    }
    else -> DayCornerPosition.Default
}
