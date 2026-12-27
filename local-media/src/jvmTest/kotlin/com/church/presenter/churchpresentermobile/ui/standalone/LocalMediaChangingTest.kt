package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.church.presenter.churchpresentermobile.model.LocalVideo
import com.church.presenter.churchpresentermobile.model.SlideKind
import com.church.presenter.churchpresentermobile.present.AudioOutput
import com.church.presenter.churchpresentermobile.present.StandaloneEngine
import com.church.presenter.churchpresentermobile.present.VideoFiles
import com.church.presenter.churchpresentermobile.present.VideoLibrary
import com.church.presenter.churchpresentermobile.present.VideoTransport
import com.church.presenter.churchpresentermobile.present.VideoTransportState
import com.church.presenter.churchpresentermobile.present.cueFor
import com.church.presenter.churchpresentermobile.testutil.FakeAudioOutput
import com.church.presenter.churchpresentermobile.testutil.FakeMusicFiles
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
import com.church.presenter.churchpresentermobile.viewmodel.LocalMediaViewModel
import com.church.presenter.churchpresentermobile.viewmodel.LocalVideoStatus
import com.church.presenter.churchpresentermobile.viewmodel.MusicState
import com.church.presenter.churchpresentermobile.viewmodel.MusicViewModel
import com.church.presenter.churchpresentermobile.viewmodel.VideoAction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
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
        listener = "third"
        waitForIdle()
        click(VideoTags.DELETE_CONFIRM)
        awaitThat { !exists(VideoTags.DELETE_CONFIRM) }
        assertEquals("third delete v2", told.last(), "the question was open when the listener changed")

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

    @Test
    fun theMusicSectionKeepsItsPlayerAndIsNotThereWithoutOne() = runComposeUiTest {
        val output = FakeAudioOutput()
        var files by mutableStateOf<VideoFiles?>(null)
        var player by mutableStateOf<AudioOutput?>(output)
        var presenter by mutableStateOf<StandaloneEngine?>(null)
        var playlist: MusicViewModel? = null
        showThemed {
            MusicSection(files, player, presenter)
            if (files != null) playlist = viewModel(key = "music") { error("the section made no player") }
        }
        assertFalse(exists(LocalPhotosTags.MUSIC_ADD))

        files = FakeMusicFiles()
        awaitThat { exists(LocalPhotosTags.MUSIC_ADD) }
        assertFalse(exists(LocalPhotosTags.MUSIC_PLAY), "there is nothing to play yet")

        val first = playlist
        player = FakeAudioOutput()
        files = FakeMusicFiles()
        presenter = StandaloneFixture().engine
        waitForIdle()
        assertSame(first, playlist, "the music would stop if the playlist were made again")

        player = null
        awaitThat { !exists(LocalPhotosTags.MUSIC_ADD) }
        assertTrue(output.played.isEmpty())
    }

    @Test
    fun somethingElseChangingOnTheScreenLeavesTheMediaAsItWas() = runComposeUiTest {
        var engine by mutableStateOf(StandaloneFixture().engine)
        val photos = photoLibraryWith(1)
        val library = videoLibraryWith("Welcome")
        val transport = VideoTransport(clock = { 0L })
        var elsewhere by mutableStateOf("before")
        showThemed {
            Text(elsewhere)
            Column(Modifier.size(600.dp, 1600.dp)) {
                Box(Modifier.weight(1f)) { LocalMediaScreen(library, transport, engine) }
                Box(Modifier.weight(1f)) { LocalPhotosScreen(photos, engine) }
            }
        }
        onNodeWithTag(VideoTags.row("v0"), useUnmergedTree = true).performSemanticsAction(SemanticsActions.OnClick)
        awaitThat { transport.state.value.video?.id == "v0" }
        val loaded = transport.state.value.seq

        elsewhere = "after"
        awaitThat { isShowing("after") }
        engine = StandaloneFixture().engine
        waitForIdle()

        assertEquals(loaded, transport.state.value.seq, "the video was loaded again")
        assertTrue(exists(LocalPhotosTags.photo("p0")))
    }

    @Composable
    private fun Halves(
        videos: LocalMediaViewModel,
        library: VideoLibrary,
        schedule: (LocalVideo) -> Unit,
        music: MusicViewModel,
    ) {
        Column {
            LocalVideoList(videos, library, schedule, canCast = true)
            MusicControls(music)
        }
    }

    @Test
    fun theVideosAndTheMusicStayAsTheyAreWhileTheRestOfTheScreenChanges() = runComposeUiTest {
        val library = videoLibraryWith("Welcome", "Countdown")
        val transport = VideoTransport(clock = { 0L })
        val videos = LocalMediaViewModel(library, transport, StandaloneFixture().engine)
        val music = MusicViewModel(musicLibrary(), FakeAudioOutput(), presenter = null)
        var elsewhere by mutableStateOf("before")
        val scheduled = mutableListOf<String>()
        val schedule: (LocalVideo) -> Unit = { scheduled += it.id }
        showThemed {
            Column {
                Text(elsewhere)
                Halves(videos, library, schedule, music)
            }
        }
        runOnIdle { music.addFiles(listOf(pickedSong("one.mp3"))) }
        awaitThat { exists(LocalPhotosTags.track("t0.mp3")) }
        click(VideoTags.row("v0"))
        awaitThat { transport.state.value.video?.id == "v0" }
        runOnIdle { videos.onAction(VideoAction.ToggleLoop) }
        awaitThat { isShowing("∞") }

        elsewhere = "after"
        awaitThat { isShowing("after") }
        click(VideoTags.schedule("v1"))
        click(LocalPhotosTags.MUSIC_PLAY)
        awaitThat { exists(LocalPhotosTags.MUSIC_STOP) }

        assertEquals(listOf("v1"), scheduled)
        assertEquals("v0", transport.state.value.video?.id)
    }

    @Test
    fun whereTheFilePickerListsTheCameraRollAddVideoOpensItStraightAway() = runComposeUiTest {
        var progress by mutableStateOf<Float?>(null)
        var fixing by mutableStateOf<Float?>(null)
        var asks by mutableStateOf(false)
        showThemed {
            Column {
                AddVideoButton(progress, onPicked = {}, onPickError = {}, asksWhere = asks, fixProgress = fixing)
            }
        }
        click(VideoTags.ADD)
        waitForIdle()
        assertFalse(exists(VideoTags.ADD_FROM_PHOTOS))

        progress = 1f
        awaitThat { isShowing("100") }
        fixing = 0.4f
        awaitThat { isShowing("40") }
        tagged(VideoTags.ADD).assertIsNotEnabled()

        progress = null
        fixing = null
        asks = true
        waitForIdle()
        click(VideoTags.ADD)
        awaitThat { exists(VideoTags.ADD_FROM_PHOTOS) }
    }

    @Test
    fun closingThePickerWithNothingChosenAddsNothing() {
        val added = mutableListOf<String>()
        val answer = onlyWhenPicked { added += it.fileName }

        answer(null)
        answer(pickedSong("clip.mp4"))

        assertEquals(listOf("clip.mp4"), added)
    }

    @Test
    fun whatTheScheduleOpensIsShownEvenWhenNobodyAsksToBeTold() = runComposeUiTest {
        val library = videoLibraryWith("Welcome", "Countdown")
        val transport = VideoTransport(clock = { 0L })
        val engine = StandaloneFixture().engine
        val photos = photoLibraryWith(2)
        showThemed {
            Column(Modifier.size(600.dp, 1600.dp)) {
                Box(Modifier.weight(1f)) { LocalMediaScreen(library, transport, engine, openVideoId = "v1") }
                Box(Modifier.weight(1f)) { LocalPhotosScreen(photos, engine, openPhotoId = "p1") }
            }
        }

        awaitThat { transport.state.value.video?.id == "v1" }
        assertTrue(exists(LocalPhotosTags.photo("p1")))
        assertEquals(SlideKind.BLANK, engine.currentSlide.value.kind, "opening is not projecting")
    }
}
