package com.church.presenter.churchpresentermobile.composables.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.church.presenter.churchpresentermobile.composables.defaults.MobileNavigationRailDefaults
import com.church.presenter.churchpresentermobile.composables.feedback.Badge
import com.church.presenter.churchpresentermobile.composables.foundation.WithRipple
import com.church.presenter.churchpresentermobile.composables.foundation.rememberFocusRing
import com.church.presenter.churchpresentermobile.composables.model.NavigationItem
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * The tablet's navigation panel, from the Navigation board: 240dp wide, a 48dp row per
 * destination, each Material3's [NavigationDrawerItem]. The same destinations, in the same order, as
 * the phone's [NavigationBar].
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
    Surface(
        modifier = modifier.width(MobileNavigationRailDefaults.Width),
        shape = AppTheme.shapes.radius16,
        color = colors.surface,
        contentColor = colors.text,
        border = BorderStroke(MobileNavigationRailDefaults.Hairline, colors.border),
    ) {
        Column(Modifier.padding(MobileNavigationRailDefaults.Padding)) {
            header?.invoke()
            Column(Modifier.selectableGroup()) {
                items.forEach { item -> NavigationRailRow(item, item.key == selectedKey) { onSelect(item.key) } }
            }
        }
    }
}

/**
 * One 48dp destination row: the rail's, and the drawer's. Material's drawer item has no
 * `enabled`, so a disabled row says so to a screen reader, takes no tap and draws no ripple.
 */
@Composable
internal fun NavigationRailRow(item: NavigationItem, selected: Boolean, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    WithRipple(AppTheme.colors.text, ripple = item.enabled) {
        NavigationDrawerItem(
            label = {
                Text(
                    text = item.label,
                    style = if (selected) AppTheme.typography.bodyLargeBold else AppTheme.typography.bodyLargeMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            selected = selected,
            onClick = { if (item.enabled) onClick() },
            modifier = Modifier
                .height(MobileNavigationRailDefaults.RowHeight)
                .then(rememberFocusRing(source, item.enabled, MobileNavigationRailDefaults.RowRadius, inside = true))
                .semantics { if (!item.enabled) disabled() },
            icon = { Icon(item.icon, null, Modifier.size(MobileNavigationRailDefaults.IconSize)) },
            badge = { Badge(item.badge) },
            shape = AppTheme.shapes.radius12,
            colors = boardNavigationDrawerItemColors(item.enabled),
            interactionSource = source,
        )
    }
}
