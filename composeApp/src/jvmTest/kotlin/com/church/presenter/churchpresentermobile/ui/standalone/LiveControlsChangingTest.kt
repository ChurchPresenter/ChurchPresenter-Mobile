package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.NamedTheme
import com.church.presenter.churchpresentermobile.model.SlideDeckBuilder
import com.church.presenter.churchpresentermobile.model.SlideTheme
import com.church.presenter.churchpresentermobile.present.SinkState
import com.church.presenter.churchpresentermobile.present.SinkStatus
import com.church.presenter.churchpresentermobile.testutil.FakeAudioOutput
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.musicLibrary
import com.church.presenter.churchpresentermobile.testutil.pickedSong
import com.church.presenter.churchpresentermobile.ui.awaitThat
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.ui.exists
import com.church.presenter.churchpresentermobile.ui.isShowing
import com.church.presenter.churchpresentermobile.ui.tagged
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import com.church.presenter.churchpresentermobile.viewmodel.MusicState
import com.church.presenter.churchpresentermobile.viewmodel.MusicViewModel
import com.church.presenter.churchpresentermobile.viewmodel.StandaloneViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The controls reached for mid-service while what they show changes: a theme change, a screen
 * dropping, a handler replaced. Each must go on naming and moving the right slide.
 */
@OptIn(ExperimentalTestApi::class)
class LiveControlsChangingTest {

    private val settings = AppSettings(InMemorySettingsStorage())

    private val owner = object : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
    }

    private fun StandaloneFixture.load(vararg slides: String) =
        engine.setDeck(SlideDeckBuilder.fromAnnouncements(items = slides.toList(), title = "Notices"))

    @Test
    fun theBarAndItsChipOwnOneViewOfWhatIsLive() = runComposeUiTest {
        val f = StandaloneFixture()
        setContent {
            AppTheme(themeMode = ThemeMode.DARK) {
                CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                    Column {
                        LiveChip(f.engine, f.registry, settings, onExpand = {})
                        LiveBar(f.engine, f.registry, settings, onCollapse = {}, onOpenScreens = {})
                    }
                }
            }
        }
        f.load("First slide", "Second slide")
        awaitThat { exists(StandaloneTags.LIVE_CHIP) && exists(StandaloneTags.LIVE_BAR) }
        assertTrue(isShowing("1/2"))

        click(StandaloneTags.LIVE_BAR_NEXT)

        awaitThat { isShowing("2/2") }
        assertEquals("Second slide", f.liveText)
    }

    @Test
    fun aSingleSlideHasNoPlaceToShowOnTheChip() = runComposeUiTest {
        val f = StandaloneFixture()
        showLiveChip(f)
        f.load("Only slide")

        awaitThat { exists(StandaloneTags.LIVE_CHIP) }

        assertFalse(isShowing("1/1"))
    }

    @Test
    fun theBarFollowsTheThemeItsHandlersAndTheScreens() = runComposeUiTest {
        val f = StandaloneFixture()
        val screen = TestSink("tv", "TV", SinkState.ATTACHED)
        f.registry.register(screen)
        val viewModel = StandaloneViewModel(f.engine, f.registry, settings, null)
        var theme by mutableStateOf(ThemeMode.DARK)
        val pressed = mutableListOf<String>()
        var handler by mutableStateOf("first")
        setContent {
            AppTheme(themeMode = theme) {
                val name = handler
                Column {
                    LiveChip(f.engine, f.registry, settings, { pressed += "$name chip" }, providedViewModel = viewModel)
                    LiveBar(
                        engine = f.engine,
                        registry = f.registry,
                        settings = settings,
                        onCollapse = { pressed += "$name collapse" },
                        onOpenScreens = { pressed += "$name screens" },
                        providedViewModel = viewModel,
                    )
                }
            }
        }
        f.load("First slide", "Second slide", "Third slide")
        awaitThat { exists(StandaloneTags.LIVE_BAR) }
        click(StandaloneTags.LIVE_BAR_BLANK)
        awaitThat { f.engine.isBlank.value }

        theme = ThemeMode.LIGHT
        handler = "second"
        screen.publish(SinkStatus("tv", "TV", SinkState.DETACHED))
        waitForIdle()
        click(StandaloneTags.LIVE_CHIP)
        click(StandaloneTags.LIVE_BAR_COLLAPSE)
        click(StandaloneTags.LIVE_BAR_STATUS)
        assertEquals(listOf("second chip", "second collapse", "second screens"), pressed)

        click(StandaloneTags.LIVE_BAR_BLANK)
        click(StandaloneTags.LIVE_BAR_NEXT)
        awaitThat { f.engine.index.value == 1 }
        tagged(StandaloneTags.LIVE_BAR_PREV).assertIsEnabled()
        assertFalse(f.engine.isBlank.value)
    }

    @Test
    fun theLiveViewKeepsItsPlaceThroughAChangeOfTheme() = runComposeUiTest {
        val f = StandaloneFixture()
        val viewModel = StandaloneViewModel(f.engine, f.registry, settings, null)
        var theme by mutableStateOf(ThemeMode.DARK)
        setContent { AppTheme(themeMode = theme) { LiveViewContent(viewModel) } }
        awaitThat { exists(StandaloneTags.EMPTY_DECK) }
        f.load("First slide", "Second slide")
        awaitThat { exists(StandaloneTags.section(1)) }
        click(StandaloneTags.section(1))
        awaitThat { f.liveText == "Second slide" }

        theme = ThemeMode.LIGHT
        waitForIdle()

        assertEquals(1, f.engine.index.value)
        assertEquals("Second slide", f.liveText)
        assertFalse(exists(StandaloneTags.EMPTY_DECK))
    }

    @Test
    fun thePlaylistMarksWhateverIsPlayingNow() = runComposeUiTest {
        val output = FakeAudioOutput()
        val vm = MusicViewModel(musicLibrary(), output, presenter = null)
        var theme by mutableStateOf(ThemeMode.DARK)
        setContent { AppTheme(themeMode = theme) { MusicControls(vm) } }
        runOnIdle { vm.addFiles(listOf(pickedSong("one.mp3"), pickedSong("two.mp3"))) }
        awaitThat { exists(StandaloneTags.track("t1.mp3")) }

        click(StandaloneTags.MUSIC_PLAY)
        awaitThat { vm.state.value == MusicState.PLAYING }
        runOnIdle { output.finishTrack() }
        theme = ThemeMode.LIGHT
        waitForIdle()
        assertEquals("two", vm.current.value?.title)

        click(StandaloneTags.trackRemove("t1.mp3"))
        awaitThat { !exists(StandaloneTags.track("t1.mp3")) }
        assertFalse(exists(StandaloneTags.MUSIC_STOP), "removing what was playing stops it")
        click(StandaloneTags.trackRemove("t0.mp3"))
        awaitThat { !exists(StandaloneTags.MUSIC_PLAY) }
    }

    @Test
    fun aSavedLookOpensForEditingOnlyOnceItIsOnScreen() = runComposeUiTest {
        val warm = NamedTheme("Warm", SlideTheme(brandLine = "Warm"))
        var current by mutableStateOf(SlideTheme())
        var theme by mutableStateOf(ThemeMode.DARK)
        var edited = 0
        val deleted = mutableListOf<String>()
        setContent {
            AppTheme(themeMode = theme) {
                LookPresets(
                    presets = listOf(NamedTheme("Classic", SlideTheme())),
                    savedThemes = listOf(warm),
                    current = current,
                    onPreset = { current = it.theme },
                    onSaved = { current = it.theme },
                    onDeleteSaved = { deleted += it },
                    onEditSaved = { edited++ },
                )
            }
        }

        pressSaved("Warm")
        assertEquals(warm.theme, current)
        assertEquals(0, edited)

        theme = ThemeMode.LIGHT
        waitForIdle()
        pressSaved("Warm")
        assertEquals(1, edited)

        click(LookTags.preset("Classic"))
        awaitThat { current == SlideTheme() }
        click(LookTags.deleteTheme("Warm"))
        assertEquals(listOf("Warm"), deleted)
    }

    private fun ComposeUiTest.pressSaved(name: String) {
        click(LookTags.savedTheme(name))
        waitForIdle()
    }
}
