package com.church.presenter.churchpresentermobile.network

import com.church.presenter.churchpresentermobile.model.ApiException
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppModeHolder
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.MediaPlaybackState
import com.church.presenter.churchpresentermobile.util.CrashReporting
import com.church.presenter.churchpresentermobile.util.Logger
import com.church.presenter.churchpresentermobile.util.isExpectedConnectivityError
import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.http.HttpStatusCode
import io.ktor.websocket.DefaultWebSocketSession
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

private const val TAG = "ServerEventService"
private const val INITIAL_RECONNECT_DELAY_MS = 2_000L
private const val MAX_RECONNECT_DELAY_MS = 30_000L

/** Maximum number of attempts for a single [ServerEventService.sendAction] call. */
private const val WS_MAX_ATTEMPTS = 3

/** Delay between retry attempts in milliseconds. */
private const val WS_RETRY_DELAY_MS = 500L

/** Timeout for waiting for an approval response (2 minutes — approval dialog may stay open). */
private const val ACTION_RESPONSE_TIMEOUT_MS = 120_000L

/** Maximum time sendAction() will wait for the WebSocket connection to become ready. */
private const val WS_CONNECTION_TIMEOUT_MS = 10_000L

/** Maximum time allowed for the actual WebSocket frame write — guards against a hung send on iOS. */
private const val WS_SEND_TIMEOUT_MS = 5_000L

/** How much of an error message is attached to a crash report. */
private const val ERROR_MSG_REPORT_CHARS = 200

/** Server-push event envelope — `{ "type": "...", "payload": "..." }`. */
@Serializable
private data class ServerEvent(val type: String, val payload: String = "")

/** Outbound WebSocket message envelope. */
@Serializable
private data class WsOutboundMessage(
    val type: String,
    /** Double-serialised payload — the server expects a JSON *string*, not a nested object. */
    val payload: String,
)

/** Inbound WebSocket response from the server. */
@Serializable
private data class WsResponse(
    val ok: Boolean? = null,
    val reason: String? = null,
    val error: String? = null,
)

/** Message type constants matching the server's WebSocket protocol. */
object WsMessageType {
    // Approval-required actions
    const val PROJECT = "project"
    const val ADD_TO_SCHEDULE = "add_to_schedule"
    const val ADD_BATCH_TO_SCHEDULE = "add_batch_to_schedule"

    // Instant actions (no approval dialog)
    const val SELECT_SONG = "select_song"
    const val SELECT_SONG_SECTION = "select_song_section"
    const val SELECT_BIBLE_VERSE = "select_bible_verse"
    const val SELECT_PICTURE = "select_picture"
    const val SELECT_SLIDE = "select_slide"
    const val CLEAR = "clear"
    const val BIBLE_HOLD = "bible_hold"

    // Media transport controls
    const val MEDIA_PLAY_PAUSE = "media_play_pause"
    const val MEDIA_STOP = "media_stop"
    const val MEDIA_SEEK_FORWARD = "media_seek_forward"
    const val MEDIA_SEEK_BACKWARD = "media_seek_backward"
    const val MEDIA_SEEK_TO = "media_seek_to"
    const val MEDIA_SET_VOLUME = "media_set_volume"
    const val MEDIA_MUTE_TOGGLE = "media_mute_toggle"
}

private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
}

/** The desktop's name for showing nothing. */
/** What a failed or dropped connection was, and so how loudly [ServerEventService] reports it. */
internal enum class ListenFailure {
    /** The first connect failed for a reason a missing or unreachable desktop does not explain. */
    UNEXPECTED_FIRST_CONNECT,

    /** The first connect failed the way it does when the desktop is off or out of reach. */
    EXPECTED_FIRST_CONNECT,

    /** A session that had connected went away. */
    SESSION_DROPPED,
}

/** Which [ListenFailure] [e] is, given whether this loop had [everConnected]. */
internal fun listenFailureOf(e: Exception, everConnected: Boolean): ListenFailure = when {
    everConnected -> ListenFailure.SESSION_DROPPED
    e.isExpectedConnectivityError() -> ListenFailure.EXPECTED_FIRST_CONNECT
    else -> ListenFailure.UNEXPECTED_FIRST_CONNECT
}

internal const val LIVE_NOTHING = "NONE"

/**
 * What a `live_state_changed` payload says the desktop's slide is showing — its
 * `liveSlide`, or null when the payload carries nothing that can be read.
 *
 * `contentType` names what *changed*, which can be an overlay going up over a slide
 * that is still there, so it is only a fallback for a desktop too old to send
 * `liveSlide`. Pulled out as a plain function so the parsing is testable without a socket.
 */
internal fun liveSlideOf(payload: String): String? = runCatching {
    val state = json.parseToJsonElement(payload).jsonObject
    listOf("liveSlide", "contentType").firstNotNullOfOrNull { field ->
        state[field]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
    }
}.getOrNull()

/** The words a page in a `verse_split_changed` payload, or null when it cannot be read. */
internal fun wordsPerVersePageOf(payload: String): Int? = runCatching {
    json.parseToJsonElement(payload).jsonObject["wordsPerPage"]?.jsonPrimitive?.intOrNull
}.getOrNull()

/**
 * Maintains a persistent WebSocket connection to the server and exposes
 * server-push events as [SharedFlow]s. Also routes outbound action messages
 * over the same persistent connection, avoiding per-action handshake overhead.
 *
 * On connect the server immediately pushes the current state (songs, schedule,
 * bible, presentations, pictures). Subsequent pushes arrive whenever the
 * desktop app changes state — e.g. when a schedule item is approved/added.
 *
 * Call [listen] inside a coroutine scope (e.g. `viewModelScope`); it loops
 * forever, reconnecting after any disconnection, until the scope is cancelled.
 *
 * @param settings Shared [AppSettings] supplying host, port, API key, and device ID.
 */
/**
 * Narrow seam for sending an outbound action over the persistent WebSocket.
 * Services depend on this rather than the whole [ServerEventService], so their
 * action methods (payload construction) can be unit-tested with a fake.
 */
interface WsSender {
    suspend fun sendAction(type: String, payloadJson: String, fireAndForget: Boolean = false): Result<Unit>
}

/**
 * @param mode The app's operating mode. In [AppMode.STANDALONE] there is no
 *   desktop to talk to — the phone is the presenter — so the socket must not be
 *   opened at all. Without this gate the listen loop retries a host that will
 *   never answer, backing off to one attempt every 30 seconds for the life of
 *   the app, each with a stack trace. Defaulted so no call site or test changes.
 */
class ServerEventService(
    private val settings: AppSettings,
    private val mode: StateFlow<AppMode> = AppModeHolder.mode,
) : WsSender {
    private val client: HttpClient = createWebSocketClient()

    /** The currently active WebSocket session, or null when disconnected. */
    private var activeSession: DefaultWebSocketSession? = null

    /** Signals that [activeSession] is set and the connection is usable. */
    private val connectionReady = MutableStateFlow(false)

    /**
     * Public read-only view of [connectionReady]: `true` while connected to a
     * desktop, `false` otherwise. Re-emits `true` on every reconnect, so
     * once-per-session observers must guard themselves (e.g. `first { it }`).
     */
    val connected: StateFlow<Boolean> = connectionReady.asStateFlow()

    /**
     * Gate for the [listen] loop. When `false` the loop parks instead of
     * (re)connecting — set by [pause]/[resume] so the app stops retrying
     * socket connects while backgrounded (which otherwise keep threads busy
     * and can trigger a background ANR).
     */
    private val active = MutableStateFlow(true)

    /** Serialises approval-gated actions so only one waits for a response at a time. */
    private val actionMutex = Mutex()

    /**
     * Held by the one running [listen] loop. A second loop on the same service
     * opened a second socket, and either socket closing failed the action the
     * other was waiting on — which [sendAction] then sent again, so the desktop
     * added the song or verse twice.
     */
    private val listening = Mutex()

    /**
     * Wakes the [listen] loop out of its reconnect backoff: sent by [reconnect] and
     * by an action that finds no connection, so neither waits out a delay of up to
     * [MAX_RECONNECT_DELAY_MS] that grew while the desktop was away.
     */
    private val wake = Channel<Unit>(Channel.CONFLATED)

    /** Completed by the listen loop when it receives a response frame (has "ok" key). */
    private var pendingResponse: CompletableDeferred<WsResponse>? = null

    private val _scheduleUpdated = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Emits [Unit] each time the server pushes a `schedule_updated` event. */
    val scheduleUpdated: SharedFlow<Unit> = _scheduleUpdated.asSharedFlow()

    private val _songsUpdated = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Emits [Unit] each time the server pushes a `songs_updated` event. */
    val songsUpdated: SharedFlow<Unit> = _songsUpdated.asSharedFlow()

    private val _displayCleared = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Emits [Unit] each time the server pushes a `display_cleared` event. */
    val displayCleared: SharedFlow<Unit> = _displayCleared.asSharedFlow()

    private val _bibleUpdated = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Emits [Unit] each time the server pushes a `bible_updated` event (e.g. translation switched). */
    val bibleUpdated: SharedFlow<Unit> = _bibleUpdated.asSharedFlow()

    private val _presentationUpdated = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Emits [Unit] each time the server pushes a `presentation_updated` event. */
    val presentationUpdated: SharedFlow<Unit> = _presentationUpdated.asSharedFlow()

    private val _picturesUpdated = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Emits [Unit] each time the server pushes a `pictures_updated` event. */
    val picturesUpdated: SharedFlow<Unit> = _picturesUpdated.asSharedFlow()

    private val _songSectionSelected = MutableSharedFlow<Int>(extraBufferCapacity = 1)

    /** Emits the section index each time the server pushes a `song_section_selected` event. */
    val songSectionSelected: SharedFlow<Int> = _songSectionSelected.asSharedFlow()

    private val _questionsUpdated = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Emits [Unit] each time the server pushes a `questions_updated` event (Q&A question added/changed). */
    val questionsUpdated: SharedFlow<Unit> = _questionsUpdated.asSharedFlow()

    private val _liveSlide = MutableStateFlow<String?>(null)

    /**
     * What the desktop's slide is showing, by its own name for the kind of content —
     * `"LYRICS"`, `"PICTURES"`, `"DRAWING"` (a canvas sent from a phone), `"NONE"` —
     * from its `live_state_changed` event ([liveSlideOf]). Null until it has said.
     */
    val liveSlide: StateFlow<String?> = _liveSlide.asStateFlow()

    private val _wordsPerVersePage = MutableStateFlow(0)

    /**
     * The most words the desktop shows of a long verse at once, from its `verse_split_changed` event.
     * 0 when it shows verses whole, or is too old to say.
     */
    val wordsPerVersePage: StateFlow<Int> = _wordsPerVersePage.asStateFlow()

    private val _mediaState = MutableStateFlow<MediaPlaybackState?>(null)

    /** Latest desktop media-player state pushed via `media_state_changed` (null when never reported). */
    val mediaState: StateFlow<MediaPlaybackState?> = _mediaState.asStateFlow()

    /**
     * Sends an action message over the persistent WebSocket connection.
     *
     * @param type           Message type (e.g. [WsMessageType.PROJECT]).
     * @param payloadJson    The JSON-serialised payload body (will be double-encoded as a string).
     * @param fireAndForget  When `true`, sends the frame without waiting for a server response.
     *                       When `false` (default), waits for an `{"ok":…}` response frame —
     *                       required for approval-gated commands.
     *
     * Retries only while the frame has not reached the desktop. Once it has, a
     * dropped session is reported as a failure rather than sent again: the desktop
     * still holds the first request — perhaps in front of the operator — and a
     * second copy would add the item twice.
     */
    override suspend fun sendAction(type: String, payloadJson: String, fireAndForget: Boolean): Result<Unit> {
        // In standalone every action is served locally by ProjectionRouter, so
        // nothing should arrive here. Fail immediately rather than spending
        // WS_CONNECTION_TIMEOUT_MS waiting for a socket that is deliberately
        // never opened — a stalled caller would look like a frozen UI.
        if (mode.value != AppMode.REMOTE) {
            Logger.d(TAG, "sendAction — ignored in ${mode.value} mode  type=$type")
            return Result.failure(IllegalStateException("No desktop connection in ${mode.value} mode"))
        }

        Logger.d(TAG, "sendAction ▶ type=$type  url=${settings.wsBaseUrl}")

        var lastException: Throwable? = null
        var delivered = false
        repeat(WS_MAX_ATTEMPTS) { attempt ->
            if (attempt > 0) {
                Logger.d(TAG, "sendAction — retry attempt ${attempt + 1}/$WS_MAX_ATTEMPTS  type=$type")
            }
            // Wait for the connection to be ready before each attempt (handles first-launch,
            // reconnect races, and connection drops that occur while queued behind actionMutex).
            if (!connectionReady.value) {
                wake.trySend(Unit)
                try {
                    withTimeout(WS_CONNECTION_TIMEOUT_MS) {
                        connectionReady.first { it }
                    }
                } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
                    val err = Exception("Timed out waiting for WebSocket connection to ${settings.wsBaseUrl}")
                    Logger.e(TAG, "sendAction — connection timeout on attempt ${attempt + 1}", err)
                    lastException = err
                    return@repeat
                }
            } else if (attempt > 0) {
                delay(WS_RETRY_DELAY_MS * attempt)
            }
            val result = apiRunCatching {
                val session = activeSession
                    ?: throw Exception("WebSocket not connected to ${settings.wsBaseUrl}")

                val envelope = json.encodeToString(
                    WsOutboundMessage(type = type, payload = payloadJson),
                )

                if (fireAndForget) {
                    try {
                        withTimeout(WS_SEND_TIMEOUT_MS) { session.send(Frame.Text(envelope)) }
                    } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
                        reconnect()
                        throw Exception("WebSocket send timed out — connection may be broken")
                    } catch (e: Exception) {
                        reconnect()
                        throw e
                    }
                    delivered = true
                } else {
                    // Approval-gated: serialise so only one action waits at a time
                    actionMutex.withLock {
                        val deferred = CompletableDeferred<WsResponse>()
                        pendingResponse = deferred
                        try {
                            try {
                                withTimeout(WS_SEND_TIMEOUT_MS) { session.send(Frame.Text(envelope)) }
                            } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
                                // Send hung — mark connection broken so the next retry waits for a fresh session.
                                reconnect()
                                throw Exception("WebSocket send timed out — connection may be broken")
                            } catch (e: Exception) {
                                reconnect()
                                throw e
                            }
                            delivered = true
                            val response = try {
                                withTimeout(ACTION_RESPONSE_TIMEOUT_MS) {
                                    deferred.await()
                                }
                            } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
                                // Convert to a non-cancelling exception so apiRunCatching wraps
                                // it in Result.failure instead of silently cancelling the caller.
                                throw ApiException(
                                    httpStatus = 408,
                                    reason = "No response from server — approval timed out",
                                )
                            }
                            if (response.ok != true) {
                                throw ApiException(
                                    httpStatus = 400,
                                    reason = response.reason ?: response.error,
                                )
                            }
                            Logger.d(TAG, "sendAction ◀ approved  type=$type")
                        } finally {
                            pendingResponse = null
                        }
                    }
                }
            }
            if (result.isSuccess) return result
            lastException = result.exceptionOrNull()
            // Don't retry on application-level rejections (server said ok=false)
            // Neither a server rejection nor a frame the desktop already holds is sent again.
            if (lastException is ApiException || delivered) {
                // A 408 means the frame may never have reached the server — force reconnect
                // so the broken send path is cleared before the next user action.
                val status = (lastException as? ApiException)?.httpStatus
                if (status == HttpStatusCode.RequestTimeout.value) reconnect()
                Logger.e(TAG, "sendAction — not retrying  type=$type  delivered=$delivered: ${lastException?.message}")
                return result
            }
            Logger.e(
                TAG,
                "sendAction — attempt ${attempt + 1} FAILED type=$type: ${lastException?.message}",
                lastException,
            )
        }
        // All attempts exhausted — report the final failure to Crashlytics
        val finalError = lastException ?: Exception("sendAction failed after $WS_MAX_ATTEMPTS attempts")
        if (finalError !is ApiException) {
            CrashReporting.log(
                "WS sendAction FAILED after $WS_MAX_ATTEMPTS attempts  type=$type  url=${settings.wsBaseUrl}",
            )
            // Expected connectivity failures (server off, unreachable) are logged
            // but not reported as non-fatals — see isExpectedConnectivityError().
            if (!finalError.isExpectedConnectivityError()) {
                CrashReporting.setCustomKey("ws_action_type", type)
                CrashReporting.setCustomKey("ws_server_url", settings.wsBaseUrl)
                CrashReporting.setCustomKey("network_error_type", finalError::class.simpleName ?: "Throwable")
                CrashReporting.setCustomKey(
                    "network_error_msg",
                    finalError.message?.take(ERROR_MSG_REPORT_CHARS) ?: "unknown",
                )
                CrashReporting.recordException(finalError)
            }
        }
        return Result.failure(finalError)
    }

    /**
     * Connects to `ws://<host>:<port>/ws` and listens for server-push events.
     * Automatically reconnects after any error or disconnection.
     * Suspends until the calling coroutine is cancelled.
     *
     * A call made while a loop is already running waits, and takes over if that
     * loop's caller goes away — so there is one socket at a time, and always one.
     * Returning at once instead left no loop at all when the screen that started
     * the first one was rebuilt: its loop ended after the new screen's call had
     * already given up.
     */
    suspend fun listen() {
        if (listening.isLocked) Logger.d(TAG, "listen — a loop is already running; waiting to take over")
        listening.withLock { listenLoop() }
    }

    private suspend fun listenLoop() {
        var everConnected = false
        var reconnectDelay = INITIAL_RECONNECT_DELAY_MS
        while (true) {
            // Park here while paused (app backgrounded) or while standalone (no
            // desktop exists to connect to). Both resume automatically — the
            // operator can switch modes in Settings without restarting the app.
            if (!active.value || mode.value != AppMode.REMOTE) {
                Logger.d(TAG, "listen — parked (active=${active.value}, mode=${mode.value})")
                combine(active, mode) { isActive, currentMode ->
                    isActive && currentMode == AppMode.REMOTE
                }.first { it }
            }
            try {
                Logger.d(TAG, "listen — connecting to ${settings.wsBaseUrl}")
                client.webSocket(
                    urlString = settings.wsBaseUrl,
                    request = {
                        val key = settings.apiKey
                        if (key.isNotBlank()) headers.append(ApiConstants.API_KEY_HEADER, key)
                        headers.append(ApiConstants.DEVICE_ID_HEADER, settings.deviceId)
                        // Encoded for the same reason every other request encodes it — see
                        // encodeDeviceName. A non-ASCII name here would throw before the socket
                        // was ever opened, so the app would sit in its reconnect loop for ever.
                        val name = settings.reportedDeviceName.takeIf { it.isNotBlank() }
                            ?.let { encodeDeviceName(it) }.orEmpty()
                        if (name.isNotBlank()) headers.append(ApiConstants.DEVICE_NAME_HEADER, name)
                        // The same values again as query parameters, which is how
                        // the desktop reads them when the handshake carries no
                        // headers (WebSocketRoute falls back to a parameter of the
                        // same name). Ktor's mobile engines do send the headers;
                        // this app's own web build cannot, and pays nothing for the
                        // duplication either way.
                        url {
                            parameters.append(ApiConstants.DEVICE_ID_HEADER, settings.deviceId)
                            if (name.isNotBlank()) parameters.append(ApiConstants.DEVICE_NAME_HEADER, name)
                        }
                    },
                ) {
                    everConnected = true
                    reconnectDelay = INITIAL_RECONNECT_DELAY_MS
                    runSession(this)
                }
            } catch (e: CancellationException) {
                Logger.d(TAG, "listen — cancelled")
                throw e
            } catch (e: Exception) {
                reportListenFailure(e, everConnected, reconnectDelay)
            } finally {
                // Complete any pending action — covers both exception and normal close.
                // If the catch block already called completeExceptionally, this is a no-op.
                pendingResponse?.completeExceptionally(Exception("WebSocket session ended"))
                pendingResponse = null
                connectionReady.value = false
                activeSession = null
            }
            // Back off before the next try, unless something wants the connection now.
            val woken = withTimeoutOrNull(reconnectDelay) { wake.receive() } != null
            reconnectDelay = if (woken) {
                INITIAL_RECONNECT_DELAY_MS
            } else {
                (reconnectDelay * 2).coerceAtMost(MAX_RECONNECT_DELAY_MS)
            }
        }
    }

    /**
     * One open session: makes it the one actions go out on, then routes every text frame until it
     * closes. What happens after it closes is [listenLoop]'s.
     *
     * `internal`, not private, only so a test can hand it a stand-in session and drive the send path
     * — timeouts, retries, a send that hangs or throws — on virtual time, without a socket.
     */
    internal suspend fun runSession(session: DefaultWebSocketSession) {
        Logger.d(TAG, "listen — connected")
        // Said again by each desktop as it connects; one that never says it must not inherit the last one's.
        _wordsPerVersePage.value = 0
        activeSession = session
        connectionReady.value = true
        for (frame in session.incoming) {
            if (frame is Frame.Text) handleFrame(frame.readText())
        }
        Logger.d(TAG, "listen — session closed normally")
    }

    /** One text frame from the desktop: the answer to a waiting action, or a push event. */
    private fun handleFrame(text: String) {
        // Route frame: response (has "ok") vs event (has "type")
        val jsonObj = runCatching {
            json.parseToJsonElement(text).jsonObject
        }.getOrNull()

        if (jsonObj != null && (jsonObj.containsKey("ok") || (!jsonObj.containsKey("type")))) {
            // Action response — complete the pending deferred
            val response = runCatching {
                json.decodeFromString<WsResponse>(text)
            }.getOrNull() ?: WsResponse(ok = true)
            pendingResponse?.complete(response)
            return
        }

        val event = runCatching {
            json.decodeFromString<ServerEvent>(text)
        }.getOrNull() ?: return

        Logger.d(TAG, "listen — event type=${event.type}")
        when (event.type) {
            "schedule_updated" -> _scheduleUpdated.tryEmit(Unit)
            "songs_updated" -> _songsUpdated.tryEmit(Unit)
            "bible_updated" -> _bibleUpdated.tryEmit(Unit)
            "display_cleared" -> {
                _displayCleared.tryEmit(Unit)
                _liveSlide.value = LIVE_NOTHING
            }
            "live_state_changed" -> liveSlideOf(event.payload)?.let {
                _liveSlide.value = it
            }
            "verse_split_changed" -> wordsPerVersePageOf(event.payload)?.let {
                _wordsPerVersePage.value = it
            }
            "presentation_updated" -> _presentationUpdated.tryEmit(Unit)
            "pictures_updated" -> _picturesUpdated.tryEmit(Unit)
            "song_section_selected" -> {
                val index = event.payload.toIntOrNull()
                if (index != null) _songSectionSelected.tryEmit(index)
            }
            "questions_updated" -> _questionsUpdated.tryEmit(Unit)
            "media_state_changed" -> {
                val state = runCatching {
                    json.decodeFromString<MediaPlaybackState>(event.payload)
                }.getOrNull()
                if (state != null) _mediaState.value = state
            }
        }
    }

    /**
     * Logs a dropped or failed connection; only a first connect that fails unexpectedly is reported as
     * an error. `internal`, not private, so a test can run each kind without a socket.
     */
    internal fun reportListenFailure(e: Exception, everConnected: Boolean, reconnectDelay: Long) {
        Logger.e(TAG, "listen — connection lost: ${e.message} — retrying in ${reconnectDelay}ms", e)
        val errorMsg = e.message?.take(200) ?: "unknown"
        val errorType = e::class.simpleName ?: "Exception"
        when (listenFailureOf(e, everConnected)) {
            ListenFailure.UNEXPECTED_FIRST_CONNECT -> {
                CrashReporting.log(
                    "[$TAG] listen — initial connect FAILED ($errorType): $errorMsg url=${settings.wsBaseUrl}",
                )
                CrashReporting.setCustomKey("network_tag", TAG)
                CrashReporting.setCustomKey("network_operation", "listen/connect")
                CrashReporting.setCustomKey("network_error_type", errorType)
                CrashReporting.setCustomKey("network_error_msg", errorMsg)
                CrashReporting.setCustomKey("ws_server_url", settings.wsBaseUrl)
                CrashReporting.recordException(e)
            }
            ListenFailure.EXPECTED_FIRST_CONNECT -> CrashReporting.log(
                "[$TAG] listen — initial connect FAILED ($errorType): $errorMsg url=${settings.wsBaseUrl}",
            )
            ListenFailure.SESSION_DROPPED ->
                CrashReporting.log("[$TAG] listen — session dropped ($errorType): $errorMsg")
        }
    }

    /**
     * Closes the current WebSocket session (if any), causing the [listen] loop to
     * reconnect immediately with the latest [AppSettings] values (e.g. after the
     * user changes the server host/port).
     */
    fun reconnect() {
        Logger.d(TAG, "reconnect — closing current session to force reconnect")
        // With no session open the loop is backing off: try the new address now.
        wake.trySend(Unit)
        val session = activeSession ?: return
        connectionReady.value = false
        activeSession = null
        pendingResponse?.completeExceptionally(Exception("Reconnecting"))
        pendingResponse = null
        // Cancel the session's coroutine scope, which terminates the incoming
        // frame loop and causes listen() to reconnect with updated settings.
        session.coroutineContext[kotlinx.coroutines.Job]?.cancel()
    }

    /**
     * Suspends the [listen] reconnect loop and drops the current session. Call when
     * the app is backgrounded so it stops retrying connects to the server — those
     * retries otherwise block on socket connect and keep the process busy while
     * backgrounded, which can be reported as a background ANR. Idempotent.
     */
    fun pause() {
        if (!active.value) return
        Logger.d(TAG, "pause — suspending listen loop")
        active.value = false
        val session = activeSession
        connectionReady.value = false
        activeSession = null
        pendingResponse?.completeExceptionally(Exception("Paused"))
        pendingResponse = null
        // Cancel the live session's scope so the incoming loop unwinds and listen()
        // returns to the top, where it parks on `active`.
        session?.coroutineContext?.get(kotlinx.coroutines.Job)?.cancel()
    }

    /** Resumes the [listen] loop after a [pause], reconnecting on the next iteration. Idempotent. */
    fun resume() {
        if (active.value) return
        Logger.d(TAG, "resume — resuming listen loop")
        active.value = true
    }

    /** Releases the underlying WebSocket client. Call when the owning ViewModel is cleared. */
    fun closeClient() {
        connectionReady.value = false
        activeSession = null
        pendingResponse?.cancel()
        pendingResponse = null
        client.close()
    }
}
