package com.church.presenter.churchpresentermobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.MediaItemPayload
import com.church.presenter.churchpresentermobile.model.MediaPlaybackState
import com.church.presenter.churchpresentermobile.model.domainOf
import com.church.presenter.churchpresentermobile.model.normalizeUrl
import com.church.presenter.churchpresentermobile.network.MediaCastService
import com.church.presenter.churchpresentermobile.network.MediaPreview
import com.church.presenter.churchpresentermobile.network.PickedMediaFile
import com.church.presenter.churchpresentermobile.network.ServerEventService
import com.church.presenter.churchpresentermobile.network.WsSender
import com.church.presenter.churchpresentermobile.present.VIDEO_SKIP_MS
import com.church.presenter.churchpresentermobile.present.skip
import com.church.presenter.churchpresentermobile.present.stop
import com.church.presenter.churchpresentermobile.present.togglePlay
import com.church.presenter.churchpresentermobile.util.Logger
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.time.TimeSource

private const val TAG = "MediaViewModel"

/** A file uploaded from this device and saved on the desktop, ready to project. */
data class UploadedMedia(val path: String, val title: String, val mediaType: String)

/** How often the preview's clock moves while it plays. */
private const val PREVIEW_TICK_MS = 250L

private fun monotonicClock(): () -> Long {
    val start = TimeSource.Monotonic.markNow()
    return { start.elapsedNow().inWholeMilliseconds }
}

/** Which source the Go Live / Add-to-Schedule actions will send. */
enum class MediaSource { URL, UPLOAD }

/** Guesses a friendly title from a media URL (its file name, sans query/extension). */
fun mediaTitleFrom(url: String): String {
    val clean = url.trim().substringBefore('?').substringBefore('#').trimEnd('/')
    val file = clean.substringAfterLast('/')
    val name = file.substringBeforeLast('.', file)
    return name.replace('_', ' ').replace('-', ' ').trim().ifBlank { domainOf(url).ifBlank { url } }
}

/** Coarse media-kind guess from the URL extension, for the "Video · …" subtitle.
 *  Kept in sync with the desktop player's supported formats. */
fun mediaKindFrom(url: String): String {
    val ext = url.trim().substringBefore('?').substringAfterLast('.', "").lowercase()
    return when (ext) {
        "mp3", "wav", "flac", "aac", "ogg", "wma", "m4a", "aiff", "opus" -> "Audio"
        "mp4", "mov", "avi", "mkv", "wmv", "flv", "webm", "m4v" -> "Video"
        else -> "Media"
    }
}

/**
 * @param eventService The persistent WebSocket, used here for the inbound
 *   `media_state_changed` push event.
 * @param sender Where outbound transport actions go. Defaults to [eventService];
 *   [com.church.presenter.churchpresentermobile.App] passes a
 *   [com.church.presenter.churchpresentermobile.present.ProjectionRouter].
 */
class MediaViewModel(
    private val appSettings: AppSettings,
    private val eventService: ServerEventService,
    sender: WsSender = eventService,
    /**
     * What the desktop reports it is playing. Defaults to the socket's own feed;
     * injectable so tests can drive the fallback in [buildPayload], where an
     * empty composer sends whatever is already loaded over there.
     */
    playbackState: StateFlow<MediaPlaybackState?> = eventService.mediaState,
    /**
     * Builds the service this screen talks to. Injectable for the same reason
     * [playbackState] is: an upload is an HTTP request with a progress callback,
     * and everything this ViewModel does with the result — the title it falls
     * back to, the message it shows, the flags it lowers again — is worth
     * checking without a desktop on the other end.
     */
    serviceFactory: (AppSettings, WsSender) -> MediaCastService = { s, w -> MediaCastService(s, w) },
    previewClock: () -> Long = monotonicClock(),
) : ViewModel() {

    private val service = serviceFactory(appSettings, sender)

    /** Whether Go Live / Add to Schedule will send a URL or an uploaded local file. */
    private val _source = MutableStateFlow(MediaSource.URL)
    val source = _source.asStateFlow()

    private val _url = MutableStateFlow("")
    val url = _url.asStateFlow()

    /** A file uploaded from this device, ready to send as a local media item (null = none). */
    private val _uploaded = MutableStateFlow<UploadedMedia?>(null)
    val uploaded = _uploaded.asStateFlow()

    /** The uploaded video, to be played on this phone. */
    val preview = UploadPreview(previewClock)
    private var previewJob: Job? = null

    /** True while an upload is in flight. */
    private val _uploading = MutableStateFlow(false)
    val uploading = _uploading.asStateFlow()

    /** Upload progress 0f‑1f while [uploading] is true. */
    private val _uploadProgress = MutableStateFlow(0f)
    val uploadProgress = _uploadProgress.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    /** Live desktop media-player state (title, position, playing…) — null until first reported. */
    val playback = playbackState

    /** Full URL of whatever was last sent live — drives the "ON SCREEN" badge. */
    private val _liveUrl = MutableStateFlow<String?>(null)
    val liveUrl = _liveUrl.asStateFlow()

    fun setSource(value: MediaSource) { _source.value = value }

    fun setUrl(value: String) { _url.value = value }

    fun clearMessage() { _message.value = null }

    /** Surfaces a transient message (e.g. a file-picker error) in the UI snackbar. */
    fun showMessage(text: String) { _message.value = text }

    /** Streams a picked file to the desktop, then holds it ready to Go Live / Add to Schedule. */
    fun uploadPicked(picked: PickedMediaFile) {
        viewModelScope.launch {
            _uploading.value = true
            _uploadProgress.value = 0f
            val media = picked.preview?.invoke()
            service.uploadMedia(picked) { p -> _uploadProgress.value = p }.fold(
                onSuccess = { resp ->
                    val upload = UploadedMedia(
                        path = resp.path,
                        title = resp.name.ifBlank { mediaTitleFrom(picked.fileName) },
                        mediaType = resp.mediaType,
                    )
                    _uploaded.value = upload
                    openPreview(upload, media)
                    _source.value = MediaSource.UPLOAD
                    _message.value = "Uploaded — ready to go live"
                },
                onFailure = { e ->
                    Logger.e(TAG, "uploadMedia failed: ${e.message}", e)
                    _message.value = e.message ?: "Upload failed"
                },
            )
            _uploading.value = false
        }
    }

    /** Puts the uploaded video in the preview, and keeps it with the desktop once that has it. */
    private fun openPreview(upload: UploadedMedia, media: MediaPreview?) {
        previewJob?.cancel()
        preview.load(upload, media)
        if (media == null) return
        previewJob = viewModelScope.launch {
            launch { playback.collect(preview::follow) }
            preview.player.map { it?.isPlaying == true }.distinctUntilChanged().collectLatest { playing ->
                while (playing) {
                    delay(PREVIEW_TICK_MS)
                    preview.tick()
                }
            }
        }
    }

    /** What is composed here, else what the desktop already has loaded, else null and a message saying why. */
    private fun buildPayload(): MediaItemPayload? {
        val payload = composedPayload() ?: loadedPayload()
        if (payload == null) {
            val fromFile = _source.value == MediaSource.UPLOAD
            _message.value = if (fromFile) "Upload a file first" else "Enter a media URL first"
        }
        return payload
    }

    /** The uploaded file or the typed URL, whichever is being used. */
    private fun composedPayload(): MediaItemPayload? = when (_source.value) {
        MediaSource.UPLOAD -> _uploaded.value?.let { up ->
            MediaItemPayload(id = "", mediaUrl = up.path, mediaTitle = up.title, mediaType = up.mediaType)
        }
        MediaSource.URL -> normalizeUrl(_url.value).takeIf { it.isNotBlank() }?.let { full ->
            MediaItemPayload(id = "", mediaUrl = full, mediaTitle = mediaTitleFrom(full), mediaType = "url")
        }
    }

    private fun loadedPayload(): MediaItemPayload? =
        playback.value?.takeIf { it.isLoaded && it.source.isNotBlank() }?.let { live ->
            MediaItemPayload(
                id = "",
                mediaUrl = live.source,
                mediaTitle = live.title.ifBlank { mediaTitleFrom(live.source) },
                mediaType = live.mediaType.ifBlank { "url" },
            )
        }

    fun goLive() = send(service::goLive, sent = "Live", failed = "Failed to go live") {
        _liveUrl.value = it.mediaUrl
        preview.pause()
    }

    fun addToSchedule() = send(service::addToSchedule, sent = "Added to schedule", failed = "Failed to add to schedule")

    /** Sends what is composed through [action], then says [sent], or why not: the desktop's reason, else [failed]. */
    private fun send(
        action: suspend (MediaItemPayload) -> Result<Unit>,
        sent: String,
        failed: String,
        onSent: (MediaItemPayload) -> Unit = {},
    ) {
        val payload = buildPayload() ?: return
        viewModelScope.launch {
            action(payload).fold(
                onSuccess = {
                    onSent(payload)
                    _message.value = sent
                },
                onFailure = { e ->
                    Logger.e(TAG, "$failed: ${e.message}", e)
                    _message.value = e.message ?: failed
                },
            )
        }
    }

    fun clearScreen() {
        viewModelScope.launch {
            service.clearScreen().fold(
                onSuccess = {
                    _liveUrl.value = null
                    _message.value = "Cleared"
                },
                onFailure = { e ->
                    Logger.e(TAG, "clearScreen failed: ${e.message}", e)
                    _message.value = e.message ?: "Failed to clear"
                },
            )
        }
    }

    // ── Transport controls: they drive the video being shown. The preview's own player answers at
    // once; the desktop echoes updated state back via [playback]. ──

    fun playPause() = drive(preview.transport::togglePlay, service::playPause)
    fun stopPlayback() = drive(preview.transport::stop, service::stop)
    fun seekForward() = drive({ preview.transport.skip(VIDEO_SKIP_MS) }, service::seekForward)
    fun seekBackward() = drive({ preview.transport.skip(-VIDEO_SKIP_MS) }, service::seekBackward)
    fun seekTo(positionMs: Long) = drive({ preview.transport.seekTo(positionMs) }, { service.seekTo(positionMs) })
    fun setVolume(volume: Float) = drive({ preview.transport.setVolume(volume) }, { service.setVolume(volume) })
    fun muteToggle() = drive(preview::toggleMute, service::muteToggle)

    private fun drive(here: () -> Unit, onDesktop: suspend () -> Result<Unit>) {
        if (previewsHere(preview.player.value, playback.value, _source.value)) here() else command(onDesktop)
    }

    private fun command(send: suspend () -> Result<Unit>) {
        viewModelScope.launch { send() }
    }
}
