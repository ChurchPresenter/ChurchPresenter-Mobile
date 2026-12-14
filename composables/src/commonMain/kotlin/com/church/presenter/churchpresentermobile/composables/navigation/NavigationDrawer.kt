package com.church.presenter.churchpresentermobile.composables.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.defaults.MobileNavigationRailDefaults
import com.church.presenter.churchpresentermobile.composables.model.NavigationItem
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * The phone's drawer, from the Adaptive scaffold board: for more destinations than five
 * tabs, or a menu button in the header. A 300dp panel with right corners 16, Level 4 over
 * the scrim, sliding in from the start. Tapping the scrim closes it.
 *
 * Material3's [ModalNavigationDrawer] with a [ModalDrawerSheet] of [NavigationDrawerItem] rows,
 * restyled; it wraps the screen it covers, and a swipe closes it too.
 *
 * @param open whether it is shown.
 * @param onDismiss called by a tap on the scrim, a swipe shut, and after a destination is picked.
 * @param items the destinations.
 * @param selectedKey the destination on screen.
 * @param onSelect called with a destination's key when it is tapped.
 * @param modifier applied to the panel.
 * @param header the brand at the top.
 * @param content the screen under the drawer.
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
    content: @Composable () -> Unit = {},
) {
    val state = rememberDrawerState(if (open) DrawerValue.Open else DrawerValue.Closed)
    val shown by rememberUpdatedState(open)
    val dismiss by rememberUpdatedState(onDismiss)
    LaunchedEffect(open) { if (open) state.open() else state.close() }
    // Shut by the scrim or a swipe while the caller still has it open.
    LaunchedEffect(state) {
        snapshotFlow { state.currentValue }.collect { if (it == DrawerValue.Closed && shown) dismiss() }
    }
    val colors = AppTheme.colors
    ModalNavigationDrawer(
        drawerContent = {
            ModalDrawerSheet(
                drawerState = state,
                modifier = modifier.width(MobileNavigationRailDefaults.DrawerWidth),
                drawerShape = AppTheme.shapes.radius16End,
                drawerContainerColor = colors.surface,
                drawerContentColor = colors.text,
                drawerTonalElevation = 0.dp,
                windowInsets = WindowInsets(0),
            ) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(MobileNavigationRailDefaults.Padding)) {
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
        },
        drawerState = state,
        gesturesEnabled = open,
        scrimColor = colors.scrim,
        content = content,
    )
}
