package com.church.presenter.churchpresentermobile.composables.feedback

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.TextUnit
import com.church.presenter.churchpresentermobile.composables.defaults.BadgeDefaults
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/** "99+" above 99: the badge stays narrow enough to sit on an icon. */
internal fun badgeText(count: Int): String =
    if (count > BadgeDefaults.MAX_COUNT) "${BadgeDefaults.MAX_COUNT}+" else count.toString()

/**
 * A count on a floating button or a tab, from the Icon and floating buttons board.
 *
 * 20dp tall pill with a ring in the page color, so it reads against whatever it overlaps.
 * Numbers only. Shows nothing for a [count] of 0 or less.
 *
 * @param count the number to show.
 * @param modifier applied to the badge; the caller positions it.
 */
@Composable
fun Badge(count: Int, modifier: Modifier = Modifier) {
    if (count <= 0) return
    val colors = AppTheme.colors
    val shape = AppTheme.shapes.full
    Box(
        modifier = modifier
            .border(BadgeDefaults.Ring, colors.background, shape)
            .padding(BadgeDefaults.Ring)
            .height(BadgeDefaults.Height)
            .defaultMinSize(minWidth = BadgeDefaults.Height)
            .background(colors.dangerStrong, shape)
            .padding(horizontal = BadgeDefaults.SidePadding),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = badgeText(count),
            style = AppTheme.typography.overline.copy(color = colors.onDanger, letterSpacing = TextUnit.Unspecified),
            maxLines = 1,
        )
    }
}
