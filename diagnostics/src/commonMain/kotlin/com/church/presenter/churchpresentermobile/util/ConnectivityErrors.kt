package com.church.presenter.churchpresentermobile.util

/** How far down a cause chain to look before giving up. */
private const val MAX_CAUSE_DEPTH = 8

/**
 * True for transient connectivity failures that are expected whenever the
 * companion server is unreachable — timeouts, connection refused, unresolved
 * host, device offline. These are handled by the UI (error state) and must not
 * be reported to crash reporting as non-fatals.
 *
 * Detection is by exception class name and message pattern rather than by type,
 * because the underlying exceptions differ per platform (Ktor Darwin vs OkHttp)
 * and some aren't referenceable from commonMain.
 */
fun Throwable.isExpectedConnectivityError(): Boolean {
    // Walk the cause chain: the connectivity failure is often wrapped (e.g. a
    // Ktor/engine exception whose cause is the real SocketTimeoutException), and
    // recordException reports the whole chain, so checking only `this` misses it.
    var current: Throwable? = this
    var depth = 0
    while (current != null && depth < MAX_CAUSE_DEPTH) {
        val name = current::class.simpleName ?: ""
        if (name in EXPECTED_CONNECTIVITY_EXCEPTIONS) return true

        val raw = current.message
        if (raw != null && CONNECTIVITY_MESSAGE_MARKERS.any { raw.contains(it, ignoreCase = true) }) {
            return true
        }
        current = current.cause
        depth++
    }
    return false
}

private val EXPECTED_CONNECTIVITY_EXCEPTIONS = setOf(
    "SocketTimeoutException",
    "HttpRequestTimeoutException",
    "ConnectTimeoutException",
    "ConnectException",
    "UnresolvedAddressException",
    "UnknownHostException",
    // WebSocket upgrade rejected — always a proxy/captive-portal/wrong-endpoint
    // condition (e.g. a gateway answering the /ws upgrade with 504), never a bug.
    "ProtocolException",
)

private val CONNECTIVITY_MESSAGE_MARKERS = listOf(
    "timeout",
    "timed out",
    // OkHttp socket-connect timeout message is "failed to connect to <ip> ... after
    // Nms" — it contains no "timeout" substring, so match the connect phrasing too.
    "failed to connect",
    "Connection refused",
    "ECONNREFUSED",
    // The socket was torn down by the other end or by something in between —
    // seen in the field when the phone is off the LAN (mobile data, VPN active)
    // and the configured server address is a private one it can never reach.
    // Nothing about it is a defect in this app.
    "Connection reset",
    "ECONNRESET",
    "Software caused connection abort",
    "Broken pipe",
    "Network is unreachable",
    "EHOSTUNREACH",
    "No route to host",
    // OkHttp's wording when the server closes a pooled connection mid-request —
    // arrives alongside the reset/no-route errors above when the LAN drops.
    "unexpected end of stream",
    "Unable to resolve host",
    "Could not connect",
    "Code=-1001", // NSURLError timed out
    // NSURLError cannot find host. Reached here as a DarwinHttpRequestException
    // whenever the typed server address is not resolvable — including addresses
    // that are not hostnames at all. toFriendlyNetworkMessage already answered
    // this one ("Invalid server address"), so the UI treated it as expected
    // while the reporter still filed it: the single largest source of noise.
    "Code=-1003", // NSURLError cannot find host
    "could not be found",
    "Code=-1004", // NSURLError could not connect to host
    "Code=-1009", // NSURLError not connected to internet
    // NSURLErrorBadServerResponse: iOS's form of "Expected HTTP 101" below — whatever answered
    // the /ws upgrade did not speak WebSocket (CHURCH-PRESENTER-MOBILE-H).
    "Code=-1011",
    // NSURLErrorNetworkConnectionLost — the socket was severed mid-request
    // (Wi-Fi handoff, router restart, phone walking out of range). The
    // Android equivalents ("Connection reset", "unexpected end of stream")
    // were already covered above; this was the missing iOS side of the same
    // condition and, by volume, the single largest source of false reports.
    "Code=-1005",
    "network connection was lost",
    // kCFErrorHTTPProxyConnectionFailure: the Wi-Fi has an HTTP proxy configured
    // and it would not carry the connection to a LAN address. The network's
    // settings, not this app (CHURCH-PRESENTER-MOBILE-H, on the /ws upgrade).
    "Code=306 ",
    "web proxy server",
    "offline",
    // Internal sentinel exceptions thrown by ServerEventService when the
    // server is unreachable, or when a pending action is torn down because
    // the app was backgrounded/reconnecting — expected conditions, not bugs.
    "WebSocket not connected",
    "WebSocket connection",
    "WebSocket session ended",
    "Paused",
    "Reconnecting",
    // WebSocket upgrade answered by a plain HTTP response (proxy / captive portal
    // / server not speaking WS) — e.g. "Expected HTTP 101 response but was 504".
    "Expected HTTP 101",
)
