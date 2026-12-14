package com.church.presenter.churchpresentermobile.composables.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.defaults.BadgeDefaults
import com.church.presenter.churchpresentermobile.composables.defaults.NavigationBarDefaults
import com.church.presenter.churchpresentermobile.composables.feedback.Badge
import com.church.presenter.churchpresentermobile.composables.foundation.ControlState
import com.church.presenter.churchpresentermobile.composables.foundation.EaseOut
import com.church.presenter.churchpresentermobile.composables.foundation.TRANSITION_MILLIS
import com.church.presenter.churchpresentermobile.composables.foundation.TintedIcon
import com.church.presenter.churchpresentermobile.composables.foundation.collectIsKeyboardFocusedAsState
import com.church.presenter.churchpresentermobile.composables.foundation.controlState
import com.church.presenter.churchpresentermobile.composables.foundation.focusRing
import com.church.presenter.churchpresentermobile.composables.model.NavigationItem
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * The phone's bottom tab bar, from the Navigation board: at most five destinations of
 * equal width, each an icon in a 56×32dp pill over its label.
 *
 * A tablet (600dp and wider) shows the same destinations in a [NavigationRail].
 *
 * @param items the destinations, in order.
 * @param selectedKey the [NavigationItem.key] of the destination on screen.
 * @param onSelect called with a destination's key when it is tapped.
 * @param modifier applied to the bar; the caller adds the gesture inset below it.
 */
@Composable
fun NavigationBar(
    items: List<NavigationItem>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(NavigationBarDefaults.Height)
            .background(colors.surface)
            .drawBehind { drawLine(colors.border, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()) }
            .selectableGroup(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { item -> Tab(item, item.key == selectedKey) { onSelect(item.key) } }
    }
}

@Composable
private fun RowScope.Tab(item: NavigationItem, selected: Boolean, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val pressed by source.collectIsPressedAsState()
    val focused by source.collectIsKeyboardFocusedAsState()
    val state = controlState(item.enabled, loading = false, hovered = hovered, pressed = pressed, focused = focused)
    val colors = AppTheme.colors.navigationColors(selected, state, AppTheme.colors.muted)
    val fill by animateColorAsState(colors.fill, tween(TRANSITION_MILLIS, easing = EaseOut))
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .selectable(selected, source, null, item.enabled, Role.Tab, onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(NavigationBarDefaults.LabelGap, Alignment.CenterVertically),
    ) {
        Box(
            modifier = Modifier
                .size(NavigationBarDefaults.PillWidth, NavigationBarDefaults.PillHeight)
                .then(
                    if (state == ControlState.Focused) {
                        Modifier.focusRing(AppTheme.colors.focusRing, null)
                    } else {
                        Modifier
                    },
                )
                .background(fill, AppTheme.shapes.full),
            contentAlignment = Alignment.Center,
        ) {
            TintedIcon(rememberVectorPainter(item.icon), colors.content, Modifier.size(NavigationBarDefaults.IconSize))
            Badge(
                count = item.badge,
                modifier = Modifier.align(Alignment.TopEnd).offset(x = BadgeDefaults.Offset, y = -BadgeDefaults.Offset),
            )
        }
        BasicText(
            text = item.label,
            style = AppTheme.typography.labelSmall.copy(color = colors.content),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
