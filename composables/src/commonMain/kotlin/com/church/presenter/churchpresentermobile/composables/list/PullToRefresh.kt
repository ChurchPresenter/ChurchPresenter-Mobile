package com.church.presenter.churchpresentermobile.composables.list

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import com.church.presenter.churchpresentermobile.composables.defaults.CircularProgressDefaults
import com.church.presenter.churchpresentermobile.composables.defaults.PullToRefreshDefaults
import com.church.presenter.churchpresentermobile.composables.defaults.SpinnerDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.EaseOut
import com.church.presenter.churchpresentermobile.composables.foundation.Spinner
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/** How far the list has been pulled after a finger moved [delta] px down from [pulled]: half, for resistance. */
internal fun pulledBy(pulled: Float, delta: Float): Float =
    (pulled + delta * PullToRefreshDefaults.RESISTANCE).coerceAtLeast(0f)

/** How much of the arc a pull of [pulled] px fills, toward [threshold] px. */
internal fun pullFraction(pulled: Float, threshold: Float): Float =
    if (threshold <= 0f) 0f else (pulled / threshold).coerceIn(0f, 1f) * PullToRefreshDefaults.ARC_AT_THRESHOLD

/**
 * Refreshing a list synced from the computer, from the Pull to refresh board: pull the list
 * down past 80dp and let go. The 40dp indicator follows the finger, its arc filling, then
 * spins 16dp under the top while [refreshing], with the content moved down 56dp.
 * Built on foundation, not Material's PullToRefreshBox.
 *
 * Not for forms.
 *
 * @param refreshing whether a refresh is running.
 * @param onRefresh called when a pull past the threshold is let go.
 * @param modifier applied to the container.
 * @param contentDescription what a screen reader says for the indicator while refreshing.
 * @param content the scrollable list.
 */
@Composable
fun PullToRefresh(
    refreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    val threshold = with(density) { PullToRefreshDefaults.Threshold.toPx() }
    val rest = with(density) { PullToRefreshDefaults.RefreshingOffset.toPx() }
    var pulled by remember { mutableFloatStateOf(0f) }
    val busy by rememberUpdatedState(refreshing)
    val refresh by rememberUpdatedState(onRefresh)
    LaunchedEffect(refreshing) { if (!refreshing) pulled = 0f }
    val connection = remember(threshold) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // Pushing back up takes the pull away before the list scrolls.
                if (busy || available.y >= 0f || pulled <= 0f) return Offset.Zero
                val before = pulled
                pulled = (pulled + available.y).coerceAtLeast(0f)
                return Offset(0f, pulled - before)
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (busy || available.y <= 0f || source != NestedScrollSource.UserInput) return Offset.Zero
                pulled = pulledBy(pulled, available.y)
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (!busy && pulled >= threshold) refresh() else if (!busy) pulled = 0f
                return Velocity.Zero
            }
        }
    }
    val target = when {
        refreshing -> rest
        else -> pulled
    }
    val shown by animateFloatAsState(target, tween(PullToRefreshDefaults.SETTLE_MILLIS, easing = EaseOut))
    val shift = with(density) { if (refreshing) PullToRefreshDefaults.ContentShift.toPx() else 0f }
    val contentShift by animateFloatAsState(shift, tween(PullToRefreshDefaults.SETTLE_MILLIS, easing = EaseOut))
    Box(modifier.nestedScroll(connection)) {
        Box(Modifier.fillMaxSize().graphicsLayer { translationY = contentShift }, content = content)
        if (refreshing || shown > 0f) {
            Indicator(
                refreshing = refreshing,
                fraction = pullFraction(pulled, threshold),
                description = contentDescription,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .graphicsLayer { translationY = shown - size.height },
            )
        }
    }
}

@Composable
private fun Indicator(refreshing: Boolean, fraction: Float, description: String?, modifier: Modifier) {
    val colors = AppTheme.colors
    val shape = AppTheme.shapes.full
    Box(
        modifier
            .size(PullToRefreshDefaults.Indicator)
            .shadow(AppTheme.elevation.level2, shape)
            .background(colors.surface, shape)
            .border(PullToRefreshDefaults.Hairline, colors.border, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (refreshing) {
            Spinner(
                color = colors.accent,
                diameter = CircularProgressDefaults.Inline,
                description = description,
                stroke = CircularProgressDefaults.InlineStroke,
            )
        } else {
            val accent = colors.accent
            Canvas(Modifier.size(CircularProgressDefaults.Inline)) {
                val width = CircularProgressDefaults.InlineStroke.toPx()
                drawArc(
                    color = accent,
                    startAngle = CircularProgressDefaults.TWELVE_O_CLOCK,
                    sweepAngle = SpinnerDefaults.FULL_TURN * fraction,
                    useCenter = false,
                    topLeft = Offset(width / 2, width / 2),
                    size = Size(size.width - width, size.height - width),
                    style = Stroke(width, cap = StrokeCap.Round),
                )
            }
        }
    }
}
