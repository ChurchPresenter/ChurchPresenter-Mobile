package com.church.presenter.churchpresentermobile.composables.feedback

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Badge
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.TextUnit
import com.church.presenter.churchpresentermobile.composables.defaults.BadgeDefaults
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/** "99+" above 99: the badge stays narrow enough to sit on an icon. */
internal fun badgeText(count: Int): String =
    if (count > BadgeDefaults.MAX_COUNT) "${BadgeDefaults.MAX_COUNT}+" else count.toString()

/**
 * A count on a floating button or a tab, from the Icon and floating buttons board: Material3's
 * [androidx.compose.material3.Badge], restyled.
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
    Badge(
        modifier = modifier
            .border(BadgeDefaults.Ring, colors.background, AppTheme.shapes.full)
            .padding(BadgeDefaults.Ring)
            .height(BadgeDefaults.Height)
            .defaultMinSize(minWidth = BadgeDefaults.Height),
        containerColor = colors.dangerStrong,
        contentColor = colors.onDanger,
    ) {
        Text(
            text = badgeText(count),
            modifier = Modifier.padding(horizontal = BadgeDefaults.SidePadding - BadgeDefaults.MaterialPadding),
            style = AppTheme.typography.overline.copy(letterSpacing = TextUnit.Unspecified),
            maxLines = 1,
        )
    }
}
