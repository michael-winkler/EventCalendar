package com.nmd.eventCalendar.compose.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlin.math.roundToInt

/**
 * The fold of a half-opened foldable: horizontal when it lies like a laptop (tabletop posture),
 * vertical when it is held like a book.
 *
 * @property vertical Whether the hinge runs top to bottom (book posture).
 * @property start Where the hinge begins, in window pixels (from the top, or from the left when
 * [vertical]).
 * @property end Where it ends (equal to [start] on a seamless fold).
 */
@Immutable
internal data class CalendarHinge(val vertical: Boolean, val start: Float, val end: Float)

/** The hinge of the half-opened foldable the calendar shows on; null on every other device or posture. */
internal val LocalCalendarHinge: ProvidableCompositionLocal<CalendarHinge?> = compositionLocalOf { null }

/** The activity behind [this] context, unwrapping wrappers; null outside an activity. */
private fun Context.findActivity(): Activity? {
    var context: Context? = this
    while (context is ContextWrapper) {
        if (context is Activity) return context
        context = context.baseContext
    }
    return null
}

/**
 * Follows the window's fold and returns it while the device is half open (tabletop or book posture);
 * null otherwise, and outside an activity (previews, tests).
 */
@Composable
internal fun rememberCalendarHinge(): CalendarHinge? {
    val activity = LocalContext.current.findActivity()
    val hinge = remember(activity) {
        if (activity == null) flowOf(null)
        else WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity).map { info ->
            info.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull {
                it.state == FoldingFeature.State.HALF_OPENED
            }?.let {
                val vertical = it.orientation == FoldingFeature.Orientation.VERTICAL
                if (vertical) CalendarHinge(true, it.bounds.left.toFloat(), it.bounds.right.toFloat())
                else CalendarHinge(false, it.bounds.top.toFloat(), it.bounds.bottom.toFloat())
            }
        }
    }
    return hinge.collectAsStateWithLifecycle(null).value
}

/**
 * How a month grid of [rows] week rows breaks at a tabletop (horizontal) hinge: the number of rows above the fold,
 * or null when the hinge misses the grid or one side could not hold a row of [minRowPx] (then the grid
 * keeps its usual layout).
 *
 * @param gridTop The grid's top edge in window pixels.
 * @param gridHeight The grid's height in pixels.
 */
internal fun rowsAboveHinge(
    hinge: CalendarHinge?,
    gridTop: Float,
    gridHeight: Float,
    rows: Int,
    minRowPx: Float
): Int? {
    if (hinge == null || hinge.vertical || rows < 2 || gridHeight <= 0f) return null
    val above = hinge.start - gridTop
    val below = gridTop + gridHeight - hinge.end
    if (above <= 0f || below <= 0f) return null
    // Split the rows in proportion to the room on each side, at least one on each.
    val count = (rows * above / (above + below)).roundToInt().coerceIn(1, rows - 1)
    if (above / count < minRowPx || below / (rows - count) < minRowPx) return null
    return count
}

/**
 * Integer pixel boundaries of the 7 day columns of a row [totalWidthPx] wide whose left edge lies at
 * [rowLeft] (window pixels): `[x0, x1, ... x7]`, x0 = 0 and x7 = the full width. Evenly spaced, but
 * on a foldable held like a book (vertical hinge through the row) the boundary nearest the fold moves
 * onto it, so no day lies across the crease; the columns on each side then share their side evenly.
 * The fold is ignored when a column would get narrower than [minColumnPx].
 */
internal fun dayColumnBounds(
    totalWidthPx: Float,
    hinge: CalendarHinge?,
    rowLeft: Float,
    minColumnPx: Float
): IntArray {
    val even = IntArray(DayColumns + 1) { i -> (i * totalWidthPx / DayColumns).roundToInt() }
    if (hinge == null || !hinge.vertical || totalWidthPx <= 0f) return even
    val fold = (hinge.start + hinge.end) / 2f - rowLeft
    if (fold <= 0f || fold >= totalWidthPx) return even
    val left = (DayColumns * fold / totalWidthPx).roundToInt().coerceIn(1, DayColumns - 1)
    val right = DayColumns - left
    if (fold / left < minColumnPx || (totalWidthPx - fold) / right < minColumnPx) return even
    return IntArray(DayColumns + 1) { i ->
        if (i <= left) (i * fold / left).roundToInt()
        else (fold + (i - left) * (totalWidthPx - fold) / right).roundToInt()
    }
}

private const val DayColumns = 7
