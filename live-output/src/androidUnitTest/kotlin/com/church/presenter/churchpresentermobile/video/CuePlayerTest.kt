package com.church.presenter.churchpresentermobile.video

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaPlayer
import android.view.SurfaceHolder
import android.widget.VideoView
import com.church.presenter.churchpresentermobile.model.VideoCue
import com.church.presenter.churchpresentermobile.model.VideoEndAction
import com.church.presenter.churchpresentermobile.ui.standalone.CuePlayer
import com.church.presenter.churchpresentermobile.ui.standalone.phoneOutput
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Lives outside the `ui` package on purpose: that package is the Compose UI
 * tests, excluded from the Android run, and this is plain logic over a mock.
 *
 * How the Android player follows the phone's transport, against a mocked
 * VideoView: what volume it plays at, whether it loops, when it seeks and to
 * where, and which speaker its sound goes to.
 */
class CuePlayerTest {

    private var now = 10_000L
    private val prepared = slot<MediaPlayer.OnPreparedListener>()
    private val completed = slot<MediaPlayer.OnCompletionListener>()
    private val failed = slot<MediaPlayer.OnErrorListener>()
    private val surfaceCallback = slot<SurfaceHolder.Callback>()
    private val holder = mockk<SurfaceHolder>(relaxed = true) {
        every { addCallback(capture(surfaceCallback)) } answers { }
    }
    private var position = 0
    private var playing = false
    private val speaker = device(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER)
    private val headphones = device(AudioDeviceInfo.TYPE_WIRED_HEADPHONES)
    private var outputs = arrayOf(speaker)
    private val audio = mockk<AudioManager> { every { getDevices(any()) } answers { outputs } }
    private val context = mockk<Context> { every { getSystemService(Context.AUDIO_SERVICE) } returns audio }
    private val player = mockk<MediaPlayer>(relaxed = true)
    private val view = mockk<VideoView>(relaxed = true) {
        every { setOnPreparedListener(capture(prepared)) } answers { }
        every { setOnCompletionListener(capture(completed)) } answers { }
        every { setOnErrorListener(capture(failed)) } answers { }
        every { holder } returns this@CuePlayerTest.holder
        every { currentPosition } answers { position }
        every { isPlaying } answers { playing }
        every { start() } answers { playing = true }
        every { pause() } answers { playing = false }
        every { context } returns this@CuePlayerTest.context
    }

    private fun device(type: Int) = mockk<AudioDeviceInfo> { every { this@mockk.type } returns type }

    private fun cuePlayer(sdk: Int = 34) = CuePlayer(clock = { now }, sdk = sdk).also { it.attach(view) }

    private fun CuePlayer.open(cue: VideoCue?, muted: Boolean = false, soundOnDevice: Boolean = false) {
        update(view, URL, cue, muted, soundOnDevice)
        prepared.captured.onPrepared(player)
    }

    @Test
    fun `a video from elsewhere plays muted and looping, as it always has`() {
        cuePlayer().open(cue = null)

        verify { player.isLooping = true }
        verify { player.setVolume(0f, 0f) }
        assertTrue(playing)
    }

    @Test
    fun `a cue sets the volume, and muting silences it`() {
        val cue = VideoCue(playing = true, volume = 0.6f, durationMs = 60_000L)
        cuePlayer().open(cue)
        verify { player.setVolume(0.6f, 0.6f) }

        cuePlayer().open(cue, muted = true)
        verify { player.setVolume(0f, 0f) }
    }

    @Test
    fun `only a looping cue loops`() {
        cuePlayer().open(VideoCue(endAction = VideoEndAction.LOOP))
        verify { player.isLooping = true }

        cuePlayer().open(VideoCue(endAction = VideoEndAction.BLACK))
        verify { player.isLooping = false }
    }

    @Test
    fun `opening the clip is allowed for when it starts`() {
        val p = cuePlayer()
        p.update(view, URL, VideoCue(playing = true, positionMs = 30_000L, durationMs = 60_000L), false, false)
        now += 1_500L // the time VideoView took to prepare
        prepared.captured.onPrepared(player)

        verify { view.seekTo(31_500) }
    }

    @Test
    fun `a player already close enough is left alone`() {
        position = 30_200
        cuePlayer().open(VideoCue(playing = true, positionMs = 30_000L, durationMs = 60_000L))

        verify(exactly = 0) { view.seekTo(any<Int>()) }
    }

    @Test
    fun `a paused cue pauses a playing clip`() {
        val p = cuePlayer()
        p.open(VideoCue(playing = true, durationMs = 60_000L))
        assertTrue(playing)

        p.update(view, URL, VideoCue(playing = false, durationMs = 60_000L, seq = 2), false, false)
        assertFalse(playing)
    }

    @Test
    fun `the same address is not reopened when only the cue changes`() {
        val p = cuePlayer()
        p.open(VideoCue(playing = true))
        p.update(view, URL, VideoCue(playing = true, volume = 0.3f, seq = 2), false, false)

        verify(exactly = 1) { view.setVideoURI(any()) }
    }

    @Test
    fun `drift is corrected only past the looser tolerance, and not straight after a seek`() {
        val p = cuePlayer()
        p.open(VideoCue(playing = true, positionMs = 0L, durationMs = 600_000L))
        position = 0
        now += 10_000L

        // 10s expected, 0s actual — but a seek just happened? No: none yet, so it corrects.
        p.correctDrift()
        verify(exactly = 1) { view.seekTo(10_000) }

        // Straight after that seek it is left to settle, however far off it looks.
        now += 1_000L
        p.correctDrift()
        verify(exactly = 1) { view.seekTo(any<Int>()) }

        // Settled, and within the looser tolerance: left alone.
        now += 6_000L
        position = 16_000
        p.correctDrift()
        verify(exactly = 1) { view.seekTo(any<Int>()) }
    }

    @Test
    fun `a detached or paused player is not corrected`() {
        val p = cuePlayer()
        p.open(VideoCue(playing = false, durationMs = 60_000L))
        now += 20_000L
        p.correctDrift()
        p.detach()
        p.correctDrift()

        verify(exactly = 0) { view.seekTo(any<Int>()) }
    }

    @Test
    fun `a playback error is claimed, so VideoView never shows its own dialog`() {
        // Unclaimed, VideoView opens an AlertDialog on the view's context, which on
        // the hall screen is a Presentation window and crashes the app.
        val p = cuePlayer()
        p.open(VideoCue(playing = true))
        assertTrue(failed.captured.onError(player, MediaPlayer.MEDIA_ERROR_UNKNOWN, 0))

        // The broken player is forgotten: drift correction no longer touches it.
        playing = true
        now += 60_000
        p.correctDrift()
        verify(exactly = 0) { view.seekTo(any<Int>()) }
    }

    @Test
    fun `a player released with its surface is not touched again`() {
        val p = cuePlayer()
        p.open(VideoCue(playing = true))
        surfaceCallback.captured.surfaceDestroyed(holder)

        // VideoView has released it; a setter on it would throw.
        every { player.isLooping = any() } throws IllegalStateException()
        p.update(view, URL, VideoCue(playing = true, seq = 2), false, false)
        verify(exactly = 1) { player.isLooping = any() }

        // The surface comes back with a fresh player, which is driven as usual.
        val reopened = mockk<MediaPlayer>(relaxed = true)
        prepared.captured.onPrepared(reopened)
        verify { reopened.isLooping = false }
    }

    @Test
    fun `a player that throws is dropped instead of crashing the frame`() {
        val p = cuePlayer()
        p.open(VideoCue(playing = true))
        every { player.isLooping = any() } throws IllegalStateException()

        p.update(view, URL, VideoCue(playing = true, seq = 2), false, false)
        p.update(view, URL, VideoCue(playing = true, seq = 3), false, false)

        // Tried once, failed, forgotten: the second cue does not try again.
        verify(exactly = 2) { player.isLooping = any() }
    }

    @Test
    fun `reaching the end goes to black only when asked to`() {
        var black = 0
        val p = cuePlayer().also { it.onEndedToBlack = { black++ } }
        p.open(VideoCue(endAction = VideoEndAction.HOLD))
        completed.captured.onCompletion(player)
        assertEquals(0, black)

        p.update(view, URL, VideoCue(endAction = VideoEndAction.BLACK, seq = 2), false, false)
        completed.captured.onCompletion(player)
        assertEquals(1, black)
    }

    @Test
    fun `phone sound goes to the phone's own speaker`() {
        cuePlayer().open(VideoCue(playing = true), soundOnDevice = true)

        verify { player.setPreferredDevice(speaker) }
    }

    @Test
    fun `phone sound prefers headphones when they are plugged in`() {
        outputs = arrayOf(speaker, headphones)
        cuePlayer().open(VideoCue(playing = true), soundOnDevice = true)

        verify { player.setPreferredDevice(headphones) }
        assertEquals(headphones, phoneOutput(outputs))
    }

    @Test
    fun `a silent preview is not kept on the phone's speaker`() {
        val p = cuePlayer()
        p.open(VideoCue(playing = true), muted = true, soundOnDevice = true)
        verify(exactly = 0) { player.setPreferredDevice(speaker) }

        p.update(view, URL, VideoCue(playing = true), false, true)
        verify(exactly = 1) { player.setPreferredDevice(speaker) }

        clearMocks(player, answers = false)
        p.update(view, URL, VideoCue(playing = true), true, true)
        verify { player.setPreferredDevice(null) }
        verify(exactly = 0) { player.setPreferredDevice(speaker) }
    }

    @Test
    fun `the hall screen's player follows the system's route`() {
        cuePlayer().open(VideoCue(playing = true), soundOnDevice = false)

        verify { player.setPreferredDevice(null) }
    }

    @Test
    fun `a blank address loads nothing`() {
        val p = cuePlayer()
        p.update(view, "", VideoCue(playing = true), false, false)

        verify(exactly = 0) { view.setVideoURI(any()) }
    }

    @Test
    fun `a video from elsewhere already playing is not restarted`() {
        playing = true
        cuePlayer().open(cue = null)

        verify(exactly = 0) { view.start() }
    }

    @Test
    fun `a cue before the clip has opened waits for it`() {
        val p = cuePlayer()
        p.update(view, URL, VideoCue(playing = true), false, false)
        p.correctDrift()

        verify(exactly = 0) { view.start() }
    }

    @Test
    fun `with no audio service the route is left alone`() {
        every { context.getSystemService(Context.AUDIO_SERVICE) } returns null
        cuePlayer().open(VideoCue(playing = true), soundOnDevice = true)

        verify(exactly = 0) { player.setPreferredDevice(any()) }
    }

    @Test
    fun `a looping clip is not dragged back across its seam`() {
        val p = cuePlayer()
        position = 29_000
        p.open(VideoCue(playing = true, positionMs = 29_000L, durationMs = 30_000L, endAction = VideoEndAction.LOOP))
        now += 8_000L // 37s in: 7s into the next pass
        position = 6_500 // the player looped on its own and is half a second behind
        p.correctDrift()

        verify(exactly = 0) { view.seekTo(any<Int>()) }
    }

    @Test
    fun `before Android 9 the route is left to the system`() {
        cuePlayer(sdk = 26).open(VideoCue(playing = true), soundOnDevice = true)

        verify(exactly = 0) { player.setPreferredDevice(any()) }
    }

    @Test
    fun `only a clip set to end on black asks for it`() {
        var blacked = 0
        val p = cuePlayer().also { it.onEndedToBlack = { blacked++ } }
        completed.captured.onCompletion(player)
        p.open(VideoCue(playing = true, durationMs = 60_000L, endAction = VideoEndAction.LOOP))
        completed.captured.onCompletion(player)
        assertEquals(0, blacked)

        p.open(VideoCue(playing = true, durationMs = 60_000L, endAction = VideoEndAction.BLACK))
        completed.captured.onCompletion(player)
        assertEquals(1, blacked)
    }

    @Test
    fun `nothing is sought while there is no cue or no player`() {
        val p = cuePlayer()
        p.correctDrift()
        p.update(view, URL, VideoCue(playing = true, positionMs = 20_000L, durationMs = 60_000L), false, false)
        p.correctDrift()

        verify(exactly = 0) { view.seekTo(any<Int>()) }
    }

    @Test
    fun `a surface coming or changing size leaves the player as it is`() {
        val p = cuePlayer()
        surfaceCallback.captured.surfaceCreated(holder)
        p.open(VideoCue(playing = true, volume = 0.5f, durationMs = 60_000L))
        surfaceCallback.captured.surfaceChanged(holder, 0, 1920, 1080)

        p.update(view, URL, VideoCue(playing = true, volume = 0.2f, durationMs = 60_000L), false, false)

        verify { player.setVolume(0.2f, 0.2f) }
    }

    @Test
    fun `with neither headphones nor a speaker the system chooses`() {
        assertEquals(null, phoneOutput(arrayOf(device(AudioDeviceInfo.TYPE_HDMI))))
    }

    @Test
    fun `a clip ending with nobody listening is harmless`() {
        cuePlayer().open(VideoCue(playing = true, durationMs = 60_000L, endAction = VideoEndAction.BLACK))

        completed.captured.onCompletion(player)

        verify(exactly = 0) { view.stopPlayback() }
    }

    @Test
    fun `a clip still starting is not corrected and one taken off the wall is not touched`() {
        val p = cuePlayer()
        val cue = VideoCue(playing = true, positionMs = 1_000L, durationMs = 60_000L)
        p.open(cue)
        playing = false
        now += 20_000L
        p.correctDrift()
        p.detach()
        p.update(view, URL, cue.copy(playing = false), false, false)

        verify(exactly = 1) { view.seekTo(any<Int>()) }
        verify(exactly = 0) { view.pause() }
    }

    private companion object {
        const val URL = "file:///data/videos/v1.mp4"
    }
}
