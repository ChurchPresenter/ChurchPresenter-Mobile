package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppTab
import com.church.presenter.churchpresentermobile.model.MoreDestination
import com.church.presenter.churchpresentermobile.model.NamedTheme
import com.church.presenter.churchpresentermobile.model.SlideTheme
import com.church.presenter.churchpresentermobile.ui.standalone.LookPresets
import com.church.presenter.churchpresentermobile.ui.standalone.MirroringGuidanceCard
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The tab strips, the More launcher and the standalone cards with only what they cannot do without. */
@OptIn(ExperimentalTestApi::class)
class LaunchersOnTheirOwnTest {

    private var theme by mutableStateOf(ThemeMode.DARK)

    @Test
    fun aTabStripLeftToItselfOffersTheRemoteTabs() = runComposeUiTest {
        var rail by mutableStateOf(false)
        var selected by mutableStateOf(AppTab.SONGS)
        setContent {
            AppTheme(themeMode = theme) {
                if (rail) NavRail(selected, { selected = it }) else BottomTabBar(selected, { selected = it })
            }
        }
        AppTab.forMode(AppMode.REMOTE).forEach { assertTrue(exists(UiTags.tab(it)), "$it") }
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
                    MoreTwoPane(AppMode.STANDALONE, selected, { selected = it }, { Text("tool $selected") })
                }
            }
        }
        assertFalse(exists(UiTags.HEADER_MENU) || exists(UiTags.HEADER_SETTINGS))

        click(UiTags.moreRow(MoreDestination.CONTACT))

        awaitThat { isShowing("tool CONTACT") }
    }

    @Test
    fun theCardsFallBackToWhatThisDeviceCanDo() = runComposeUiTest {
        // This host mirrors to nothing and keeps no separate camera roll.
        setContent {
            AppTheme(themeMode = theme) { MirroringGuidanceCard() }
        }
        theme = ThemeMode.LIGHT
        waitForIdle()
        onNode(hasClickAction()).assertDoesNotExist()
    }

    @Test
    fun theLooksAreOfferedWithNothingSaved() = runComposeUiTest {
        val presets = listOf(NamedTheme("Plain", SlideTheme()))
        val picked = mutableListOf<String>()
        var saved by mutableStateOf(emptyList<NamedTheme>())
        setContent {
            AppTheme(themeMode = theme) {
                LookPresets(
                    presets = presets,
                    savedThemes = saved,
                    current = SlideTheme(),
                    onPreset = { picked += "preset ${it.name}" },
                    onSaved = { picked += "saved ${it.name}" },
                    onDeleteSaved = {},
                )
            }
        }
        onNode(hasClickAction()).assertExists()

        saved = listOf(NamedTheme("Easter", SlideTheme(cameraSongs = true)))
        theme = ThemeMode.LIGHT
        awaitThat { isShowing("Easter") }
        assertTrue(isShowing("Plain") && picked.isEmpty())
    }
}
