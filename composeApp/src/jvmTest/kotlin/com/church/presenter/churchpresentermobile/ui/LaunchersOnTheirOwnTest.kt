package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppTab
import com.church.presenter.churchpresentermobile.model.LocalVideo
import com.church.presenter.churchpresentermobile.model.MoreDestination
import com.church.presenter.churchpresentermobile.model.NamedTheme
import com.church.presenter.churchpresentermobile.model.SlideTheme
import com.church.presenter.churchpresentermobile.present.VideoTransportState
import com.church.presenter.churchpresentermobile.ui.standalone.AddVideoButton
import com.church.presenter.churchpresentermobile.ui.standalone.LocalPlayerPane
import com.church.presenter.churchpresentermobile.ui.standalone.LookPresets
import com.church.presenter.churchpresentermobile.ui.standalone.MirroringGuidanceCard
import com.church.presenter.churchpresentermobile.ui.standalone.VideoTags
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import com.church.presenter.churchpresentermobile.viewmodel.LocalVideoStatus
import com.church.presenter.churchpresentermobile.viewmodel.VideoAction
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
    fun addVideoGoesStraightToTheFilesWhereThereIsNothingToAsk() = runComposeUiTest {
        var progress by mutableStateOf<Float?>(null)
        setContent { AppTheme(themeMode = theme) { AddVideoButton(progress, {}, {}) } }
        tagged(VideoTags.ADD).assertIsEnabled()
        assertFalse(exists(VideoTags.ADD_FROM_PHOTOS))

        progress = 0.5f
        waitForIdle()

        tagged(VideoTags.ADD).assertIsNotEnabled()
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

    @Test
    fun thePlayerFollowsTheVideoLoadedAndUp() = runComposeUiTest {
        val video = LocalVideo(id = "v1", title = "Welcome", fileName = "v1.mp4", durationMs = 60_000L)
        var state by mutableStateOf(VideoTransportState())
        var up by mutableStateOf(false)
        var position by mutableStateOf(0L)
        val actions = mutableListOf<VideoAction>()
        setContent {
            AppTheme(themeMode = theme) {
                Column {
                    LocalPlayerPane(
                        state = state,
                        status = LocalVideoStatus.READY,
                        positionMs = position,
                        previewCue = null,
                        thumbnailPath = null,
                        onScreen = up,
                        blank = false,
                        onAction = { actions += it },
                    )
                }
            }
        }
        tagged(VideoTags.LIVE).assertIsNotEnabled()

        state = VideoTransportState(video = video, url = "http://phone/video/v1.mp4")
        position = 30_000L
        awaitThat { isShowing("0:30 / 1:00") }
        tagged(VideoTags.BLANK).assertIsNotEnabled()
        up = true
        theme = ThemeMode.LIGHT
        waitForIdle()
        tagged(VideoTags.BLANK).assertIsEnabled()
        click(UiTags.MEDIA_PLAY_PAUSE)
        assertEquals(listOf<VideoAction>(VideoAction.TogglePlay), actions)

        state = VideoTransportState()
        awaitThat { !isShowing("1:00") }
    }
}
