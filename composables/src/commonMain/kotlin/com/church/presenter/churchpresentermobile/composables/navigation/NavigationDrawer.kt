package com.church.presenter.churchpresentermobile.composables.navigation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import com.church.presenter.churchpresentermobile.composables.defaults.NavigationRailDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.EaseOut
import com.church.presenter.churchpresentermobile.composables.model.NavigationItem
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * The phone's drawer, from the Adaptive scaffold board: for more destinations than five
 * tabs, or a menu button in the header. A 300dp panel with right corners 16, Level 4 over
 * the scrim, sliding in from the start. Tapping the scrim closes it.
 *
 * Draw it last in a full-screen box, over the screen it covers.
 *
 * @param open whether it is shown.
 * @param onDismiss called by a tap on the scrim, and after a destination is picked.
 * @param items the destinations.
 * @param selectedKey the destination on screen.
 * @param onSelect called with a destination's key when it is tapped.
 * @param modifier applied to the panel.
 * @param header the brand at the top.
 */
@Composable
fun NavigationDrawer(
    open: Boolean,
    onDismiss: () -> Unit,
    items: List<NavigationItem>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
) {
    val shown by animateFloatAsState(
        if (open) 1f else 0f,
        tween(NavigationRailDefaults.DRAWER_MILLIS, easing = EaseOut),
    )
    if (shown == 0f) return
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(topEnd = NavigationRailDefaults.Radius, bottomEnd = NavigationRailDefaults.Radius)
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = shown }
                .background(colors.scrim)
                .clickable(remember { MutableInteractionSource() }, null, role = Role.Button, onClick = onDismiss),
        )
        Column(
            modifier = modifier
                .width(NavigationRailDefaults.DrawerWidth)
                .fillMaxHeight()
                .graphicsLayer { translationX = -size.width * (1f - shown) }
                .shadow(AppTheme.elevation.level4, shape)
                .background(colors.surface, shape)
                .verticalScroll(rememberScrollState())
                .padding(NavigationRailDefaults.Padding),
        ) {
            header?.invoke()
            Column(Modifier.selectableGroup()) {
                items.forEach { item ->
                    NavigationRailRow(item, item.key == selectedKey) {
                        onSelect(item.key)
                        onDismiss()
                    }
                }
            }
        }
    }
}
