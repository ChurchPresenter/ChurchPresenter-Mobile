package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.LocalVideo
import com.church.presenter.churchpresentermobile.present.FakeVideoFiles
import com.church.presenter.churchpresentermobile.present.SinkRegistry
import com.church.presenter.churchpresentermobile.present.StandaloneEngine
import com.church.presenter.churchpresentermobile.present.VIDEO_INDEX_FILE
import com.church.presenter.churchpresentermobile.present.VideoFiles
import com.church.presenter.churchpresentermobile.present.VideoLibrary
import com.church.presenter.churchpresentermobile.present.VideoProbe
import com.church.presenter.churchpresentermobile.present.VideoTransport
import com.church.presenter.churchpresentermobile.testutil.InMemoryFileStorage
import com.church.presenter.churchpresentermobile.ui.awaitThat
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.ui.exists
import com.church.presenter.churchpresentermobile.ui.showScreen
import com.church.presenter.churchpresentermobile.ui.tagged
import com.church.presenter.churchpresentermobile.viewmodel.LocalMediaViewModel
import com.church.presenter.churchpresentermobile.viewmodel.VideoAction
import com.church.presenter.churchpresentermobile.viewmodel.open
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** "Fix sideways video": there for the videos that need it, on a phone that can cast, and nowhere else. */
@OptIn(ExperimentalTestApi::class)
class FixSidewaysTest {

    private val stored = FakeVideoFiles()
    private var converts = true
    private val files = object : VideoFiles by stored {
        override val canStandUp = true
        override suspend fun standUp(name: String, target: String, onProgress: (Float) -> Unit) {
            check(converts) { "no encoder" }
            stored.files[target] = ByteArray(3)
        }

        override suspend fun probe(name: String, thumbName: String) = VideoProbe(1_000L, 1920, 1080)
    }

    private fun library(video: LocalVideo): VideoLibrary {
        val store = InMemoryFileStorage()
        stored.files[video.fileName] = ByteArray(5)
        store.write(VIDEO_INDEX_FILE, Json.encodeToString(ListSerializer(LocalVideo.serializer()), listOf(video)))
        return VideoLibrary(files, store, newId = { "new" }, now = { 0L }).also {
            it.load()
            it.serveFrom("http://192.168.1.20:8766")
        }
    }

    private fun ComposeUiTest.showVideo(width: Int, height: Int, canCast: Boolean): VideoLibrary {
        val library = library(LocalVideo("v1", "Baptism", "v1.mp4", width = width, height = height))
        val engine = StandaloneEngine(MutableStateFlow(AppMode.STANDALONE), SinkRegistry()) { }
        val transport = VideoTransport(clock = { 0L })
        val viewModel = LocalMediaViewModel(library, transport, engine)
        viewModel.open("v1")
        showScreen { LocalMediaScreen(library, transport, engine, canCast = canCast, providedViewModel = viewModel) }
        return library
    }

    @Test
    fun anUprightVideoIsFixedWithNothingPressed() = runComposeUiTest {
        val library = showVideo(width = 1080, height = 1920, canCast = true)

        awaitThat { library.videos.value.single().fileName == "v1-wide.mp4" }
        awaitThat { !exists(VideoTags.FIX_SIDEWAYS) }
    }

    @Test
    fun pressingItTriesAgainAndTheButtonGoesAway() = runComposeUiTest {
        converts = false
        val library = showVideo(width = 1080, height = 1920, canCast = true)
        awaitThat { exists(VideoTags.FIX_SIDEWAYS) }
        converts = true

        click(VideoTags.FIX_SIDEWAYS)

        awaitThat { !exists(VideoTags.FIX_SIDEWAYS) }
        assertEquals("v1-wide.mp4", library.videos.value.single().fileName)
    }

    @Test
    fun aWideVideoHasNothingToFix() = runComposeUiTest {
        showVideo(width = 1920, height = 1080, canCast = true)

        assertFalse(exists(VideoTags.FIX_SIDEWAYS))
    }

    @Test
    fun aPhoneThatCannotCastDoesNotOfferIt() = runComposeUiTest {
        showVideo(width = 1080, height = 1920, canCast = false)

        assertFalse(exists(VideoTags.FIX_SIDEWAYS))
    }

    @Test
    fun theButtonFollowsTheVideoAndWhetherThePhoneCanCast() = runComposeUiTest {
        converts = false
        val upright = LocalVideo("v1", "Baptism", "v1.mp4", width = 1080, height = 1920)
        val library = library(upright)
        val engine = StandaloneEngine(MutableStateFlow(AppMode.STANDALONE), SinkRegistry()) { }
        val transport = VideoTransport(clock = { 0L })
        val viewModel = LocalMediaViewModel(library, transport, engine)
        var canCast by mutableStateOf(false)
        var phoneSound by mutableStateOf(true)
        var schedule by mutableStateOf<((LocalVideo) -> Unit)?>(null)
        showScreen {
            LocalMediaScreen(
                library,
                transport,
                engine,
                onAddToSchedule = schedule,
                phoneSoundAvailable = phoneSound,
                canCast = canCast,
                providedViewModel = viewModel,
            )
        }
        assertFalse(exists(VideoTags.FIX_SIDEWAYS), "nothing is loaded")

        canCast = true
        waitForIdle()
        assertFalse(exists(VideoTags.FIX_SIDEWAYS), "still nothing is loaded")
        click(VideoTags.row("v1"))
        awaitThat { exists(VideoTags.FIX_SIDEWAYS) }

        schedule = {}
        phoneSound = false
        viewModel.onAction(VideoAction.ToggleLoop)
        waitForIdle()
        assertTrue(exists(VideoTags.FIX_SIDEWAYS))

        canCast = false
        awaitThat { !exists(VideoTags.FIX_SIDEWAYS) }
    }

    @Test
    fun theScreenFollowsWhicheverListItIsGiven() = runComposeUiTest {
        converts = false
        val engine = StandaloneEngine(MutableStateFlow(AppMode.STANDALONE), SinkRegistry()) { }
        val transport = VideoTransport(clock = { 0L })
        val libraries = listOf("v1", "v2").map { id ->
            library(LocalVideo(id, "Video $id", "$id.mp4", width = 1080, height = 1920))
        }
        val players = libraries.map { LocalMediaViewModel(it, transport, engine) }
        var shown by mutableStateOf(0)
        var opening by mutableStateOf<String?>(null)
        var opened = 0
        showScreen {
            LocalMediaScreen(
                libraries[shown],
                transport,
                engine,
                openVideoId = opening,
                onVideoOpened = { opened++ },
                canCast = shown == 1,
                providedViewModel = players[shown],
            )
        }
        assertTrue(exists(VideoTags.row("v1")))

        shown = 1
        awaitThat { exists(VideoTags.row("v2")) && !exists(VideoTags.row("v1")) }
        opening = "v2"
        awaitThat { opened == 1 }
        awaitThat { exists(VideoTags.FIX_SIDEWAYS) }

        assertEquals("v2", transport.state.value.video?.id)
        players[1].showMessage("Something happened")
        awaitThat { players[1].message.value == null }
    }

    @Test
    fun whileItWorksItCannotBePressedAgain() = runComposeUiTest {
        showScreen { FixSidewaysButton(progress = 0.4f, onFix = {}) }

        assertTrue(exists(VideoTags.FIX_SIDEWAYS))
        tagged(VideoTags.FIX_SIDEWAYS).assertIsNotEnabled()
    }
}
