package com.church.presenter.churchpresentermobile.viewmodel

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.colorspace.ColorSpace
import com.church.presenter.churchpresentermobile.model.MediaPlaybackState
import com.church.presenter.churchpresentermobile.network.MediaPreview
import com.church.presenter.churchpresentermobile.present.stop
import com.church.presenter.churchpresentermobile.present.togglePlay
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** The uploaded video on this phone: a player of its own until the room sees it, then a follower. */
class UploadPreviewTest {

    /** Never drawn here; the tests have no graphics on every target. */
    private object NoPicture : ImageBitmap {
        override val width = 1
        override val height = 1
        override val colorSpace: ColorSpace get() = throw UnsupportedOperationException()
        override val hasAlpha = false
        override val config: ImageBitmapConfig get() = throw UnsupportedOperationException()
        override fun prepareToDraw() = Unit
        override fun readPixels(
            buffer: IntArray,
            startX: Int,
            startY: Int,
            width: Int,
            height: Int,
            bufferOffset: Int,
            stride: Int,
        ) = Unit
    }

    private var now = 0L
    private val clip = UploadedMedia("/media/clip.mp4", "Baptism clip", "local")
    private val preview = UploadPreview { now }
    private val file = MediaPreview("file:///clip.mp4", durationMs = 60_000L, still = NoPicture)

    private fun desktop(
        positionMs: Long = 0L,
        playing: Boolean = true,
        live: Boolean = true,
        source: String = "C:\\media\\clip.mp4",
    ) = MediaPlaybackState(
        isLive = live,
        isLoaded = true,
        isPlaying = playing,
        durationMs = 60_000L,
        positionMs = positionMs,
        source = source,
    )

    @Test
    fun aLoadedVideoWaitsAtItsStart() {
        preview.load(clip, file)

        val player = assertNotNull(preview.player.value)
        assertEquals("Baptism clip", player.title)
        assertEquals(60_000L, player.durationMs)
        assertFalse(player.isPlaying)
    }

    @Test
    fun anUploadWithNoPictureTakesTheLastOneAway() {
        preview.load(clip, file)

        preview.load(UploadedMedia("/media/song.mp3", "Song", "local"), null)

        assertNull(preview.media.value)
        assertNull(preview.player.value)
        assertNull(preview.cue.value)
    }

    @Test
    fun itsPositionMovesOnWhileItPlaysAndStopsAtTheEnd() {
        preview.load(clip, file)
        preview.transport.togglePlay()

        now = 10_000L
        preview.tick()
        assertEquals(10_000L, preview.player.value?.positionMs)

        now = 61_000L
        preview.tick()
        assertEquals(false, preview.player.value?.isPlaying)
    }

    @Test
    fun pausingKeepsTheSpotAndStoppingGoesBack() {
        preview.load(clip, file)
        preview.transport.togglePlay()
        now = 10_000L

        preview.pause()
        preview.pause()
        assertEquals(10_000L, preview.player.value?.positionMs)

        preview.transport.stop()
        assertEquals(0L, preview.player.value?.positionMs)
    }

    @Test
    fun muteTurnsTheSoundOffAndOn() {
        preview.load(clip, file)
        val before = preview.player.value?.muted

        preview.toggleMute()
        assertNotEquals(before, preview.player.value?.muted)

        preview.toggleMute()
        assertEquals(before, preview.player.value?.muted)
    }

    @Test
    fun whileTheRoomSeesItThePictureGoesWithTheDesktopWithoutSound() {
        preview.load(clip, file)
        preview.transport.togglePlay()

        preview.follow(desktop(positionMs = 20_000L))

        val cue = assertNotNull(preview.cue.value)
        assertEquals(20_000L, cue.positionMs)
        assertTrue(cue.playing && cue.muted)
        assertEquals(false, preview.player.value?.isPlaying)
    }

    @Test
    fun aReportThatAgreesDoesNotMoveThePicture() {
        preview.load(clip, file)
        preview.follow(desktop(positionMs = 20_000L))
        val cue = preview.cue.value

        now = 5_000L
        preview.follow(desktop(positionMs = 25_200L))
        assertSame(cue, preview.cue.value)

        preview.follow(desktop(positionMs = 40_000L))
        assertEquals(40_000L, preview.cue.value?.positionMs)

        preview.follow(desktop(positionMs = 40_000L, playing = false))
        assertEquals(false, preview.cue.value?.playing)
    }

    @Test
    fun onceTheRoomSeesSomethingElseThePreviewIsItsOwnAgain() {
        preview.load(clip, file)
        preview.follow(desktop(positionMs = 20_000L))

        preview.follow(desktop(source = "/media/other.mp4"))

        assertEquals(0L, preview.cue.value?.positionMs)
        assertEquals(false, preview.cue.value?.playing)
        preview.follow(null)
        assertEquals(0L, preview.cue.value?.positionMs)
    }

    @Test
    fun withNothingToPlayTheDesktopIsIgnored() {
        preview.follow(desktop())
        assertNull(preview.cue.value)

        preview.load(clip, null)
        preview.follow(desktop())
        assertNull(preview.cue.value)
    }

    @Test
    fun theControlsAreThePreviewsUntilTheDesktopIsLive() {
        preview.load(clip, file)
        val player = preview.player.value

        assertTrue(previewsHere(player, null, MediaSource.UPLOAD))
        assertTrue(previewsHere(player, desktop(live = false), MediaSource.UPLOAD))
        assertFalse(previewsHere(player, desktop(), MediaSource.UPLOAD))
        assertFalse(previewsHere(player, null, MediaSource.URL))
        assertFalse(previewsHere(null, null, MediaSource.UPLOAD))
    }

    @Test
    fun onlyThisUploadLiveOnTheDesktopCounts() {
        assertTrue(desktop().isShowing(clip))
        assertFalse(desktop(live = false).isShowing(clip))
        assertFalse(desktop().copy(isLoaded = false).isShowing(clip))
        assertFalse(desktop(source = "").isShowing(clip))
        assertFalse(desktop(source = "/media/other.mp4").isShowing(clip))
    }
}
