package com.church.presenter.churchpresentermobile.ui.bibles

import androidx.compose.foundation.border
import com.church.presenter.churchpresentermobile.composables.surface.HorizontalDivider
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.church.presenter.churchpresentermobile.bibleimport.catalog.Testament
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors

/** The small caps overline the design uses above every group: "ON THIS DEVICE", "1 · SOURCE FILE". */
@Composable
internal fun Overline(text: String, modifier: Modifier = Modifier, color: Color = LocalAppColors.current.muted) {
    Text(
        text = text.uppercase(),
        color = color,
        style = AppTheme.typography.overline,
        modifier = modifier,
    )
}

/** A card: faint fill, hairline, 14 radius — every grouped block in the design. */
@Composable
internal fun BiblesCard(
    modifier: Modifier = Modifier,
    fill: Color = LocalAppColors.current.bibleCardFill,
    edge: Color = LocalAppColors.current.bibleCardEdge,
    radius: Dp = AppTheme.radius.radius16,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    Box(modifier = modifier.clip(shape).background(fill).border(1.dp, edge, shape)) { content() }
}

/** "Books ....... 66" — the label/value rows of the ready sheet and the convert screen. */
@Composable
internal fun FactRows(rows: List<Pair<String, @Composable RowScope.() -> Unit>>, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    BiblesCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing04)) {
            rows.forEachIndexed { index, (label, value) ->
                if (index > 0) HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = AppTheme.spacing.spacing12),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(label, color = colors.muted, style = AppTheme.typography.caption)
                    Row(verticalAlignment = Alignment.CenterVertically) { value() }
                }
            }
        }
    }
}

/** The value half of a [FactRows] row, as plain semibold text. */
@Composable
internal fun FactValue(text: String) {
    Text(
        text = text,
        color = LocalAppColors.current.text,
        style = AppTheme.typography.labelMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(start = AppTheme.spacing.spacing16),
    )
}

/** The testament mark in a 36×36 tile, as each catalogue row leads with. */
@Composable
internal fun TestamentTile(testament: Testament, size: Dp = 36.dp) {
    val colors = LocalAppColors.current
    Box(
        modifier = Modifier
            .size(size)
            .clip(AppTheme.shapes.radius12)
            .background(colors.bibleTileFill),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = testament.label,
            color = colors.testamentColor(testament),
            style = AppTheme.typography.caption,
        )
    }
}

/** A narrow vertical gap, for the few places a spacedBy would not read. */
@Composable
internal fun Gap(height: Dp) = Box(Modifier.width(1.dp).height(height))

/** In a pair of buttons the primary one is the wider — design 3c's `flex: 1.3` against `1`. */
internal const val PRIMARY_WEIGHT = 1.3f
