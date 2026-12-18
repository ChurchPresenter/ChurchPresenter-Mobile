package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import kotlin.math.max

/**
 * Draws a thin vertical scroll-thumb on the trailing edge of a [LazyColumn] —
 * the right in a left-to-right layout, the left in a right-to-left one.
 * Uses [drawWithContent] so no extra Box wrapper is needed.
 * Works on all targets (Android, iOS, Web).
 */
fun Modifier.verticalScrollbar(
    state: LazyListState,
    width: Dp = 4.dp,
    minThumbHeight: Dp = 32.dp,
): Modifier = composed {
    val thumbColor = AppTheme.colors.text.copy(alpha = 0.25f)
    val needsScrollbar by remember(state) {
        derivedStateOf {
            state.layoutInfo.totalItemsCount > state.layoutInfo.visibleItemsInfo.size
        }
    }
    drawWithContent {
        drawContent()
        if (!needsScrollbar) return@drawWithContent
        val info = state.layoutInfo
        val thumb = lazyListThumb(
            viewportHeight = info.viewportSize.height.toFloat(),
            scroll = LazyScroll(info.totalItemsCount, state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset),
            visibleItemSizes = info.visibleItemsInfo.map { it.size },
            minThumbHeight = minThumbHeight.toPx(),
        ) ?: return@drawWithContent
        // Trailing edge, not "the right": in a right-to-left locale the
        // content's own edge is on the left, and a thumb pinned to the right
        // sits over the text instead of beside it.
        drawThumb(thumb, width.toPx(), thumbColor)
    }
}

/**
 * Draws a thin vertical scroll-thumb on the trailing edge of a [LazyVerticalGrid].
 * Works on all targets (Android, iOS, Web).
 */
fun Modifier.verticalScrollbar(
    state: LazyGridState,
    width: Dp = 4.dp,
    minThumbHeight: Dp = 32.dp,
): Modifier = composed {
    val thumbColor = AppTheme.colors.text.copy(alpha = 0.25f)
    val needsScrollbar by remember(state) {
        derivedStateOf {
            state.layoutInfo.totalItemsCount > state.layoutInfo.visibleItemsInfo.size
        }
    }
    drawWithContent {
        drawContent()
        if (!needsScrollbar) return@drawWithContent
        val info = state.layoutInfo
        val thumb = lazyGridThumb(
            viewportHeight = info.viewportSize.height.toFloat(),
            scroll = LazyScroll(info.totalItemsCount, state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset),
            visibleRows = info.visibleItemsInfo.map { it.row },
            visibleHeights = info.visibleItemsInfo.map { it.size.height },
            minThumbHeight = minThumbHeight.toPx(),
        ) ?: return@drawWithContent
        drawThumb(thumb, width.toPx(), thumbColor)
    }
}

/**
 * Draws a thin vertical scroll-thumb on the trailing edge of a plain
 * `verticalScroll` column — a form, a status screen, anything that is a
 * `Column` rather than a lazy list.
 *
 * Put it **before** `verticalScroll` in the chain: this modifier draws over
 * the node it is on, and after `verticalScroll` that node is the whole
 * content, so the thumb would scroll away with it instead of staying in the
 * viewport. Nothing is drawn while the content fits.
 */
fun Modifier.verticalScrollbar(
    state: ScrollState,
    width: Dp = 4.dp,
    minThumbHeight: Dp = 32.dp,
): Modifier = composed {
    val thumbColor = AppTheme.colors.text.copy(alpha = 0.25f)
    drawWithContent {
        drawContent()
        val thumb = scrollThumb(
            viewportHeight = size.height,
            maxScroll = state.maxValue.toFloat(),
            scrollOffset = state.value.toFloat(),
            minThumbHeight = minThumbHeight.toPx(),
        ) ?: return@drawWithContent
        drawThumb(thumb, width.toPx(), thumbColor)
    }
}

/**
 * Makes a column scroll vertically **and** shows the thumb while it overflows —
 * the pair every dialog or sheet body that can run past the screen wants.
 *
 * Exists so the order cannot be got wrong: the scrollbar has to come before
 * `verticalScroll` (see [verticalScrollbar]), and a caller writing them out by
 * hand is one swap away from a thumb that scrolls off with the content.
 */
fun Modifier.verticalScrollWithScrollbar(state: ScrollState): Modifier =
    verticalScrollbar(state).verticalScroll(state)

/** Where a scroll thumb is drawn, in pixels from the top of the viewport. */
internal data class ScrollThumb(val top: Float, val height: Float)

/**
 * The thumb for a plain scrolling column, or `null` when there is nothing to
 * scroll and so nothing to draw.
 *
 * The thumb's share of the viewport is the viewport's share of the content
 * (never less than [minThumbHeight], so it stays grabbable by eye on a very
 * long body), and it travels the rest of the viewport in proportion to how far
 * the content has scrolled. Plain numbers in, plain numbers out, so it is
 * checkable without a Skia surface.
 */
internal fun scrollThumb(
    viewportHeight: Float,
    maxScroll: Float,
    scrollOffset: Float,
    minThumbHeight: Float,
): ScrollThumb? {
    if (maxScroll <= 0f || viewportHeight <= 0f) return null
    val contentHeight = viewportHeight + maxScroll
    val height = max(viewportHeight * (viewportHeight / contentHeight), minThumbHeight)
        .coerceAtMost(viewportHeight)
    val top = (scrollOffset / maxScroll).coerceIn(0f, 1f) * (viewportHeight - height)
    return ScrollThumb(top = top, height = height)
}

/**
 * Where a lazy list or grid is scrolled to: how many items it has, the first one
 * on screen, and how far that one has scrolled off the top, in pixels.
 */
internal data class LazyScroll(val totalItems: Int, val firstIndex: Int, val firstOffset: Int)

/**
 * The thumb for a lazy list, or `null` before it has a laid-out viewport or any
 * visible item.
 *
 * The thumb's share of the viewport is the visible items' share of all of them,
 * and its travel is how far the first visible item is through the items that can
 * scroll past, measured in average item heights.
 */
internal fun lazyListThumb(
    viewportHeight: Float,
    scroll: LazyScroll,
    visibleItemSizes: List<Int>,
    minThumbHeight: Float,
): ScrollThumb? {
    if (viewportHeight == 0f || visibleItemSizes.isEmpty()) return null
    val total = scroll.totalItems.toFloat()
    val visibleCount = visibleItemSizes.size.toFloat()
    val avgItemHeight = visibleItemSizes.average().toFloat().coerceAtLeast(1f)
    val height = max(viewportHeight * (visibleCount / total).coerceIn(0f, 1f), minThumbHeight)
    val progress = (
        (scroll.firstIndex + scroll.firstOffset / avgItemHeight) /
            (total - visibleCount).coerceAtLeast(1f)
        ).coerceIn(0f, 1f)
    return ScrollThumb(top = progress * (viewportHeight - height), height = height)
}

/**
 * The thumb for a lazy grid, or `null` before it has a laid-out viewport or any
 * visible item.
 *
 * Works in rows: the columns are the items sharing the first visible item's row,
 * and a row is as tall as that first item. [visibleRows] and [visibleHeights] are
 * the row and height of each visible item, in order.
 */
internal fun lazyGridThumb(
    viewportHeight: Float,
    scroll: LazyScroll,
    visibleRows: List<Int>,
    visibleHeights: List<Int>,
    minThumbHeight: Float,
): ScrollThumb? {
    if (viewportHeight == 0f || visibleRows.isEmpty()) return null
    val firstRow = visibleRows.first()
    val columns = visibleRows.count { it == firstRow }.toFloat().coerceAtLeast(1f)
    val rowHeight = visibleHeights.first().toFloat().coerceAtLeast(1f)
    val totalRows = (scroll.totalItems / columns).coerceAtLeast(1f)
    val visibleRowCount = (viewportHeight / rowHeight).coerceAtLeast(1f)
    val height = max(viewportHeight * (visibleRowCount / totalRows).coerceIn(0f, 1f), minThumbHeight)
    val progress = (
        (scroll.firstIndex / columns + scroll.firstOffset / rowHeight) /
            (totalRows - visibleRowCount).coerceAtLeast(1f)
        ).coerceIn(0f, 1f)
    return ScrollThumb(top = progress * (viewportHeight - height), height = height)
}

/** Draws [thumb] as a rounded bar [thumbWidth] wide on the trailing edge. */
private fun DrawScope.drawThumb(thumb: ScrollThumb, thumbWidth: Float, color: Color) {
    drawRoundRect(
        color = color,
        topLeft = Offset(thumbX(layoutDirection, size.width, thumbWidth), thumb.top),
        size = Size(thumbWidth, thumb.height),
        cornerRadius = CornerRadius(thumbWidth / 2),
    )
}

/**
 * Where the scroll thumb sits across the width.
 *
 * A plain function over plain numbers, so the one thing that can be wrong —
 * which edge it lands on — is checkable without a Skia surface.
 */
internal fun thumbX(direction: LayoutDirection, totalWidth: Float, thumbWidth: Float): Float =
    if (direction == LayoutDirection.Rtl) 0f else totalWidth - thumbWidth
