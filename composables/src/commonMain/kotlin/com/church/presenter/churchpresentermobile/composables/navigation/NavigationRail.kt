package com.church.presenter.churchpresentermobile.composables.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.defaults.NavigationRailDefaults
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
 * The tablet's navigation panel, from the Navigation board: 240dp wide, a 48dp row per
 * destination. The same destinations, in the same order, as the phone's [NavigationBar].
 *
 * @param items the destinations, in order.
 * @param selectedKey the [NavigationItem.key] of the destination on screen.
 * @param onSelect called with a destination's key when it is tapped.
 * @param modifier applied to the panel.
 * @param header drawn above the rows, such as the app's name.
 */
@Composable
fun NavigationRail(
    items: List<NavigationItem>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(NavigationRailDefaults.Radius)
    Column(
        modifier = modifier
            .width(NavigationRailDefaults.Width)
            .background(colors.surface, shape)
            .border(1.dp, colors.border, shape)
            .padding(NavigationRailDefaults.Padding),
    ) {
        header?.invoke()
        Column(Modifier.selectableGroup()) {
            items.forEach { item -> RailRow(item, item.key == selectedKey) { onSelect(item.key) } }
        }
    }
}

@Composable
private fun RailRow(item: NavigationItem, selected: Boolean, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val pressed by source.collectIsPressedAsState()
    val focused by source.collectIsKeyboardFocusedAsState()
    val state = controlState(item.enabled, loading = false, hovered = hovered, pressed = pressed, focused = focused)
    val colors = AppTheme.colors.navigationColors(selected, state, AppTheme.colors.secondary)
    val fill by animateColorAsState(colors.fill, tween(TRANSITION_MILLIS, easing = EaseOut))
    val shape = RoundedCornerShape(NavigationRailDefaults.RowRadius)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(NavigationRailDefaults.RowHeight)
            .background(fill, shape)
            .then(
                if (state == ControlState.Focused) {
                    Modifier.focusRing(AppTheme.colors.focusRing, NavigationRailDefaults.RowRadius, inside = true)
                } else {
                    Modifier
                },
            )
            .selectable(selected, source, null, item.enabled, Role.Tab, onClick)
            .padding(horizontal = NavigationRailDefaults.RowPadding),
        horizontalArrangement = Arrangement.spacedBy(NavigationRailDefaults.IconGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TintedIcon(rememberVectorPainter(item.icon), colors.content, Modifier.size(NavigationRailDefaults.IconSize))
        BasicText(
            text = item.label,
            modifier = Modifier.weight(1f),
            style = AppTheme.typography.bodyLarge.copy(
                color = colors.content,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Badge(item.badge)
    }
}
