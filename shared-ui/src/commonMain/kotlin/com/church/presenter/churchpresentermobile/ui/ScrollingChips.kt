package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_arrow_left
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_arrow_right
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.vectorResource

/** How much of the visible row one press of an arrow moves it by. */
private const val ARROW_SCROLL_FRACTION = 0.6f

/** The part of the fade that is fully clear, under the arrow. */
private const val CLEAR_FRACTION = 0.5f

/**
 * Chips on one line. Where some are out of sight the line fades out under an arrow, which scrolls to
 * them, so that a hidden choice is not mistaken for a missing one.
 *
 * @param gap the space between two chips.
 */
@Composable
fun ScrollingChips(
    modifier: Modifier = Modifier,
    gap: Dp = AppTheme.spacing.spacing06,
    chips: @Composable RowScope.() -> Unit,
) {
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    fun move(direction: Int) {
        scope.launch { scroll.animateScrollBy(direction * scroll.viewportSize * ARROW_SCROLL_FRACTION) }
    }
    Box(modifier) {
        Row(
            modifier = Modifier.fadeWhereScrollable(scroll).horizontalScroll(scroll),
            horizontalArrangement = Arrangement.spacedBy(gap),
            content = chips,
        )
        if (scroll.canScrollBackward) {
            MoreArrow(IconsRes.drawable.ic_keyboard_arrow_left, Modifier.align(Alignment.CenterStart)) { move(-1) }
        }
        if (scroll.canScrollForward) {
            MoreArrow(IconsRes.drawable.ic_keyboard_arrow_right, Modifier.align(Alignment.CenterEnd)) { move(1) }
        }
    }
}

/** Not announced: a screen reader reaches every chip, and scrolls the row itself. */
@Composable
private fun MoreArrow(icon: DrawableResource, modifier: Modifier, onClick: () -> Unit) {
    Icon(
        imageVector = vectorResource(icon),
        contentDescription = null,
        modifier = modifier
            .clearAndSetSemantics {}
            .clip(AppTheme.shapes.full)
            .clickable(onClick = onClick)
            .size(AppTheme.sizes.size24),
        tint = AppTheme.colors.text,
    )
}

/**
 * Clears each side of a sideways scrolling row that has more beyond it. Goes before
 * `horizontalScroll`, so the fade stays at the edge while the content moves.
 */
@Composable
private fun Modifier.fadeWhereScrollable(state: ScrollState): Modifier {
    val arrow = AppTheme.sizes.size24
    return graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        val ltr = layoutDirection == LayoutDirection.Ltr
        val width = arrow.toPx() * 2
        if (if (ltr) state.canScrollBackward else state.canScrollForward) fadeEdge(0f, width)
        if (if (ltr) state.canScrollForward else state.canScrollBackward) fadeEdge(size.width, size.width - width)
    }
}

/** Fades what is drawn from full at [inner] to nothing halfway to [edge], where the arrow is. */
private fun DrawScope.fadeEdge(edge: Float, inner: Float) {
    drawRect(
        Brush.horizontalGradient(
            0f to Color.Transparent,
            CLEAR_FRACTION to Color.Transparent,
            1f to Color.Black,
            startX = edge,
            endX = inner,
        ),
        blendMode = BlendMode.DstIn,
    )
}
