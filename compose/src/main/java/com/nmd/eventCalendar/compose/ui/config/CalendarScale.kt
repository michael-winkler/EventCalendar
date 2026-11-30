package com.nmd.eventCalendar.compose.ui.config

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Sizes of the month grid that follow the window: phones keep the compact sizes, tablets and unfolded
 * foldables (both window sides at least 600 dp) get larger text and event bars, so their big day
 * cells do not look empty and tiny-lettered.
 *
 * @property large Whether this is the large-screen scale.
 * @property textFactor Factor applied to [CalendarStyle.textUnit] and [CalendarStyle.monthNameTextUnit].
 * @property eventText Text size of an event bar.
 * @property overflowText Text size of the "+N" indicator.
 * @property minLaneHeight Minimum height of an event bar.
 * @property weekColumnWidth Width of the calendar-week column.
 */
@Immutable
internal data class CalendarScale(
    val large: Boolean,
    val textFactor: Float,
    val eventText: TextUnit,
    val overflowText: TextUnit,
    val minLaneHeight: Dp,
    val weekColumnWidth: Dp
)

/** Phones, portrait and landscape. */
internal val CompactCalendarScale = CalendarScale(
    large = false,
    textFactor = 1f,
    eventText = 10.sp,
    overflowText = 9.sp,
    minLaneHeight = 16.dp,
    weekColumnWidth = 40.dp
)

/** Tablets and unfolded foldables. */
internal val LargeCalendarScale = CalendarScale(
    large = true,
    textFactor = 1.15f,
    eventText = 12.sp,
    overflowText = 11.sp,
    minLaneHeight = 20.dp,
    weekColumnWidth = 48.dp
)

/** The scale of the window the calendar shows in (see [CalendarScale]). */
internal val LocalCalendarScale: ProvidableCompositionLocal<CalendarScale> =
    staticCompositionLocalOf { CompactCalendarScale }
