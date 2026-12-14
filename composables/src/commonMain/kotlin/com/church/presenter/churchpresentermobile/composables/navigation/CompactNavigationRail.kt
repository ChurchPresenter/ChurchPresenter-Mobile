package com.church.presenter.churchpresentermobile.composables.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import com.church.presenter.churchpresentermobile.composables.defaults.NavigationRailDefaults
import com.church.presenter.churchpresentermobile.composables.model.NavigationItem
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * The small tablet's navigation, from the Adaptive scaffold board: an 80dp icon rail, its
 * items the tab bar's (icon in a pill, label under), 8dp apart, with a hairline at its end.
 *
 * @param items the destinations, in order.
 * @param selectedKey the destination on screen.
 * @param onSelect called with a destination's key when it is tapped.
 * @param modifier applied to the rail.
 * @param header drawn above the items, such as a menu button or the floating button.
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
    Column(
        modifier = modifier
            .width(NavigationRailDefaults.CompactWidth)
            .fillMaxHeight()
            .background(colors.surface)
            .drawBehind {
                val x = size.width - NavigationRailDefaults.Hairline.toPx() / 2
                drawLine(colors.border, Offset(x, 0f), Offset(x, size.height), NavigationRailDefaults.Hairline.toPx())
            }
            .padding(vertical = NavigationRailDefaults.CompactPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(NavigationRailDefaults.CompactGap),
    ) {
        header?.invoke()
        Column(
            modifier = Modifier.selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(NavigationRailDefaults.CompactGap),
        ) {
            items.forEach { item ->
                NavigationBarItem(
                    item = item,
                    selected = item.key == selectedKey,
                    modifier = Modifier.fillMaxWidth().height(NavigationRailDefaults.CompactItemHeight),
                ) { onSelect(item.key) }
            }
        }
    }
}
