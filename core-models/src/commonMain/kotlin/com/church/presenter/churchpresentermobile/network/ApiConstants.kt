package com.church.presenter.churchpresentermobile.network

object ApiConstants {
    /** Default host for real devices on the local network.
     *  Change this to the IP of the machine running ChurchPresenter Server
     *  on your local network (visible in the server's Settings screen). */
    const val DEFAULT_HOST = "192.168.1.100"

    /** Host used when running inside the Android emulator (maps to host machine). */
    const val EMULATOR_HOST = "10.0.2.2"
    const val DEFAULT_PORT = 8765

    /**
     * Port the phone's own presentation web server listens on in standalone
     * mode. Deliberately not [DEFAULT_PORT] — a phone and a desktop are often
     * on the same network, and reusing 8765 would make a mistyped address point
     * at the wrong machine's presenter.
     */
    const val STANDALONE_HTTP_PORT_DEFAULT = 8766

    /** The port ChurchPresenter on a computer serves on unless told otherwise. */
    const val DESKTOP_PORT_DEFAULT = 8765

    /**
     * Ports tried in order when [STANDALONE_HTTP_PORT_DEFAULT] is already taken
     * (a second instance, or another app). If every candidate is busy the
     * server falls back to an ephemeral port and reports whatever it got.
     */
    val STANDALONE_PORT_CANDIDATES: IntRange = 8766..8775

    // ── Network timeouts (milliseconds) ───────────────────────────────────
    // Kept short so an unreachable server fails fast instead of leaving
    // coroutines/threads blocked on socket connect — a long connect timeout
    // combined with launch-time fan-out is what triggered a background ANR.
    /** Socket-connect timeout for data and action requests. */
    const val CONNECT_TIMEOUT_MS = 4_000L

    /** Overall request timeout for data requests. */
    const val REQUEST_TIMEOUT_MS = 12_000L

    /** Socket read timeout for data requests. */
    const val SOCKET_TIMEOUT_MS = 15_000L

    /** Socket-connect timeout for the persistent WebSocket connection. */
    const val WS_CONNECT_TIMEOUT_MS = 4_000L
    // Thumbnails are generated on demand by the desktop and can be slow under a
    // burst of grid requests, so the image client is far more patient.
    /** Overall request timeout for thumbnail/image requests. */
    const val IMAGE_REQUEST_TIMEOUT_MS = 30_000L

    /** Socket-connect timeout for thumbnail/image requests. */
    const val IMAGE_CONNECT_TIMEOUT_MS = 15_000L

    /** Socket read timeout for thumbnail/image requests. */
    const val IMAGE_SOCKET_TIMEOUT_MS = 30_000L

    /** Parallel image connections to one server — enough for a grid to fill at once. */
    const val IMAGE_MAX_CONNECTIONS_PER_HOST = 12

    // ── The website: Settings → Tutorials & blog ─────────────────────────
    const val WEBSITE_URL = "https://www.churchpresenter.org"

    /** Where people join the mobile beta. `?platform=ios` or `?platform=android` shows only that device's steps. */
    const val BETA_URL = "$WEBSITE_URL/beta"

    /** One JSON file per language: `<this>/<lang>.json`. */
    const val TUTORIALS_FEED_URL = "$WEBSITE_URL/api/tutorials"

    /** One JSON response per language: `<this>/<lang>.json`. */
    const val BLOG_FEED_URL = "$WEBSITE_URL/api/blog"
    const val YOUTUBE_CHANNEL_URL = "https://www.youtube.com/@churchpresenter"

    const val SONGS_ENDPOINT = "songs"
    const val SONG_CATALOG_ENDPOINT = "song-catalog"
    const val SONG_SELECT_ENDPOINT = "select"
    const val PROJECT_ENDPOINT = "project"
    const val SCHEDULE_ADD_ENDPOINT = "schedule/add"
    const val SCHEDULE_ADD_BATCH_ENDPOINT = "schedule/add-batch"
    const val BIBLE_ENDPOINT = "bible"
    const val BIBLE_SELECT_ENDPOINT = "bible/select"

    /**
     * The desktop's Bible modules, and one of them by position in that same list.
     *
     * Documented on the desktop as serving Instance Link followers, but gated only by the API
     * key — a phone may ask for them, which is what lets standalone carry a Bible at all.
     */
    const val BIBLE_TRANSLATIONS_ENDPOINT = "bible/file/translations"
    const val BIBLE_TRANSLATION_ENDPOINT = "bible/file/translation"
    const val PRESENTATIONS_ENDPOINT = "presentations"
    const val PRESENTATION_SELECT_ENDPOINT = "select"
    const val PRESENTATIONS_UPLOAD_ENDPOINT = "presentations/upload"
    const val PICTURES_ENDPOINT = "pictures"
    const val PICTURES_SELECT_ENDPOINT = "pictures/select"
    const val PICTURES_UPLOAD_ENDPOINT = "pictures/upload"
    const val MEDIA_UPLOAD_ENDPOINT = "media/upload"

    /**
     * A canvas page going live on the desktop, which calls it a drawing (its "canvas" is
     * the scene editor). `frame` sends the page — a take-over waits for the operator to
     * approve it — and `end` takes it down.
     */
    const val DRAWING_FRAME_ENDPOINT = "drawing/frame"
    const val DRAWING_END_ENDPOINT = "drawing/end"
    const val SCHEDULE_ENDPOINT = "schedule"
    const val CLEAR_ENDPOINT = "clear"
    const val STATUS_ENDPOINT = "status"
    const val DICTIONARY_ENDPOINT = "dictionary"
    const val QA_STATUS_ENDPOINT = "qa/status"
    const val QA_QUESTIONS_ENDPOINT = "qa/questions"
    const val QA_ADD_ENDPOINT = "qa/add"
    const val QA_CLEAR_DISPLAY_ENDPOINT = "qa/clear-display"
    const val API_KEY_HEADER = "X-Api-Key"

    /**
     * Header the server's Q&A admin endpoints authenticate with (see the desktop
     * `CompanionServer.checkQaAdmin`). The desktop's own Q&A password when it has
     * one, otherwise its API key.
     */
    const val QA_ADMIN_PASSWORD_HEADER = "X-QA-Password"

    /** The same password as a query parameter, for one a header cannot carry. */
    const val QA_ADMIN_PASSWORD_PARAM = "password"
    const val DEVICE_ID_HEADER = "X-Device-Id"

    /**
     * What this device calls itself, so the desktop can name it in an approval
     * prompt instead of showing a UUID. Omitted when there is no name to send —
     * the desktop falls back to the id, as it does for older clients.
     *
     * The value is percent-encoded UTF-8 for anything outside printable ASCII — see
     * `encodeDeviceName`, and note that Android's engine refuses to send an unencoded
     * one at all. The desktop decodes it, and reads a value with no `%` as plain text.
     *
     * The desktop reads the header, then a query parameter of the *same name*
     * (WebSocketRoute.kt), because a browser cannot set headers on a WebSocket
     * handshake. Mobile sends both: the header for HTTP and the parameter for
     * the handshake, which costs nothing and covers this app's own web build.
     */
    const val DEVICE_NAME_HEADER = "X-Device-Name"
    const val APP_VERSION_HEADER = "X-App-Version"
    const val SERVER_VERSION_HEADER = "X-Server-Version"
}
