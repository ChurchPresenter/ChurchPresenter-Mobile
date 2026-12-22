package com.church.presenter.churchpresentermobile.ui.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.verticalScrollWithScrollbar

/** A TV is 540dp tall; a phone on its side is well under this. */
private val TvMinHeight = 480.dp

/**
 * How much room these pages have: a phone can be the screen too.
 *
 * @property compact a phone, either way up: smaller margins and type.
 * @property stacked too narrow for anything side by side.
 */
internal data class TvPageShape(val compact: Boolean, val stacked: Boolean)

internal fun tvPageShape(width: Dp, height: Dp): TvPageShape {
    val stacked = width < AppTheme.sizes.size600
    return TvPageShape(compact = stacked || height < TvMinHeight, stacked = stacked)
}

@Composable
internal fun currentTvPageShape(): TvPageShape {
    val size = LocalWindowInfo.current.containerSize
    return with(LocalDensity.current) { tvPageShape(size.width.toDp(), size.height.toDp()) }
}

/** A page's margins: wide on a TV; on a phone small, and clear of the system bars and the keyboard. */
@Composable
internal fun Modifier.tvPageMargins(shape: TvPageShape): Modifier =
    if (shape.compact) {
        safeDrawingPadding().padding(AppTheme.spacing.spacing24)
    } else {
        padding(AppTheme.spacing.spacing64)
    }

/** A page in one column, which scrolls with a visible thumb when it is taller than the screen. */
@Composable
internal fun TvScrollingPage(
    shape: TvPageShape,
    verticalArrangement: Arrangement.Vertical,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppTheme.colors.background)
            .verticalScrollWithScrollbar(rememberScrollState())
            .tvPageMargins(shape),
        verticalArrangement = verticalArrangement,
        horizontalAlignment = horizontalAlignment,
        content = content,
    )
}
