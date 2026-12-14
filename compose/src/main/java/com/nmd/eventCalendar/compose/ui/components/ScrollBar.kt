package com.nmd.eventCalendar.compose.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/**
 * A scroll bar at the trailing edge while [state] scrolls (mouse wheel, trackpad, a finger or the
 * keys), fading out shortly after it stops, as Android's large-screen quality guidelines ask. Put it
 * on the scrolling container *before* the scroll modifier, so it is drawn over the visible part and
 * not scrolled away. The thumb is a dark pill with a light core, visible on light and dark calendars.
 */
internal fun Modifier.scrollBar(state: ScrollableState): Modifier = this then ScrollBarElement(state)

/** How long the bar stays after the scrolling stops, in milliseconds. */
private val lingerDuration = 800.milliseconds
private const val FadeMillis = 300

private val BarWidth = 6.dp
private val CoreWidth = 2.dp
private val BarEdge = 2.dp

/** The thumb is never shorter than this, so a long content still shows a usable bar. */
private val BarMinLength = 32.dp

private class ScrollBarElement(private val state: ScrollableState) :
    ModifierNodeElement<ScrollBarNode>() {
    override fun create() = ScrollBarNode(state)
    override fun update(node: ScrollBarNode) = node.update(state)
    override fun InspectorInfo.inspectableProperties() {
        name = "scrollBar"
    }

    override fun equals(other: Any?) = other is ScrollBarElement && other.state === state
    override fun hashCode() = state.hashCode()
}

private class ScrollBarNode(private var state: ScrollableState) : Modifier.Node(), DrawModifierNode {
    private val alpha = Animatable(0f)
    private var watch: Job? = null

    fun update(state: ScrollableState) {
        if (this.state === state) return
        this.state = state
        if (isAttached) follow()
    }

    override fun onAttach() = follow()

    /** Shows the bar while [state] scrolls and fades it out after. */
    private fun follow() {
        watch?.cancel()
        watch = coroutineScope.launch {
            snapshotFlow { state.isScrollInProgress }.collectLatest { scrolling ->
                if (scrolling) {
                    alpha.snapTo(1f)
                } else {
                    delay(lingerDuration)
                    alpha.animateTo(0f, tween(FadeMillis))
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        val shown = alpha.value
        if (shown <= 0f) return
        val bar = state.scrollIndicatorState ?: return
        val viewport = bar.viewportSize.toFloat()
        val content = bar.contentSize.toFloat()
        if (content <= viewport || viewport <= 0f) return
        val length = maxOf(BarMinLength.toPx(), viewport * viewport / content).coerceAtMost(size.height)
        val top = (size.height - length) * (bar.scrollOffset / (content - viewport)).coerceIn(0f, 1f)
        val width = BarWidth.toPx()
        val left = if (layoutDirection == LayoutDirection.Rtl) BarEdge.toPx()
        else size.width - BarEdge.toPx() - width
        drawRoundRect(
            Color.Black, Offset(left, top), Size(width, length), CornerRadius(width / 2),
            alpha = shown * .6f
        )
        val core = CoreWidth.toPx()
        val inset = (width - core) / 2
        drawRoundRect(
            Color.White, Offset(left + inset, top + inset), Size(core, length - inset * 2),
            CornerRadius(core / 2), alpha = shown
        )
    }
}
