package com.church.presenter.churchpresentermobile.composables.feedback

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Badge
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.church.presenter.churchpresentermobile.composables.defaults.MobileBadgeDefaults
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/** "99+" above 99: the badge stays narrow enough to sit on an icon. */
internal fun badgeText(count: Int): String =
    if (count > MobileBadgeDefaults.MAX_COUNT) "${MobileBadgeDefaults.MAX_COUNT}+" else count.toString()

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
            .border(MobileBadgeDefaults.Ring, colors.background, AppTheme.shapes.full)
            .padding(MobileBadgeDefaults.Ring)
            .height(MobileBadgeDefaults.Height)
            .defaultMinSize(minWidth = MobileBadgeDefaults.Height),
        containerColor = colors.dangerStrong,
        contentColor = colors.onDanger,
    ) {
        Text(
            text = badgeText(count),
            modifier = Modifier.padding(
                horizontal = MobileBadgeDefaults.SidePadding - MobileBadgeDefaults.MaterialPadding,
            ),
            style = AppTheme.typography.overlineSpacing00,
            maxLines = 1,
        )
    }
}
