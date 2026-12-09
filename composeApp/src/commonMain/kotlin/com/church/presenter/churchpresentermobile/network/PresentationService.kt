package com.church.presenter.churchpresentermobile.network

import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.Presentation
import com.church.presenter.churchpresentermobile.model.PresentationScheduleAddRequest
import com.church.presenter.churchpresentermobile.model.PresentationSchedulePayload
import com.church.presenter.churchpresentermobile.model.PresentationsResponse
import com.church.presenter.churchpresentermobile.model.SelectSlideWsPayload
import com.church.presenter.churchpresentermobile.model.UploadPresentationResponse
import com.church.presenter.churchpresentermobile.util.Logger
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private const val TAG = "PresentationService"

/** How much of a response body the debug log shows. */
private const val BODY_LOG_CHARS = 500
private const val UPLOAD_BODY_LOG_CHARS = 300

/** Lenient JSON parser — ignores unknown keys and is tolerant of malformed input. */
private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    encodeDefaults = true  // ensure fields with default values (e.g. type="presentation") are always included
}

/**
 * Handles all REST communication with the presentations endpoint.
 *
 * @param settings The current [AppSettings] used to build the base URL and supply the API key.
 */
class PresentationService(
    private val settings: AppSettings,
    private val wsService: WsSender,
    private val client: HttpClient = createHttpClient(),
    /** Separate client with no timeout — needed only for large file uploads. */
    private val uploadClient: HttpClient = createActionHttpClient(),
) {

    init {
        Logger.d(TAG, "PresentationService created — baseUrl=${settings.apiBaseUrl}")
    }

    /**
     * Fetches a single presentation by its ID from GET /api/presentations/{id}.
     * Used when navigating from a schedule item.
     *
     * @param id The presentation ID (the schedule item `id` field).
     */
    suspend fun getPresentationById(id: String): Result<Presentation> {
        val url = "${settings.apiBaseUrl}/${ApiConstants.PRESENTATIONS_ENDPOINT}/$id"
        Logger.d(TAG, "getPresentationById — requesting URL: $url")
        return apiRunCatching {
            val httpResponse = client.get(url) { applyApiKey() }
            Logger.d(TAG, "getPresentationById — HTTP status: ${httpResponse.status}")
            val raw = httpResponse.bodyAsText()
            Logger.d(TAG, "getPresentationById — raw body (first 500 chars): ${raw.take(BODY_LOG_CHARS)}")
            httpResponse.ensureSuccess(raw)
            val imageBase = "http://${settings.host}:${settings.port}"
            val presentation = json.decodeFromString<Presentation>(raw)
            presentation.copy(
                slides = presentation.slides?.map { slide ->
                    slide.copy(thumbnailUrl = slide.thumbnailUrl?.let { "$imageBase$it" })
                }
            ).also {
                Logger.d(TAG, "getPresentationById — parsed '${it.displayName}' with ${it.totalSlides} slides")
            }
        }.onFailure { e ->
            Logger.e(TAG, "getPresentationById — FAILED for URL $url: ${e.message}", e)
        }
    }

    /**
     * Fetches the list of presentations from GET /api/presentations.
     * Handles both a wrapped `{"presentations": [...]}` response and a bare `[...]` array.
     */
    suspend fun getPresentations(): Result<List<Presentation>> {
        val url = "${settings.apiBaseUrl}/${ApiConstants.PRESENTATIONS_ENDPOINT}"
        Logger.d(TAG, "getPresentations — requesting URL: $url")
        return apiRunCatching {
            val httpResponse = client.get(url) { applyApiKey() }
            Logger.d(TAG, "getPresentations — HTTP status: ${httpResponse.status}")
            val raw = httpResponse.bodyAsText()
            Logger.d(TAG, "getPresentations — raw body (first 500 chars): ${raw.take(BODY_LOG_CHARS)}")
            httpResponse.ensureSuccess(raw)
            // Thumbnail URLs are root-relative (e.g. /api/presentations/…/slides/0),
            // so prefix with scheme+host+port only — NOT apiBaseUrl which already appends /api.
            val imageBase = "http://${settings.host}:${settings.port}"
            val presentations = json.decodeFromString<PresentationsResponse>(raw)
                .allPresentations
                .map { presentation ->
                    presentation.copy(
                        slides = presentation.slides?.map { slide ->
                            slide.copy(thumbnailUrl = slide.thumbnailUrl?.let { "$imageBase$it" })
                        }
                    )
                }
            Logger.d(TAG, "getPresentations — parsed ${presentations.size} presentations")
            presentations
        }.onFailure { e ->
            Logger.e(TAG, "getPresentations — FAILED for URL $url: ${e.message}", e)
        }
    }

    /**
     * Navigates the live presentation to a specific slide via WebSocket select_slide.
     * Payload: { id, index }
     *
     * @param id         The presentation ID.
     * @param slideIndex The zero-based slide index to navigate to.
     */
    suspend fun selectPresentation(id: String, slideIndex: Int): Result<String> {
        return apiRunCatching {
            val payload = json.encodeToString(SelectSlideWsPayload(id = id, index = slideIndex))
            Logger.d(TAG, "selectPresentation ▶ WS select_slide  id=$id  slideIndex=$slideIndex  payload=$payload")
            wsService.sendAction(WsMessageType.SELECT_SLIDE, payload, fireAndForget = true).getOrThrow()
            "ok"
        }.onFailure { e ->
            Logger.e(TAG, "selectPresentation — FAILED: ${e.message}", e)
        }
    }

    private fun io.ktor.client.request.HttpRequestBuilder.applyApiKey() {
        val key = settings.apiKey
        if (key.isNotBlank()) {
            header(ApiConstants.API_KEY_HEADER, key)
        }
        identifyDevice(settings)
    }

    /** Tells the presenter to clear the display (show nothing) via WebSocket clear. */
    suspend fun clearDisplay(): Result<Unit> {
        Logger.d(TAG, "clearDisplay ▶ WS clear")
        return apiRunCatching {
            wsService.sendAction(WsMessageType.CLEAR, "", fireAndForget = true).getOrThrow()
        }.onFailure { e -> Logger.e(TAG, "clearDisplay — FAILED: ${e.message}", e) }
    }

    /**
     * Adds a presentation to the schedule via WebSocket add_to_schedule message.
     */
    suspend fun addToSchedule(presentation: Presentation): Result<Unit> {
        return apiRunCatching {
            val payload = json.encodeToString(
                PresentationScheduleAddRequest(
                    PresentationSchedulePayload(
                        id          = presentation.displayId,
                        title       = presentation.displayName,
                        displayText = presentation.displayName,
                    )
                )
            )
            Logger.d(TAG, "addToSchedule ▶ WS add_to_schedule  id=${presentation.displayId}  payload=$payload")
            wsService.sendAction(WsMessageType.ADD_TO_SCHEDULE, payload).getOrThrow()
        }.onFailure { e -> Logger.e(TAG, "addToSchedule — FAILED: ${e.message}", e) }
    }

    /**
     * Uploads a presentation file to the server.
     *
     * Encodes [fileBytes] as a base64 data-URI with the MIME type derived from
     * [fileName]'s extension (.pdf, .pptx, .ppt, .key) and POSTs
     * `{ "name": "<fileName>", "data": "data:<mime>;base64,…" }` to
     * `POST /api/presentations/upload`.
     *
     * Uses [actionClient] (no request/socket timeout) because presentation files are
     * typically much larger than photos — a PDF can be 5–20 MB which, after base64
     * encoding (~33 % overhead), easily exceeds the 15 s timeout on [client].
     *
     * Response parsing is lenient: a minimal `{"ok":true}` is accepted, and
     * missing `id`/`name` fields fall back to null.
     *
     * @param fileBytes Raw bytes of the presentation file.
     * @param fileName  Original file name (used for MIME detection and display).
     */
    suspend fun uploadPresentation(
        fileBytes: ByteArray,
        fileName: String,
    ): Result<UploadPresentationResponse> {
        val url = "${settings.apiBaseUrl}/${ApiConstants.PRESENTATIONS_UPLOAD_ENDPOINT}"
        val mimeType = mimeTypeForExtension(fileName.substringAfterLast('.', "pptx").lowercase())
        // Streamed, not built as a string: see DataUriUploadBody for the OOM it prevents.
        val body = DataUriUploadBody(fileName, mimeType, fileBytes)
        Logger.d(
            TAG,
            "uploadPresentation ▶ POST $url  name=$fileName  mime=$mimeType  " +
                "bytes=${fileBytes.size}  bodyBytes=${body.contentLength}"
        )
        return apiRunCatching {
            // uploadClient has no request/socket timeout — required for large files
            // Off the main thread: the Darwin engine runs on Dispatchers.Unconfined, so its body
            // pump (`while (!outputStream.hasSpaceAvailable) yield()`) would otherwise busy-spin
            // on whatever thread started the call — main, from viewModelScope — and hang the UI
            // for the whole upload (Sentry CHURCH-PRESENTER-MOBILE-31/32).
            val response = withContext(Dispatchers.Default) {
                uploadClient.post(url) {
                    setBody(body)
                    applyApiKey()
                }
            }
            val raw = response.bodyAsText()
            Logger.d(TAG, "uploadPresentation ◀ status=${response.status}  body=${raw.take(UPLOAD_BODY_LOG_CHARS)}")
            response.ensureSuccess(raw)
            // Parse leniently: accept {"ok":true} with no id/name (both are nullable)
            runCatching { json.decodeFromString<UploadPresentationResponse>(raw) }
                .getOrDefault(UploadPresentationResponse(ok = true))
        }.onFailure { e -> Logger.e(TAG, "uploadPresentation — FAILED: ${e.message}", e) }
    }

    /** Releases the underlying HTTP client. Call when the owning ViewModel is cleared. */
    fun closeClient() {
        Logger.d(TAG, "closeClient — closing HTTP client")
        client.close()
        uploadClient.close()
    }
}

/** Maps a lowercase file extension to the appropriate presentation MIME type. */
private fun mimeTypeForExtension(ext: String): String = when (ext) {
    "pdf"  -> "application/pdf"
    "ppt"  -> "application/vnd.ms-powerpoint"
    "key"  -> "application/x-iwork-keynote-sffkey"
    else   -> "application/vnd.openxmlformats-officedocument.presentationml.presentation" // pptx default
}

