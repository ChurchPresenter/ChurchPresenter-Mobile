package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppTab
import com.church.presenter.churchpresentermobile.model.MoreDestination
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The tab strips and the More launcher with only what they cannot do without. */
@OptIn(ExperimentalTestApi::class)
class LaunchersOnTheirOwnTest {

    private var theme by mutableStateOf(ThemeMode.DARK)

    @Test
    fun theStripAndTheRailOfferTheSameTabs() = runComposeUiTest {
        var rail by mutableStateOf(false)
        var selected by mutableStateOf(AppTab.SONGS)
        val tabs = AppTab.forMode(AppMode.REMOTE)
        setContent {
            AppTheme(themeMode = theme) {
                if (rail) {
                    NavRail(selected, { selected = it }, tabs = tabs)
                } else {
                    BottomTabBar(selected, { selected = it }, tabs = tabs)
                }
            }
        }
        tabs.forEach { assertTrue(exists(UiTags.tab(it)), "$it") }
        assertFalse(exists(UiTags.tab(AppTab.LIBRARY)), "the Library is standalone's")
        click(UiTags.tab(AppTab.BIBLE))
        assertEquals(AppTab.BIBLE, selected)

        rail = true
        theme = ThemeMode.LIGHT
        awaitThat { exists(UiTags.NAV_RAIL_BRAND) }
        assertFalse(exists(UiTags.HEADER_MENU), "with no drawer there is no menu")
        click(UiTags.tab(AppTab.MEDIA))
        assertEquals(AppTab.MEDIA, selected)
    }

    @Test
    fun usingThePhoneAsAScreenIsOfferedWhereTheHostHasAReceiver() = runComposeUiTest {
        var opened = 0
        var receiver by mutableStateOf<(() -> Unit)?>(null)
        val rated = mutableListOf<String>()
        setContent {
            AppTheme(themeMode = theme) {
                CompositionLocalProvider(LocalUseAsScreen provides receiver) {
                    MoreScreen(
                        mode = AppMode.STANDALONE,
                        onSelect = {},
                        selected = MoreDestination.REPORT,
                        rateUrl = "https://store.example/app",
                        onRate = { rated += it },
                    )
                }
            }
        }
        assertFalse(exists(UiTags.MORE_SCREEN))

        receiver = { opened++ }
        awaitThat { exists(UiTags.MORE_SCREEN) }
        theme = ThemeMode.LIGHT
        click(UiTags.MORE_SCREEN)
        click(UiTags.MORE_RATE)

        assertEquals(1, opened)
        assertEquals(listOf("https://store.example/app"), rated)
    }

    @Test
    fun theTabletLauncherWithNoHeaderButtonsStillOpensItsTools() = runComposeUiTest {
        var selected by mutableStateOf<MoreDestination?>(null)
        setContent {
            AppTheme(themeMode = theme) {
                Box(Modifier.size(1200.dp, 800.dp)) {
                    MoreTwoPane(
                        mode = AppMode.STANDALONE,
                        selected = selected,
                        onSelect = { selected = it },
                        tool = { Text("tool $selected") },
                        newBadges = emptySet(),
                    )
                }
            }
        }
        assertFalse(exists(UiTags.HEADER_MENU) || exists(UiTags.HEADER_SETTINGS))

        click(UiTags.moreRow(MoreDestination.CONTACT))

        awaitThat { isShowing("tool CONTACT") }
    }

    @Test
    fun theStripsFollowTheTabsTheyAreGiven() = runComposeUiTest {
        var mode by mutableStateOf(AppMode.REMOTE)
        var rail by mutableStateOf(true)
        var menu by mutableStateOf<(() -> Unit)?>(null)
        var menus = 0
        setContent {
            AppTheme(themeMode = theme) {
                val tabs = AppTab.forMode(mode)
                val edge = Modifier.padding(1.dp)
                if (rail) NavRail(tabs.first(), {}, edge, tabs, menu) else BottomTabBar(tabs.first(), {}, edge, tabs)
            }
        }
        assertTrue(exists(UiTags.tab(AppTab.PRESENTATION)))

        mode = AppMode.STANDALONE
        menu = { menus++ }
        awaitThat { exists(UiTags.tab(AppTab.LIBRARY)) }
        assertFalse(exists(UiTags.tab(AppTab.PRESENTATION)))
        click(UiTags.HEADER_MENU)
        assertEquals(1, menus)

        rail = false
        awaitThat { !exists(UiTags.NAV_RAIL_BRAND) }
        mode = AppMode.REMOTE
        awaitThat { exists(UiTags.tab(AppTab.PRESENTATION)) }
        assertFalse(exists(UiTags.tab(AppTab.LIBRARY)))
    }
}
