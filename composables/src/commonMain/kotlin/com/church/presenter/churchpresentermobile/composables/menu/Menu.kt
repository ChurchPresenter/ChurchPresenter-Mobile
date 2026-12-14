package com.church.presenter.churchpresentermobile.composables.menu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MenuItemColors
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import com.church.presenter.churchpresentermobile.composables.defaults.MobileMenuDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.WithRipple
import com.church.presenter.churchpresentermobile.composables.foundation.rememberFocusRing
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_check
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import org.jetbrains.compose.resources.vectorResource

/**
 * A menu that opens from what it is placed next to, from the Dropdown menu board: Material3's
 * [DropdownMenu] as a card with radius 12, 6dp padding and a Level 3 shadow; 200–320dp wide,
 * 5.5 rows tall then it scrolls. Place it in the same parent as its anchor.
 *
 * Over eight options, or when it needs search, use a bottom sheet instead.
 *
 * @param expanded whether it is open.
 * @param onDismiss called when a tap outside or back closes it.
 * @param modifier applied to the menu card.
 * @param minWidth the narrowest it gets: the anchoring field's width, for a dropdown.
 * @param content [MenuItem], [MenuHeader] and [MenuDivider] lines.
 */
@Composable
fun Menu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    minWidth: Dp = MobileMenuDefaults.MinWidth,
    content: @Composable ColumnScope.() -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = modifier
            .widthIn(
                min = minWidth.coerceIn(MobileMenuDefaults.MinWidth, MobileMenuDefaults.MaxWidth),
                max = MobileMenuDefaults.MaxWidth,
            )
            .heightIn(max = MobileMenuDefaults.MaxHeight),
        properties = PopupProperties(focusable = true),
        shape = AppTheme.shapes.radius12,
        containerColor = AppTheme.colors.surface,
        tonalElevation = 0.dp,
        shadowElevation = AppTheme.elevation.level3,
        border = menuEdge(),
    ) {
        MenuColumn(content)
    }
}

/** The board's hairline round a menu card: the dark-mode elevation hairline, else the border. */
@Composable
internal fun menuEdge(): BorderStroke =
    BorderStroke(MobileMenuDefaults.Hairline, AppTheme.elevation.hairline ?: AppTheme.colors.border)

/** A menu's lines, inset 6dp and 2dp apart. */
@Composable
internal fun MenuColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.padding(horizontal = MobileMenuDefaults.Padding),
        verticalArrangement = Arrangement.spacedBy(MobileMenuDefaults.ItemGap),
        content = content,
    )
}

/**
 * One line of a [Menu], Material3's [DropdownMenuItem] restyled: 48dp, with an optional 20dp
 * icon; a check at the end when it is the [selected] one of a single-choice menu.
 *
 * @param text the line's text.
 * @param onClick called when it is picked.
 * @param modifier applied to the line.
 * @param icon a 20dp icon before the text.
 * @param selected marks the current choice: SemiBold, with a check.
 * @param danger draws it in the danger color; put it last, after a [MenuDivider].
 * @param enabled whether it can be picked.
 * @param interactionSource drives the ripple and the focus ring.
 */
@Composable
fun MenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    selected: Boolean = false,
    danger: Boolean = false,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val colors = AppTheme.colors
    val ink = if (danger) colors.danger else colors.text
    val shape = AppTheme.shapes.radius08
    WithRipple(colors.text) {
        DropdownMenuItem(
            text = {
                Text(
                    text = text,
                    style = if (selected) AppTheme.typography.labelLarge else AppTheme.typography.labelLargeRegular,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            onClick = onClick,
            modifier = modifier
                .fillMaxWidth()
                .height(MobileMenuDefaults.ItemHeight)
                .then(rememberFocusRing(interactionSource, enabled, AppTheme.radius.radius08, inside = true))
                .clip(shape)
                .semantics { if (selected) this.selected = true },
            leadingIcon = icon?.let { { Icon(it, null, Modifier.size(MobileMenuDefaults.IconSize)) } },
            trailingIcon = if (selected) {
                {
                    Icon(
                        vectorResource(IconsRes.drawable.ic_check),
                        null,
                        Modifier.size(MobileMenuDefaults.CheckSize),
                        tint = if (enabled) colors.accent else colors.onDisabled,
                    )
                }
            } else {
                null
            },
            enabled = enabled,
            colors = MenuItemColors(
                textColor = ink,
                leadingIconColor = if (danger) colors.danger else colors.secondary,
                trailingIconColor = colors.accent,
                disabledTextColor = colors.onDisabled,
                disabledLeadingIconColor = colors.onDisabled,
                disabledTrailingIconColor = colors.onDisabled,
            ),
            contentPadding = PaddingValues(horizontal = MobileMenuDefaults.ItemPadding),
            interactionSource = interactionSource,
        )
    }
}

/** A title over a group of [MenuItem]s, in Overline. */
@Composable
fun MenuHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        modifier = modifier.padding(
            start = MobileMenuDefaults.ItemPadding,
            end = MobileMenuDefaults.ItemPadding,
            top = MobileMenuDefaults.HeaderTop,
            bottom = MobileMenuDefaults.HeaderBottom,
        ),
        color = AppTheme.colors.muted,
        style = AppTheme.typography.overline,
    )
}

/** A hairline between groups of [MenuItem]s: Material3's [HorizontalDivider]. */
@Composable
fun MenuDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.padding(
            horizontal = MobileMenuDefaults.DividerSide,
            vertical = MobileMenuDefaults.DividerVertical,
        ),
        thickness = MobileMenuDefaults.Hairline,
        color = AppTheme.colors.border,
    )
}
