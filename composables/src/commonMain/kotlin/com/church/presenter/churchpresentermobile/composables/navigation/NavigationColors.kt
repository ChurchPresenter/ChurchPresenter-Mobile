package com.church.presenter.churchpresentermobile.composables.navigation

import androidx.compose.material3.NavigationBarItemColors
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItemColors
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRailItemColors
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.church.presenter.churchpresentermobile.ui.theme.AppColors
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/** A destination's fill and content color, from the Navigation board. */
internal data class NavigationColors(val fill: Color, val content: Color)

/**
 * The board's look for a destination: selected is accent on the accent tint, a disabled one
 * is gray on nothing, the rest [restContent] on nothing. Hover and press are the ripple's.
 */
internal fun AppColors.navigationColors(selected: Boolean, enabled: Boolean, restContent: Color): NavigationColors =
    NavigationColors(
        fill = if (selected && enabled) accentTint else Color.Transparent,
        content = when {
            !enabled -> onDisabled
            selected -> accent
            else -> restContent
        },
    )

/** Material's tab-bar and compact-rail item colors in the board's: the pill in the accent tint. */
@Composable
internal fun boardNavigationBarItemColors(): NavigationBarItemColors {
    val colors = AppTheme.colors
    val on = colors.navigationColors(selected = true, enabled = true, restContent = colors.muted)
    val off = colors.navigationColors(selected = false, enabled = true, restContent = colors.muted)
    val disabled = colors.navigationColors(selected = false, enabled = false, restContent = colors.muted)
    return NavigationBarItemDefaults.colors(
        selectedIconColor = on.content,
        selectedTextColor = on.content,
        indicatorColor = on.fill,
        unselectedIconColor = off.content,
        unselectedTextColor = off.content,
        disabledIconColor = disabled.content,
        disabledTextColor = disabled.content,
    )
}

/** [boardNavigationBarItemColors] for Material's [androidx.compose.material3.NavigationRailItem]. */
@Composable
internal fun boardNavigationRailItemColors(): NavigationRailItemColors {
    val bar = boardNavigationBarItemColors()
    return NavigationRailItemDefaults.colors(
        selectedIconColor = bar.selectedIconColor,
        selectedTextColor = bar.selectedTextColor,
        indicatorColor = bar.selectedIndicatorColor,
        unselectedIconColor = bar.unselectedIconColor,
        unselectedTextColor = bar.unselectedTextColor,
        disabledIconColor = bar.disabledIconColor,
        disabledTextColor = bar.disabledTextColor,
    )
}

/** Material's drawer-item colors for a tablet rail or drawer row: secondary at rest, gray when [enabled] is false. */
@Composable
internal fun boardNavigationDrawerItemColors(enabled: Boolean): NavigationDrawerItemColors {
    val colors = AppTheme.colors
    val on = colors.navigationColors(selected = true, enabled = enabled, restContent = colors.secondary)
    val off = colors.navigationColors(selected = false, enabled = enabled, restContent = colors.secondary)
    return NavigationDrawerItemDefaults.colors(
        selectedContainerColor = on.fill,
        unselectedContainerColor = off.fill,
        selectedIconColor = on.content,
        unselectedIconColor = off.content,
        selectedTextColor = on.content,
        unselectedTextColor = off.content,
        selectedBadgeColor = on.content,
        unselectedBadgeColor = off.content,
    )
}
