package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.LocalVideo
import com.church.presenter.churchpresentermobile.model.MirroringRoute
import com.church.presenter.churchpresentermobile.model.SlideKind
import com.church.presenter.churchpresentermobile.present.SinkState
import com.church.presenter.churchpresentermobile.present.SinkStatus
import com.church.presenter.churchpresentermobile.present.VideoTransport
import com.church.presenter.churchpresentermobile.present.cueFor
import com.church.presenter.churchpresentermobile.present.sink.EXTERNAL_DISPLAY_SINK_ID
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.ui.UiTags
import com.church.presenter.churchpresentermobile.ui.awaitThat
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.ui.exists
import com.church.presenter.churchpresentermobile.ui.isShowing
import com.church.presenter.churchpresentermobile.ui.tagged
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Screens coming and going, and the videos that go on them, while the operator is looking. */
@OptIn(ExperimentalTestApi::class)
class OutputsAndMediaChangingTest {

    private var theme by mutableStateOf(ThemeMode.DARK)

    private val owner = object : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
    }

    private val welcome = LocalVideo(id = "v1", title = "Welcome", fileName = "v1.mp4", durationMs = 180_000L)
    private val countdown = LocalVideo(id = "v2", title = "Countdown", fileName = "v2.mp4", durationMs = 300_000L)

    private fun ComposeUiTest.showThemed(content: @Composable () -> Unit) = setContent {
        AppTheme(themeMode = theme) {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) { content() }
        }
    }

    private fun browser(state: SinkState, detail: String? = null) = SinkStatus("browser", "Browser", state, detail)

    @Test
    fun theAddressIsShownOnlyWhileTheBrowserScreenIsServed() = runComposeUiTest {
        var sinks by mutableStateOf(emptyList<SinkStatus>())
        showThemed { OutputTargetsContent(sinks) }
        assertTrue(exists(StandaloneTags.OUTPUTS_EMPTY))

        sinks = listOf(browser(SinkState.ATTACHING))
        awaitThat { exists(StandaloneTags.sink("browser")) }
        assertFalse(exists(StandaloneTags.sinkUrl("browser")) || exists(StandaloneTags.OUTPUTS_EMPTY))

        sinks = listOf(browser(SinkState.ATTACHED, "http://192.168.1.50:8080"))
        awaitThat { exists(StandaloneTags.sinkUrl("browser")) }
        theme = ThemeMode.LIGHT
        sinks = listOf(browser(SinkState.ATTACHED, "http://10.0.0.7:8080"))
        awaitThat { isShowing("http://10.0.0.7:8080") }
        assertFalse(isShowing("192.168.1.50"), "an old address reaches nothing")

        sinks = listOf(browser(SinkState.ERROR, "port in use"))
        awaitThat { isShowing("port in use") }
        assertFalse(exists(StandaloneTags.sinkUrl("browser")))

        sinks = listOf(browser(SinkState.DETACHED, " "), SinkStatus(EXTERNAL_DISPLAY_SINK_ID, "TV"))
        awaitThat { exists(StandaloneTags.sink(EXTERNAL_DISPLAY_SINK_ID)) }
        assertFalse(isShowing("port in use"))
    }

    @Test
    fun theWayToMirrorFollowsWhatThePhoneCanDo() = runComposeUiTest {
        var route by mutableStateOf(MirroringRoute.CAST)
        var opens by mutableStateOf<String?>("first")
        val opened = mutableListOf<String>()
        showThemed {
            val name = opens
            MirroringGuidanceCard(route = route, onOpenSettings = if (name == null) null else ({ opened += name }))
        }
        opens = "second"
        theme = ThemeMode.LIGHT
        waitForIdle()
        onNode(hasClickAction()).performClick()
        assertEquals(listOf("second"), opened)

        route = MirroringRoute.AIRPLAY
        opens = null
        waitForIdle()
        onNode(hasClickAction()).assertDoesNotExist()
    }

    @Test
    fun theVideoListFollowsWhatIsLoadedAndWhoeverIsListening() = runComposeUiTest {
        var videos by mutableStateOf(emptyList<LocalVideo>())
        var loaded by mutableStateOf<String?>(null)
        var looping by mutableStateOf<String?>(null)
        var listener by mutableStateOf("first")
        val told = mutableListOf<String>()
        showThemed {
            val name = listener
            Column {
                LocalVideoListPane(
                    videos = videos,
                    loadedId = loaded,
                    loopingId = looping,
                    supported = true,
                    importProgress = null,
                    thumbnailPath = { null },
                    onSelect = { told += "$name select ${it.id}" },
                    onDelete = { told += "$name delete ${it.id}" },
                    onPicked = {},
                    onPickError = {},
                )
            }
        }
        assertTrue(exists(VideoTags.EMPTY))

        videos = listOf(welcome, countdown)
        awaitThat { exists(VideoTags.row("v2")) }
        loaded = "v2"
        looping = "v2"
        awaitThat { isShowing("∞") }
        theme = ThemeMode.LIGHT
        listener = "second"
        waitForIdle()

        click(VideoTags.row("v1"))
        click(VideoTags.delete("v2"))
        awaitThat { exists(VideoTags.DELETE_CONFIRM) }
        click(VideoTags.DELETE_CANCEL)
        awaitThat { !exists(VideoTags.DELETE_CONFIRM) }
        assertEquals(listOf("second select v1"), told, "a cancelled delete deletes nothing")

        click(VideoTags.delete("v2"))
        awaitThat { exists(VideoTags.DELETE_CONFIRM) }
        click(VideoTags.DELETE_CONFIRM)
        awaitThat { !exists(VideoTags.DELETE_CONFIRM) }
        assertEquals("second delete v2", told.last())

        looping = null
        videos = listOf(welcome.copy(title = "Welcome home"))
        awaitThat { isShowing("Welcome home") && !isShowing("∞") }
    }

    @Test
    fun noSecondVideoIsAddedWhileOneIsComingIn() = runComposeUiTest {
        var progress by mutableStateOf<Float?>(null)
        var supported by mutableStateOf(true)
        showThemed {
            Column {
                LocalVideoListPane(
                    videos = listOf(welcome),
                    loadedId = null,
                    loopingId = null,
                    supported = supported,
                    importProgress = progress,
                    thumbnailPath = { "/videos/${it.id}.jpg" },
                    onSelect = {},
                    onDelete = {},
                    onPicked = {},
                    onPickError = {},
                )
            }
        }
        tagged(VideoTags.ADD).assertIsEnabled()

        progress = 0.25f
        awaitThat { isShowing("25") }
        tagged(VideoTags.ADD).assertIsNotEnabled()
        progress = 0.5f
        theme = ThemeMode.LIGHT
        awaitThat { isShowing("50") }

        progress = null
        waitForIdle()
        tagged(VideoTags.ADD).assertIsEnabled()

        supported = false
        awaitThat { !exists(VideoTags.ADD) }
        assertFalse(exists(VideoTags.row("v1")))
    }

    @Test
    fun turningATabletKeepsTheVideoLoadedAndLive() = runComposeUiTest {
        val f = StandaloneFixture()
        val library = videoLibraryWith("Welcome", "Countdown")
        val transport = VideoTransport(clock = { 0L }).also {
            f.engine.videoCue = it::cueFor
            it.onChange = f.engine::refreshVideo
        }
        var twoPane by mutableStateOf(false)
        var settings = 0
        showThemed {
            Box(Modifier.size(1200.dp, 800.dp)) {
                LocalMediaScreen(library, transport, f.engine, twoPane = twoPane, onSettings = { settings++ })
            }
        }
        click(VideoTags.row("v0"))
        click(VideoTags.LIVE)
        awaitThat { f.engine.currentSlide.value.kind == SlideKind.VIDEO }

        twoPane = true
        theme = ThemeMode.LIGHT
        awaitThat { exists(UiTags.HEADER_SETTINGS) }
        click(UiTags.HEADER_SETTINGS)

        assertEquals(1, settings)
        assertEquals(SlideKind.VIDEO, f.engine.currentSlide.value.kind)
        assertEquals("v0", transport.state.value.video?.id)
    }

    @Test
    fun theDisplayPageOnItsOwnListsScreensAsTheyCome() = runComposeUiTest {
        val f = StandaloneFixture()
        val screen = TestSink("tv", "Hall TV", SinkState.DETACHED)
        showThemed {
            DisplaySettingsPage(
                engine = f.engine,
                registry = f.registry,
                settings = AppSettings(InMemorySettingsStorage()),
                photos = photoLibraryWith(1),
                videos = videoLibraryWith("Waves"),
            )
        }
        assertFalse(exists(StandaloneTags.sink("tv")))

        f.registry.register(screen)
        awaitThat { exists(StandaloneTags.sink("tv")) }
        theme = ThemeMode.LIGHT
        screen.publish(SinkStatus("tv", "Hall TV", SinkState.ATTACHED, "1080p"))
        f.registry.refreshStatuses()
        awaitThat { isShowing("1080p") }

        click(StandaloneTags.LOOK)
        awaitThat { exists(StandaloneTags.backdrop(1)) }
        click(StandaloneTags.backdrop(1))
        awaitThat { exists(StandaloneTags.BACKDROP_PHOTOS) }
        click(StandaloneTags.backdropPhoto("p0"))
        theme = ThemeMode.DARK
        click(StandaloneTags.backdrop(2))
        awaitThat { exists(StandaloneTags.BACKDROP_VIDEOS) && !exists(StandaloneTags.BACKDROP_PHOTOS) }
        click(StandaloneTags.backdropVideo("v0"))
        awaitThat { f.engine.backdropUrl.value?.endsWith("/v0.mp4") == true }
    }
}
