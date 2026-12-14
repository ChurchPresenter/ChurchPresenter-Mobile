package com.church.presenter.churchpresentermobile.composables.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.church.presenter.churchpresentermobile.composables.defaults.AdaptiveScaffoldDefaults
import com.church.presenter.churchpresentermobile.composables.model.NavigationItem
import com.church.presenter.churchpresentermobile.composables.model.NavigationSuiteType
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/** The Adaptive scaffold board's breakpoints: under 600dp, 600–839dp, 840dp and up. */
internal fun navigationSuiteType(width: Dp): NavigationSuiteType = when {
    width < AppTheme.sizes.size600 -> NavigationSuiteType.NavigationBar
    width < AppTheme.sizes.size840 -> NavigationSuiteType.CompactNavigationRail
    else -> NavigationSuiteType.NavigationRail
}

/** The content's side margin: 16dp on phones, 24dp on tablets. */
internal fun contentMargin(type: NavigationSuiteType): Dp =
    if (type == NavigationSuiteType.NavigationBar) {
        AdaptiveScaffoldDefaults.CompactMargin
    } else {
        AdaptiveScaffoldDefaults.WideMargin
    }

/**
 * One scaffold for every screen, from the Adaptive scaffold board: the header, the content,
 * the floating button, and navigation picked from the window width: the tab bar under
 * 600dp, the 80dp [CompactNavigationRail] to 839dp, the 240dp [NavigationRail] from 840dp.
 * Content draws edge to edge; the header pads for the status bar, the tab bar for the
 * gesture bar. The content column is at most 840dp, centered.
 *
 * @param destinations the destinations, in order: the same in every arrangement.
 * @param selectedKey the destination on screen.
 * @param onSelect called with a destination's key when it is picked.
 * @param modifier applied to the whole screen.
 * @param header the [ScreenHeader], or the selection bar while selecting.
 * @param floatingButton 16dp from the end above the tab bar; 24dp from the end and bottom on tablets.
 * @param railHeader drawn at the top of a rail.
 * @param content the destination's screen, inside the margins.
 */
@Composable
fun AdaptiveScaffold(
    destinations: List<NavigationItem>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
    floatingButton: (@Composable () -> Unit)? = null,
    railHeader: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val type = navigationSuiteType(maxWidth)
        val margin = contentMargin(type)
        val body: @Composable (Modifier) -> Unit = { bodyModifier ->
            Column(bodyModifier) {
                header?.let { Box(Modifier.windowInsetsPadding(WindowInsets.statusBars)) { it() } }
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = margin),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(Modifier.widthIn(max = AdaptiveScaffoldDefaults.ContentMaxWidth).fillMaxSize()) { content() }
                }
            }
        }
        when (type) {
            NavigationSuiteType.NavigationBar -> Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)) {
                    body(Modifier.fillMaxSize())
                    floatingButton?.let {
                        Box(Modifier.align(Alignment.BottomEnd).padding(AdaptiveScaffoldDefaults.CompactMargin)) {
                            it()
                        }
                    }
                }
                NavigationBar(
                    items = destinations,
                    selectedKey = selectedKey,
                    onSelect = onSelect,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                )
            }
            else -> Row(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars)) {
                if (type == NavigationSuiteType.CompactNavigationRail) {
                    CompactNavigationRail(destinations, selectedKey, onSelect, header = railHeader)
                } else {
                    NavigationRail(
                        items = destinations,
                        selectedKey = selectedKey,
                        onSelect = onSelect,
                        modifier = Modifier.fillMaxHeight().padding(AppTheme.spacing.spacing12),
                        header = railHeader,
                    )
                }
                Box(Modifier.weight(1f)) {
                    body(Modifier.fillMaxSize())
                    floatingButton?.let {
                        Box(Modifier.align(Alignment.BottomEnd).padding(AdaptiveScaffoldDefaults.WideMargin)) { it() }
                    }
                }
            }
        }
    }
}
