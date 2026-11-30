package com.nmd.eventCalendar.compose.ui.input

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import com.nmd.eventCalendar.compose.ui.controller.CalendarController
import kotlin.math.abs

/**
 * A month-level action of the hardware keyboard. Moving between days needs no handling of its own:
 * every day cell is focusable, and Compose moves the focus with the arrow keys and Tab.
 */
internal enum class CalendarKey {
    /** Page Up: the month before. */
    PREVIOUS_MONTH,

    /** Page Down: the month after. */
    NEXT_MONTH,

    /** Home: back to the current month. */
    TODAY
}

/**
 * The [CalendarKey] for [key] pressed without Ctrl, Alt or Meta, or null for any other key (left to
 * the focus system and the host app).
 */
internal fun calendarKeyOf(key: Key, withModifier: Boolean): CalendarKey? = when {
    withModifier -> null
    key == Key.PageUp -> CalendarKey.PREVIOUS_MONTH
    key == Key.PageDown -> CalendarKey.NEXT_MONTH
    key == Key.MoveHome -> CalendarKey.TODAY
    else -> null
}

/**
 * Changes the month with Page Up / Page Down and returns to the current one with Home while the focus
 * is anywhere inside the calendar (e.g. on a day cell after Tab).
 *
 * @param controller The controller that pages the month grid.
 */
internal fun Modifier.calendarKeys(controller: CalendarController): Modifier =
    onPreviewKeyEvent { event ->
        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        val withModifier = event.isCtrlPressed || event.isAltPressed || event.isMetaPressed
        when (calendarKeyOf(event.key, withModifier)) {
            CalendarKey.PREVIOUS_MONTH -> controller.goToPreviousMonth()
            CalendarKey.NEXT_MONTH -> controller.goToNextMonth()
            CalendarKey.TODAY -> controller.jumpToCurrentMonth()
            null -> return@onPreviewKeyEvent false
        }
        true
    }

/**
 * The month step a mouse wheel turn asks for: -1 (wheel up, the month before), +1 (wheel down, the
 * month after) or 0. Only a mainly vertical turn counts (a horizontal one is the pager's own swipe),
 * and none while [scrollsVertically] (then the wheel scrolls the weeks).
 */
internal fun monthStepForWheel(dx: Float, dy: Float, scrollsVertically: Boolean): Int = when {
    scrollsVertically || abs(dy) <= abs(dx) || dy == 0f -> 0
    dy < 0f -> -1
    else -> 1
}

/**
 * Pages the month grid with the mouse wheel: one month per notch, as Page Up / Page Down. A turn that
 * arrives while the pager still moves is dropped, so a trackpad's stream of small deltas changes the
 * month once, not many times.
 *
 * @param controller The controller that pages the month grid.
 * @param scrollsVertically Whether the grid itself scrolls vertically (phone landscape); then the
 * wheel is left to that scroll.
 */
internal fun Modifier.monthWheel(controller: CalendarController, scrollsVertically: Boolean): Modifier =
    pointerInput(controller, scrollsVertically) {
        awaitPointerEventScope {
            while (true) {
                // Before the pager: its own scroll handling would otherwise take the vertical turn.
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.type != PointerEventType.Scroll) continue
                val change = event.changes.firstOrNull() ?: continue
                if (change.isConsumed) continue
                val step = monthStepForWheel(change.scrollDelta.x, change.scrollDelta.y, scrollsVertically)
                if (step == 0) continue
                change.consume()
                if (controller.pagerState.isScrollInProgress) continue
                if (step < 0) controller.goToPreviousMonth() else controller.goToNextMonth()
            }
        }
    }

/** The hand pointer over something clickable (a day, an event), as on the web and the desktop. */
internal fun Modifier.handPointer(): Modifier = pointerHoverIcon(PointerIcon.Hand)
