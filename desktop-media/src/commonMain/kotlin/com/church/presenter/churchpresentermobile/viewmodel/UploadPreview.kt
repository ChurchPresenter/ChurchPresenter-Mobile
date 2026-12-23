package com.church.presenter.churchpresentermobile.viewmodel

import com.church.presenter.churchpresentermobile.model.LocalVideo
import com.church.presenter.churchpresentermobile.model.MediaPlaybackState
import com.church.presenter.churchpresentermobile.model.VideoCue
import com.church.presenter.churchpresentermobile.model.VideoEndAction
import com.church.presenter.churchpresentermobile.model.VideoSound
import com.church.presenter.churchpresentermobile.model.expectedPositionMs
import com.church.presenter.churchpresentermobile.network.MediaPreview
import com.church.presenter.churchpresentermobile.present.VIDEO_SKIP_MS
import com.church.presenter.churchpresentermobile.present.VideoTransport
import com.church.presenter.churchpresentermobile.present.cue
import com.church.presenter.churchpresentermobile.present.pause
import com.church.presenter.churchpresentermobile.present.skip
import com.church.presenter.churchpresentermobile.present.stop
import com.church.presenter.churchpresentermobile.present.togglePlay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

/** How far the desktop may be from the picture here before the picture is moved, playing and paused. */
private const val FOLLOW_TOLERANCE_MS = 1_500L
private const val FOLLOW_PAUSED_TOLERANCE_MS = 300L

/**
 * The uploaded video, played on this phone from the file it was sent from.
 *
 * Until the desktop is live this is a player of its own, for checking the clip before the room sees
 * it. While the desktop shows the video, the picture here only follows it.
 *
 * @param clock Milliseconds that never go back.
 */
class UploadPreview(private val clock: () -> Long) {

    private val transport = VideoTransport(clock)
    private var upload: UploadedMedia? = null
    private var following: VideoCue? = null
    private var followingSince = 0L

    /** The file to play, or null when the upload has no picture. */
    private val _media = MutableStateFlow<MediaPreview?>(null)
    val media = _media.asStateFlow()

    /** This phone's own player, described as the desktop describes its own. */
    private val _player = MutableStateFlow<MediaPlaybackState?>(null)
    val player = _player.asStateFlow()

    /** What the picture should be doing. */
    private val _cue = MutableStateFlow<VideoCue?>(null)
    val cue = _cue.asStateFlow()

    init {
        transport.onChange = ::changed
    }

    fun load(upload: UploadedMedia, media: MediaPreview?) {
        this.upload = upload
        following = null
        _media.value = media
        if (media == null) {
            transport.unload()
            _player.value = null
            _cue.value = null
            return
        }
        // The last frame stays up at the end, as a preview has no room to leave dark.
        transport.setEndAction(VideoEndAction.HOLD)
        transport.load(LocalVideo(upload.path, upload.title, upload.path, durationMs = media.durationMs), media.url)
    }

    /** Hears what the desktop is playing, and keeps the picture with it when that is this upload. */
    fun follow(desktop: MediaPlaybackState?) {
        val current = upload ?: return
        if (_media.value == null) return
        if (desktop == null || !desktop.isShowing(current)) {
            if (following != null) {
                following = null
                changed()
            }
            return
        }
        if (transport.state.value.playing) transport.pause()
        val last = following
        // The same cue while the two agree: a new one with every report would keep the picture seeking.
        if (last != null && last.agreesWith(desktop, clock() - followingSince)) return
        val next = VideoCue(
            playing = desktop.isPlaying,
            positionMs = desktop.positionMs,
            durationMs = desktop.durationMs,
            seq = (_cue.value?.seq ?: 0L) + 1,
            endAction = VideoEndAction.HOLD,
            muted = true,
        )
        following = next
        followingSince = clock()
        _cue.value = next
    }

    /** Moves the shown position on, and notices the end. Called on a timer while [player] plays. */
    fun tick() {
        if (!transport.checkEnded()) report()
    }

    fun togglePlay() = transport.togglePlay()
    fun pause() {
        if (transport.state.value.playing) transport.pause()
    }
    fun stop() = transport.stop()
    fun back() = transport.skip(-VIDEO_SKIP_MS)
    fun forward() = transport.skip(VIDEO_SKIP_MS)
    fun seekTo(positionMs: Long) = transport.seekTo(positionMs)
    fun setVolume(volume: Float) = transport.setVolume(volume)
    fun toggleMute() = transport.setSound(
        if (transport.state.value.sound == VideoSound.OFF) VideoSound.HALL else VideoSound.OFF,
    )

    private fun changed() {
        report()
        if (following == null && transport.state.value.isLoaded) _cue.value = transport.cue()
    }

    private fun report() {
        val state = transport.state.value
        val current = upload
        _player.value = if (!state.isLoaded || current == null) {
            null
        } else {
            MediaPlaybackState(
                isLoaded = true,
                isPlaying = state.playing,
                title = current.title,
                positionMs = transport.positionMs(),
                durationMs = state.durationMs,
                volume = state.volume,
                muted = state.sound == VideoSound.OFF,
                mediaType = current.mediaType,
                source = current.path,
            )
        }
    }
}

private fun VideoCue.agreesWith(desktop: MediaPlaybackState, elapsedMs: Long): Boolean {
    val tolerance = if (playing) FOLLOW_TOLERANCE_MS else FOLLOW_PAUSED_TOLERANCE_MS
    return playing == desktop.isPlaying && durationMs == desktop.durationMs &&
        abs(expectedPositionMs(this, elapsedMs) - desktop.positionMs) <= tolerance
}

/** Whether the room is seeing [upload]: the desktop names every upload differently, so the name settles it. */
internal fun MediaPlaybackState.isShowing(upload: UploadedMedia): Boolean =
    isLive && isLoaded && source.isNotBlank() && fileNameOf(source) == fileNameOf(upload.path)

/** The desktop may be a Windows computer, so either slash. */
private fun fileNameOf(path: String): String = path.substringAfterLast('/').substringAfterLast('\\')

/**
 * Whether the player shows, and its controls drive, the preview on this phone: an upload is chosen and
 * the desktop is not live. Once it is live, they are the desktop's.
 */
internal fun previewsHere(
    preview: MediaPlaybackState?,
    playback: MediaPlaybackState?,
    source: MediaSource,
): Boolean {
    if (preview == null || source != MediaSource.UPLOAD) return false
    return playback?.isLive != true
}
