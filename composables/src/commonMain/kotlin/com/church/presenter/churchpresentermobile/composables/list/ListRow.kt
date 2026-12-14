package com.church.presenter.churchpresentermobile.composables.list

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.church.presenter.churchpresentermobile.composables.defaults.ListDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.animatedStateFill
import com.church.presenter.churchpresentermobile.composables.foundation.TintedIcon
import com.church.presenter.churchpresentermobile.composables.foundation.focusRing
import com.church.presenter.churchpresentermobile.composables.foundation.rememberControlState
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/** A row's minimum height: 56dp for one line, 72dp for two, 88dp when the supporting text wraps. */
internal fun listRowHeight(supporting: String?, threeLine: Boolean): Dp = when {
    supporting == null -> ListDefaults.OneLine
    threeLine -> ListDefaults.ThreeLine
    else -> ListDefaults.TwoLine
}

/**
 * The one list row, from the Lists and cards board: songs, settings, menus. A headline, an
 * optional supporting line, and optional leading and trailing parts.
 *
 * @param headline the row's main text.
 * @param onClick called when the row is tapped; null makes it inert.
 * @param modifier applied to the row.
 * @param interactionSource drives the hover, pressed and focus looks.
 * @param supporting a muted line under the headline.
 * @param leading the start part: [ListIconTile], a thumbnail or a checkbox.
 * @param trailing the end part: meta text, a chevron, a tag, a switch or an icon button.
 * @param selected the primary-container look, also used in multi-select.
 * @param live a 4dp live-red bar on the start edge: the item on screen now.
 * @param enabled whether it can be tapped.
 * @param threeLine lets the supporting text wrap to two lines, in an 88dp row.
 * @param onLongClick called on a long press, which starts multi-select.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ListRow(
    headline: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    supporting: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    selected: Boolean = false,
    live: Boolean = false,
    enabled: Boolean = true,
    threeLine: Boolean = false,
    onLongClick: (() -> Unit)? = null,
) {
    val colors = AppTheme.colors
    val state = rememberControlState(interactionSource, enabled)
    val base = if (selected) colors.accentTint else Color.Transparent
    val fill = animatedStateFill(base, colors.text, state)
    val tappable = onClick != null || onLongClick != null
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = listRowHeight(supporting, threeLine))
            .height(IntrinsicSize.Min)
            .background(fill)
            .focusRing(state, colors.focusRing, null, inside = true)
            .semantics { if (selected) this.selected = true }
            .then(
                if (tappable) {
                    Modifier.combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        enabled = enabled,
                        role = Role.Button,
                        onLongClick = onLongClick,
                        onClick = onClick ?: {},
                    )
                } else {
                    Modifier
                },
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .width(ListDefaults.LiveBar)
                .fillMaxHeight()
                .background(if (live) colors.live else Color.Transparent),
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(start = ListDefaults.Padding - ListDefaults.LiveBar, end = ListDefaults.Padding)
                .padding(vertical = ListDefaults.VerticalPadding),
            horizontalArrangement = Arrangement.spacedBy(ListDefaults.Gap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leading?.invoke()
            Column(Modifier.weight(1f)) {
                BasicText(
                    text = headline,
                    style = AppTheme.typography.bodyLarge.copy(
                        color = if (enabled) colors.text else colors.onDisabled,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                supporting?.let {
                    BasicText(
                        text = it,
                        style = AppTheme.typography.caption.copy(
                            color = if (enabled) colors.muted else colors.onDisabled,
                        ),
                        maxLines = if (threeLine) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            trailing?.invoke()
        }
    }
}

/**
 * A row's 40dp leading icon tile, from the Lists and cards board.
 *
 * @param icon the 20dp icon.
 * @param modifier applied to the tile.
 * @param enabled dims the icon when false.
 */
@Composable
fun ListIconTile(icon: ImageVector, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val colors = AppTheme.colors
    Box(
        modifier.size(ListDefaults.IconTile).background(colors.inputBg, AppTheme.shapes.radius12),
        contentAlignment = Alignment.Center,
    ) {
        TintedIcon(
            rememberVectorPainter(icon),
            if (enabled) colors.secondary else colors.onDisabled,
            Modifier.size(ListDefaults.IconSize),
        )
    }
}
