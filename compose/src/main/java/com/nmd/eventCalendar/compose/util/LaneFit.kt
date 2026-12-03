package com.nmd.eventCalendar.compose.util

import kotlin.math.floor

/**
 * The lane height a week row draws its event bars with, in dp, whether the bars use the compact text
 * size instead of the window's scale, and how many lanes (the "+N" line included) fit the row.
 */
internal data class LaneFit(val laneHeight: Float, val compactText: Boolean, val lanes: Int = 0) {
    /** The bars shown of [needed] lanes: all of them, or all lines but the one for "+N". */
    fun bars(needed: Int): Int = if (lanes >= needed) needed else (lanes - 1).coerceAtLeast(0)
}

/**
 * Picks the lane height that shows the most event bars in a week row of [available] dp holding
 * [needed] lanes.
 *
 * The large scale of tablets and unfolded foldables wants taller bars, but a short row (a small
 * tablet in landscape) then had room for one lane only - and when a week needs more, that one row
 * goes to the "+N" indicator and not a single bar is left. So the row tries, in order, the
 * [preferred] height, the [compact] height of phones and the [tight] height that just holds the
 * compact text, and keeps the first that shows the most bars. When the tight height shows every
 * lane, it grows into the room that is left, up to [compact].
 *
 * @param spacing The gap between two lanes.
 */
internal fun fitLanes(
    available: Float,
    needed: Int,
    spacing: Float,
    preferred: Float,
    compact: Float,
    tight: Float
): LaneFit {
    fun fitting(height: Float): Int =
        floor((available + spacing) / (height + spacing)).toInt().coerceAtLeast(0)

    // A row that cannot show every lane keeps its last line for "+N".
    fun bars(height: Float): Int = fitting(height).let { if (it >= needed) needed else (it - 1).coerceAtLeast(0) }

    val candidates = listOf(
        LaneFit(preferred, compactText = false),
        LaneFit(compact, compactText = true),
        LaneFit(tight, compactText = true)
    )
    // The most bars; on a tie a height that still fits the "+N" line, then the earlier candidate.
    fun score(fit: LaneFit): Int = bars(fit.laneHeight) * 2 + if (fitting(fit.laneHeight) > 0) 1 else 0
    val best = candidates.maxOf(::score)
    val chosen = candidates.first { score(it) == best }
    if (chosen.laneHeight == tight && tight < compact && fitting(tight) >= needed && needed > 0) {
        val grown = (available + spacing) / needed - spacing
        return chosen.copy(laneHeight = grown.coerceIn(tight, compact), lanes = needed)
    }
    return chosen.copy(lanes = fitting(chosen.laneHeight))
}
