package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.MoreDestination
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The More launcher while the mode, the open tool and the theme change around it. */
@OptIn(ExperimentalTestApi::class)
class MoreScreenChangingTest {

    @Test
    fun switchingToStandaloneSwapsTheToolsOnOffer() = runComposeUiTest {
        var mode by mutableStateOf(AppMode.REMOTE)
        var theme by mutableStateOf(ThemeMode.DARK)
        var badges by mutableStateOf(setOf(MoreDestination.CALENDAR))
        val shown = mutableListOf<Set<MoreDestination>>()
        val picked = mutableListOf<MoreDestination>()
        setContent {
            AppTheme(themeMode = theme) {
                MoreScreen(
                    mode = mode,
                    onSelect = { picked += it },
                    newBadges = badges,
                    onBadgesShown = { shown += it },
                    rateUrl = null,
                )
            }
        }
        assertTrue(exists(UiTags.moreRow(MoreDestination.QA)))
        assertFalse(exists(UiTags.moreRow(MoreDestination.REPORT)))
        awaitThat { shown == listOf(setOf(MoreDestination.CALENDAR)) }

        mode = AppMode.STANDALONE
        theme = ThemeMode.LIGHT
        badges = emptySet()
        awaitThat { exists(UiTags.moreRow(MoreDestination.REPORT)) }
        assertFalse(exists(UiTags.moreRow(MoreDestination.QA)))

        click(UiTags.moreRow(MoreDestination.REPORT))
        assertEquals(listOf(MoreDestination.REPORT), picked)
        assertEquals(1, shown.size, "an empty set of badges is not reported")
    }

    @Test
    fun onATabletTheToolSitsBesideTheLauncherAndChangesWithIt() = runComposeUiTest {
        var selected by mutableStateOf<MoreDestination?>(null)
        var theme by mutableStateOf(ThemeMode.DARK)
        var menus = 0
        setContent {
            AppTheme(themeMode = theme) {
                Box(Modifier.size(1200.dp, 800.dp)) {
                    MoreTwoPane(
                        mode = AppMode.REMOTE,
                        selected = selected,
                        onSelect = { selected = it },
                        tool = { Text("tool for ${selected?.name}") },
                        onMenu = { menus++ },
                        newBadges = emptySet(),
                    )
                }
            }
        }
        assertFalse(isShowing("tool for"), "nothing is open yet")

        click(UiTags.moreRow(MoreDestination.DICTIONARY))
        awaitThat { isShowing("tool for DICTIONARY") }
        theme = ThemeMode.LIGHT
        click(UiTags.moreRow(MoreDestination.WEB))
        awaitThat { isShowing("tool for WEB") }
        assertTrue(exists(UiTags.moreRow(MoreDestination.DICTIONARY)), "the launcher stays")

        click(UiTags.HEADER_MENU)
        assertEquals(1, menus)
    }

    @Test
    fun theTabletsLauncherChangesItsToolsAndButtonsWithTheMode() = runComposeUiTest {
        var mode by mutableStateOf(AppMode.REMOTE)
        var settings by mutableStateOf<(() -> Unit)?>(null)
        var badges by mutableStateOf(emptySet<MoreDestination>())
        val shown = mutableListOf<Set<MoreDestination>>()
        val picked = mutableListOf<MoreDestination>()
        var opened = 0
        setContent {
            AppTheme(themeMode = ThemeMode.DARK) {
                Box(Modifier.size(1200.dp, 800.dp)) {
                    MoreTwoPane(
                        mode = mode,
                        selected = null,
                        onSelect = { picked += it },
                        tool = {},
                        modifier = Modifier.padding(1.dp),
                        onSettings = settings,
                        newBadges = badges,
                        onBadgesShown = { shown += it },
                    )
                }
            }
        }
        assertFalse(exists(UiTags.HEADER_SETTINGS))
        assertFalse(exists(UiTags.moreRow(MoreDestination.REPORT)))

        mode = AppMode.STANDALONE
        settings = { opened++ }
        badges = setOf(MoreDestination.CANVAS, MoreDestination.QA)

        awaitThat { exists(UiTags.moreRow(MoreDestination.REPORT)) }
        awaitThat { shown == listOf(setOf(MoreDestination.CANVAS)) }
        click(UiTags.HEADER_SETTINGS)
        click(UiTags.moreRow(MoreDestination.CANVAS))
        assertEquals(1, opened)
        assertEquals(listOf(MoreDestination.CANVAS), picked)
    }
}
