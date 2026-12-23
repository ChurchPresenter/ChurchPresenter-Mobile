package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.MediaPlaybackState
import com.church.presenter.churchpresentermobile.network.MediaCastService
import com.church.presenter.churchpresentermobile.network.MediaPreview
import com.church.presenter.churchpresentermobile.network.PickedMediaFile
import com.church.presenter.churchpresentermobile.network.ServerEventService
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.viewmodel.MediaViewModel
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val VIDEO = "video"

/** A video uploaded from this phone, on the Media tab: played here until the desktop is live, then there. */
@OptIn(ExperimentalTestApi::class)
class MediaPreviewTest {

    private val ws = FakeWsSender()
    private val desktop = MutableStateFlow<MediaPlaybackState?>(null)
    private var now = 0L
    private val settings = AppSettings(InMemorySettingsStorage())
    private val vm = MediaViewModel(
        appSettings = settings,
        eventService = ServerEventService(settings),
        sender = ws,
        playbackState = desktop,
        serviceFactory = { s, w ->
            val answer = """{"ok":true,"path":"/media/clip.mp4","name":"Clip","mediaType":"local"}"""
            MediaCastService(s, w, HttpClient(MockEngine { respond(answer) }))
        },
        previewClock = { now },
    )

    /** The tab, with a one-minute video uploaded; one this phone can play when [playable]. */
    private fun ComposeUiTest.showUploaded(playable: Boolean = true) {
        showScreen {
            MediaScreen(vm, canUploadFiles = true, maxUploadMb = 200, videoPlayer = { _, _, _, modifier ->
                Box(modifier.testTag(VIDEO))
            })
        }
        val media = MediaPreview("file:///clip.mp4", 60_000L, ImageBitmap(16, 9))
        vm.uploadPicked(PickedMediaFile("clip.mp4", 1L, preview = { media.takeIf { playable } }) { _, _ -> })
        awaitThat { vm.uploaded.value != null && !vm.uploading.value }
        waitForIdle()
    }

    private fun live() = MediaPlaybackState(
        isLive = true,
        isLoaded = true,
        durationMs = 60_000L,
        source = "/media/clip.mp4",
    )

    @Test
    fun theFirstPictureHasAPlayButtonThatPlaysItHere() = runComposeUiTest {
        showUploaded()
        assertTrue(exists(UiTags.MEDIA_PICTURE))
        assertFalse(exists(VIDEO))

        click(UiTags.MEDIA_PLAY_OVERLAY)

        awaitThat { exists(VIDEO) }
        assertFalse(exists(UiTags.MEDIA_PLAY_OVERLAY))
        assertEquals(true, vm.preview.player.value?.isPlaying)
        assertTrue(ws.calls.isEmpty(), "the desktop is not told")
        vm.preview.pause()
    }

    @Test
    fun everyControlDrivesThePreviewUntilTheDesktopIsLive() = runComposeUiTest {
        showUploaded()
        val player = { vm.preview.player.value }

        vm.seekForward()
        assertEquals(10_000L, player()?.positionMs)
        vm.seekBackward()
        assertEquals(0L, player()?.positionMs)
        vm.seekTo(30_000L)
        assertEquals(30_000L, player()?.positionMs)
        vm.setVolume(0.5f)
        assertEquals(0.5f, player()?.volume)
        vm.muteToggle()
        assertEquals(true, player()?.muted)
        vm.stopPlayback()
        assertEquals(0L, player()?.positionMs)
        assertTrue(ws.calls.isEmpty())
    }

    @Test
    fun onceTheDesktopIsLiveTheControlsAreIts() = runComposeUiTest {
        showUploaded()
        desktop.value = live()
        waitForIdle()

        vm.playPause()

        awaitThat { ws.calls.isNotEmpty() }
        assertEquals(false, vm.preview.player.value?.isPlaying)
        assertTrue(exists(UiTags.MEDIA_PICTURE), "the picture follows the desktop")
    }

    @Test
    fun aFileThisPhoneCannotPlayHasNoEmptyBox() = runComposeUiTest {
        showUploaded(playable = false)

        assertFalse(exists(UiTags.MEDIA_PICTURE))
    }

    @Test
    fun theClockMovesWhileItPlaysHere() = runComposeUiTest {
        showUploaded()
        vm.playPause()

        now = 12_000L

        awaitThat { vm.preview.player.value?.positionMs == 12_000L }
        now = 60_000L
        awaitThat { vm.preview.player.value?.isPlaying == false }
    }

    @Test
    fun aSecondVideoTakesThePlaceOfTheFirst() = runComposeUiTest {
        showUploaded()
        vm.playPause()

        val next = MediaPreview("file:///next.mp4", 30_000L, ImageBitmap(16, 9))
        vm.uploadPicked(PickedMediaFile("next.mp4", 1L, preview = { next }) { _, _ -> })

        awaitThat { vm.preview.player.value?.durationMs == 30_000L }
        assertEquals(false, vm.preview.player.value?.isPlaying)
    }

    @Test
    fun goingLiveStopsThePreview() = runComposeUiTest {
        showUploaded()
        vm.playPause()

        vm.goLive()

        awaitThat { vm.preview.player.value?.isPlaying == false }
        assertEquals("/media/clip.mp4", vm.liveUrl.value)
    }

    @Test
    fun aVideoIsNotReadyUntilItsPictureHasBeenRead() = runComposeUiTest {
        val picture = CompletableDeferred<MediaPreview?>()
        showScreen { MediaScreen(vm, canUploadFiles = true, maxUploadMb = 200) }

        vm.uploadPicked(PickedMediaFile("clip.mp4", 1L, preview = { picture.await() }) { _, _ -> })
        awaitThat { vm.uploading.value }
        assertEquals(null, vm.uploaded.value)

        picture.complete(MediaPreview("file:///clip.mp4", 60_000L, ImageBitmap(16, 9)))

        awaitThat { vm.uploaded.value != null && !vm.uploading.value }
        assertEquals(60_000L, vm.preview.player.value?.durationMs)
    }
}
