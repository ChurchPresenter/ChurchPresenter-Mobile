package com.church.presenter.churchpresentermobile.composables.navigation

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.NavigationRailItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import com.church.presenter.churchpresentermobile.composables.defaults.MobileNavigationBarDefaults
import com.church.presenter.churchpresentermobile.composables.defaults.MobileNavigationRailDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.WithRipple
import com.church.presenter.churchpresentermobile.composables.foundation.rememberFocusRing
import com.church.presenter.churchpresentermobile.composables.model.NavigationItem
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import androidx.compose.material3.NavigationRail as MaterialNavigationRail

/**
 * The small tablet's navigation, from the Adaptive scaffold board: an 80dp icon rail, its
 * items the tab bar's (icon in a pill, label under), 8dp apart, with a hairline at its end.
 *
 * @param items the destinations, in order.
 * @param selectedKey the destination on screen.
 * @param onSelect called with a destination's key when it is tapped.
 * @param modifier applied to the rail.
 * @param header drawn above the items, such as a menu button or the floating button.
 *
 * Material3's [MaterialNavigationRail] and [NavigationRailItem], restyled.
 */
@Composable
fun CompactNavigationRail(
    items: List<NavigationItem>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
) {
    val colors = AppTheme.colors
    val edge = colors.border
    MaterialNavigationRail(
        modifier = modifier
            .width(MobileNavigationRailDefaults.CompactWidth)
            .fillMaxHeight()
            .drawBehind {
                val x = size.width - MobileNavigationRailDefaults.Hairline.toPx() / 2
                drawLine(edge, Offset(x, 0f), Offset(x, size.height), MobileNavigationRailDefaults.Hairline.toPx())
            }
            .padding(vertical = MobileNavigationRailDefaults.CompactPadding),
        containerColor = colors.surface,
        contentColor = colors.muted,
        header = header?.let { { it() } },
        windowInsets = WindowInsets(0),
    ) {
        val itemColors = boardNavigationRailItemColors()
        items.forEach { item ->
            val source = remember { MutableInteractionSource() }
            WithRipple(colors.text, ripple = item.enabled) {
                NavigationRailItem(
                    selected = item.key == selectedKey,
                    onClick = { onSelect(item.key) },
                    icon = { NavigationIcon(item, MobileNavigationBarDefaults.IconSize) },
                    modifier = rememberFocusRing(source, item.enabled, null, inside = true).badgeCount(item.badge),
                    enabled = item.enabled,
                    label = { NavigationLabel(item.label) },
                    colors = itemColors,
                    interactionSource = source,
                )
            }
        }
    }
}
