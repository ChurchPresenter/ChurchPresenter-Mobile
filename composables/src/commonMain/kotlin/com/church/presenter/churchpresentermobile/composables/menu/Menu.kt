package com.church.presenter.churchpresentermobile.composables.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.church.presenter.churchpresentermobile.composables.defaults.MenuDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.animatedStateFill
import com.church.presenter.churchpresentermobile.composables.foundation.TintedIcon
import com.church.presenter.churchpresentermobile.composables.foundation.focusRing
import com.church.presenter.churchpresentermobile.composables.foundation.rememberControlState
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_check
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import org.jetbrains.compose.resources.vectorResource

/**
 * Where a menu of [popup] size opens for an [anchor] in a [window]: below it, or above when
 * it does not fit below; start-aligned, and kept [margin] px from the window's edges.
 */
internal fun menuPosition(anchor: IntRect, window: IntSize, popup: IntSize, margin: Int, rtl: Boolean): IntOffset {
    val below = anchor.bottom
    val fitsBelow = below + popup.height + margin <= window.height
    val y = if (fitsBelow || anchor.top - popup.height < margin) below else anchor.top - popup.height
    val start = if (rtl) anchor.right - popup.width else anchor.left
    val x = start.coerceIn(margin, (window.width - popup.width - margin).coerceAtLeast(margin))
    return IntOffset(x, y.coerceAtLeast(margin))
}

private class MenuPositionProvider(private val margin: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset =
        menuPosition(anchorBounds, windowSize, popupContentSize, margin, layoutDirection == LayoutDirection.Rtl)
}

/**
 * A menu that opens from what it is placed next to, from the Dropdown menu board: a card
 * with radius 12, 6dp padding and a Level 3 shadow; 200–320dp wide, 5.5 rows tall then it
 * scrolls. Place it in the same parent as its anchor.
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
    minWidth: Dp = MenuDefaults.MinWidth,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!expanded) return
    val colors = AppTheme.colors
    val shape = AppTheme.shapes.radius12
    val elevation = AppTheme.elevation
    val margin = with(LocalDensity.current) { MenuDefaults.ScreenMargin.roundToPx() }
    Popup(
        popupPositionProvider = remember(margin) { MenuPositionProvider(margin) },
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        Column(
            modifier = modifier
                .widthIn(
                    min = minWidth.coerceIn(MenuDefaults.MinWidth, MenuDefaults.MaxWidth),
                    max = MenuDefaults.MaxWidth,
                )
                .heightIn(max = MenuDefaults.MaxHeight)
                .shadow(elevation.level3, shape)
                .background(colors.surface, shape)
                .border(MenuDefaults.Hairline, elevation.hairline ?: colors.border, shape)
                .verticalScroll(rememberScrollState())
                .padding(MenuDefaults.Padding),
            verticalArrangement = Arrangement.spacedBy(MenuDefaults.ItemGap),
            content = content,
        )
    }
}

/**
 * One line of a [Menu]: 48dp, with an optional 20dp icon; a check at the end when it is
 * the [selected] one of a single-choice menu.
 *
 * @param text the line's text.
 * @param onClick called when it is picked.
 * @param modifier applied to the line.
 * @param icon a 20dp icon before the text.
 * @param selected marks the current choice: SemiBold, with a check.
 * @param danger draws it in the danger color; put it last, after a [MenuDivider].
 * @param enabled whether it can be picked.
 * @param interactionSource drives the hover, pressed and focus looks.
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
    val state = rememberControlState(interactionSource, enabled)
    val fill = animatedStateFill(Color.Transparent, colors.text, state)
    val ink = when {
        !enabled -> colors.onDisabled
        danger -> colors.danger
        else -> colors.text
    }
    val iconInk = when {
        !enabled -> colors.onDisabled
        danger -> colors.danger
        else -> colors.secondary
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(MenuDefaults.ItemHeight)
            .background(fill, AppTheme.shapes.radius08)
            .focusRing(state, colors.focusRing, AppTheme.radius.radius08, inside = true)
            .semantics { if (selected) this.selected = true }
            .clickable(interactionSource, null, enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = MenuDefaults.ItemPadding),
        horizontalArrangement = Arrangement.spacedBy(MenuDefaults.IconGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let { TintedIcon(rememberVectorPainter(it), iconInk, Modifier.size(MenuDefaults.IconSize)) }
        BasicText(
            text = text,
            modifier = Modifier.weight(1f),
            style = AppTheme.typography.labelLarge.copy(
                color = ink,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (selected) {
            TintedIcon(
                rememberVectorPainter(vectorResource(IconsRes.drawable.ic_check)),
                if (enabled) colors.accent else colors.onDisabled,
                Modifier.size(MenuDefaults.CheckSize),
            )
        }
    }
}

/** A title over a group of [MenuItem]s, in Overline. */
@Composable
fun MenuHeader(text: String, modifier: Modifier = Modifier) {
    BasicText(
        text = text.uppercase(),
        modifier = modifier.padding(
            start = MenuDefaults.ItemPadding,
            end = MenuDefaults.ItemPadding,
            top = MenuDefaults.HeaderTop,
            bottom = MenuDefaults.HeaderBottom,
        ),
        style = AppTheme.typography.overline.copy(color = AppTheme.colors.muted),
    )
}

/** A hairline between groups of [MenuItem]s. */
@Composable
fun MenuDivider(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .padding(horizontal = MenuDefaults.DividerSide, vertical = MenuDefaults.DividerVertical)
            .height(MenuDefaults.Hairline)
            .background(AppTheme.colors.border),
    )
}
