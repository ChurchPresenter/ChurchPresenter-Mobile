package com.church.presenter.churchpresentermobile.composables.surface

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.defaults.MobileDividerDefaults
import com.church.presenter.churchpresentermobile.composables.model.DividerInset
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import androidx.compose.material3.HorizontalDivider as MaterialHorizontalDivider
import androidx.compose.material3.VerticalDivider as MaterialVerticalDivider

/** The start and end inset for [inset], from the Divider board. */
internal fun dividerPadding(inset: DividerInset): Pair<Dp, Dp> = when (inset) {
    DividerInset.None -> 0.dp to 0.dp
    DividerInset.Start -> MobileDividerDefaults.Inset to 0.dp
    DividerInset.Leading -> MobileDividerDefaults.LeadingInset to 0.dp
    DividerInset.Middle -> MobileDividerDefaults.Inset to MobileDividerDefaults.Inset
}

/**
 * A 1dp hairline across, from the Divider board (Material3's divider). Prefer spacing and grouped cards; a
 * divider goes only where rows meet, and never after a group's last row.
 *
 * @param modifier applied to the line.
 * @param inset where it starts and ends.
 */
@Composable
fun HorizontalDivider(modifier: Modifier = Modifier, inset: DividerInset = DividerInset.None) {
    val (start, end) = dividerPadding(inset)
    MaterialHorizontalDivider(modifier.padding(start = start, end = end), 1.dp, AppTheme.colors.border)
}

/**
 * A 1dp hairline down, from the Divider board (Material3's divider): 24dp tall between groups of icon buttons,
 * or the full height between docked panes on a tablet.
 *
 * @param modifier applied to the line.
 * @param fullHeight runs the whole height, as a dock divider.
 */
@Composable
fun VerticalDivider(modifier: Modifier = Modifier, fullHeight: Boolean = false) {
    MaterialVerticalDivider(
        modifier.then(
            if (fullHeight) {
                Modifier.fillMaxHeight()
            } else {
                Modifier
                    .padding(horizontal = MobileDividerDefaults.VerticalMargin)
                    .height(MobileDividerDefaults.VerticalHeight)
            },
        ),
        1.dp,
        AppTheme.colors.border,
    )
}

/**
 * An 8dp band of the page color with hairlines above and below, from the Divider board:
 * between groups inside one long card.
 *
 * @param modifier applied to the band.
 */
@Composable
fun SectionGap(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        HorizontalDivider()
        Box(Modifier.fillMaxWidth().height(MobileDividerDefaults.SectionGap).background(AppTheme.colors.background))
        HorizontalDivider()
    }
}
