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
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.church.presenter.churchpresentermobile.model.LocalVideo
import com.church.presenter.churchpresentermobile.model.SlideKind
import com.church.presenter.churchpresentermobile.present.VideoTransport
import com.church.presenter.churchpresentermobile.present.VideoTransportState
import com.church.presenter.churchpresentermobile.present.cueFor
import com.church.presenter.churchpresentermobile.testutil.FakeAudioOutput
import com.church.presenter.churchpresentermobile.testutil.musicLibrary
import com.church.presenter.churchpresentermobile.testutil.pickedSong
import com.church.presenter.churchpresentermobile.ui.UiTags
import com.church.presenter.churchpresentermobile.ui.awaitThat
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.ui.exists
import com.church.presenter.churchpresentermobile.ui.isShowing
import com.church.presenter.churchpresentermobile.ui.tagged
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import com.church.presenter.churchpresentermobile.viewmodel.LocalVideoStatus
import com.church.presenter.churchpresentermobile.viewmodel.MusicState
import com.church.presenter.churchpresentermobile.viewmodel.MusicViewModel
import com.church.presenter.churchpresentermobile.viewmodel.VideoAction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The videos and the playlist while the operator is looking: a change of theme, of video, of whoever listens. */
@OptIn(ExperimentalTestApi::class)
class LocalMediaChangingTest {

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

    @Test
    fun thePlaylistMarksWhateverIsPlayingNow() = runComposeUiTest {
        val output = FakeAudioOutput()
        val vm = MusicViewModel(musicLibrary(), output, presenter = null)
        setContent { AppTheme(themeMode = theme) { MusicControls(vm) } }
        runOnIdle { vm.addFiles(listOf(pickedSong("one.mp3"), pickedSong("two.mp3"))) }
        awaitThat { exists(LocalPhotosTags.track("t1.mp3")) }

        click(LocalPhotosTags.MUSIC_PLAY)
        awaitThat { vm.state.value == MusicState.PLAYING }
        runOnIdle { output.finishTrack() }
        theme = ThemeMode.LIGHT
        waitForIdle()
        assertEquals("two", vm.current.value?.title)

        click(LocalPhotosTags.trackRemove("t1.mp3"))
        awaitThat { !exists(LocalPhotosTags.track("t1.mp3")) }
        assertFalse(exists(LocalPhotosTags.MUSIC_STOP), "removing what was playing stops it")
        click(LocalPhotosTags.trackRemove("t0.mp3"))
        awaitThat { !exists(LocalPhotosTags.MUSIC_PLAY) }
    }
}
