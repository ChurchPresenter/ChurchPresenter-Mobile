package com.church.presenter.churchpresentermobile.network

import com.church.presenter.churchpresentermobile.model.ApiException
import com.church.presenter.churchpresentermobile.util.isExpectedConnectivityError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Tests for [toFriendlyNetworkMessage] (UI copy), and where it agrees with
 * [isExpectedConnectivityError] (:diagnostics, ConnectivityErrorsTest). Several cases reproduce the exact
 * exception shapes seen in production Sentry reports for an unreachable server.
 */
class NetworkErrorMapperTest {

    // Exceptions whose simpleName matches an entry in EXPECTED_CONNECTIVITY_EXCEPTIONS.
    private class ConnectException(message: String) : Exception(message)
    private class SocketTimeoutException(message: String) : Exception(message)

    // Classified by message, not by name — SocketException also covers failures
    // that are genuine defects, so the name deliberately isn't an allowed one.
    private class SocketException(message: String) : Exception(message)

    // ── shouldReportAsNonFatal ───────────────────────────────────────────────

    @Test
    fun connectionResetIsNotReportedAsNonFatal() {
        assertFalse(SocketException("Connection reset").shouldReportAsNonFatal())
    }

    // ── toFriendlyNetworkMessage ─────────────────────────────────────────────

    @Test
    fun friendlyAndroidConnectionRefused() {
        assertEquals(
            "Server not reachable. Check the IP address and port.",
            Exception("Connection refused").toFriendlyNetworkMessage(),
        )
    }

    @Test
    fun friendlyAndroidConnectionReset() {
        assertEquals(
            "Server not reachable. Check the IP address and port.",
            SocketException("Connection reset").toFriendlyNetworkMessage(),
        )
        assertEquals(
            "Server not reachable. Check the IP address and port.",
            Exception("Network is unreachable").toFriendlyNetworkMessage(),
        )
    }

    @Test
    fun friendlyAndroidUnresolvedHost() {
        assertEquals(
            "Invalid server address. Check the IP address.",
            Exception("Unable to resolve host").toFriendlyNetworkMessage(),
        )
    }

    @Test
    fun friendlyAndroidTimeout() {
        assertEquals(
            "Connection timed out. Make sure the server is running.",
            Exception("SocketTimeoutException: timeout").toFriendlyNetworkMessage(),
        )
    }

    @Test
    fun friendlyAndroidSslError() {
        assertEquals(
            "SSL error: could not establish a secure connection. Check server settings.",
            Exception("Handshake failed").toFriendlyNetworkMessage(),
        )
    }

    @Test
    fun friendlyIosTimeout() {
        val msg = "Exception in http request: Error Domain=NSURLErrorDomain Code=-1001 \"timed out\""
        assertEquals(
            "Connection timed out. Make sure the server is running.",
            Exception(msg).toFriendlyNetworkMessage(),
        )
    }

    @Test
    fun friendlyIosCouldNotConnect() {
        val msg = "Exception in http request: Error Domain=NSURLErrorDomain Code=-1004 " +
            "\"Could not connect to the server\""
        assertEquals(
            "Server not reachable. Check the IP address and port.",
            Exception(msg).toFriendlyNetworkMessage(),
        )
    }

    @Test
    fun friendlyFallbackReturnsShortMessage() {
        assertEquals("boom", Exception("boom").toFriendlyNetworkMessage())
    }

    @Test
    fun friendlyNullMessage() {
        assertEquals("Connection error", Exception().toFriendlyNetworkMessage())
    }

    // ── ApiException: friendly copy ──────────────────────────────────────────

    @Test
    fun friendlyApiExceptionPrefersServerReason() {
        // The desktop writes its reasons for humans, so they must survive intact
        // rather than being replaced by a generic per-status sentence.
        assertEquals(
            "No picture folder loaded",
            ApiException(503, "No picture folder loaded").toFriendlyNetworkMessage(),
        )
    }

    @Test
    fun friendlyApiExceptionFallsBackToStatusWording() {
        assertEquals(
            "Server refused the request. Check the API key in Settings.",
            ApiException(403).toFriendlyNetworkMessage(),
        )
        assertEquals("Not found on the server.", ApiException(404).toFriendlyNetworkMessage())
        assertEquals("The desktop isn't ready yet.", ApiException(503).toFriendlyNetworkMessage())
        assertEquals("The desktop app reported an error.", ApiException(500).toFriendlyNetworkMessage())
        assertEquals("Server error (418).", ApiException(418).toFriendlyNetworkMessage())
    }

    // ── shouldReportAsNonFatal ───────────────────────────────────────────────

    @Test
    fun serverRejectionsAreNotReported() {
        // 4xx are business-logic responses, and 503 is the desktop saying
        // "nothing loaded yet" — neither is a defect in this app.
        assertFalse(ApiException(400).shouldReportAsNonFatal())
        assertFalse(ApiException(401).shouldReportAsNonFatal())
        assertFalse(ApiException(403, "denied").shouldReportAsNonFatal())
        assertFalse(ApiException(404).shouldReportAsNonFatal())
        assertFalse(ApiException(503, "No picture folder loaded").shouldReportAsNonFatal())
    }

    @Test
    fun genuineServerFaultsAreReported() {
        // Silencing these would hide real desktop bugs behind an empty screen.
        // 504 is deliberately absent — see aGatewayTimeoutIsNotTheDesktopsFault.
        assertTrue(ApiException(500).shouldReportAsNonFatal())
        assertTrue(ApiException(502).shouldReportAsNonFatal())
    }

    @Test
    fun connectivityFailuresAreNotReported() {
        assertFalse(Exception("Connection refused").shouldReportAsNonFatal())
        assertFalse(ConnectException("boom").shouldReportAsNonFatal())
    }

    @Test
    fun unexpectedFailuresAreReported() {
        assertTrue(IllegalStateException("index 5 out of bounds").shouldReportAsNonFatal())
    }

    // ── isServerNotReady ─────────────────────────────────────────────────────

    @Test
    fun onlyA503IsServerNotReady() {
        assertTrue(ApiException(503, "No picture folder loaded").isServerNotReady())
        assertFalse(ApiException(500).isServerNotReady())
        assertFalse(ApiException(404).isServerNotReady())
        assertFalse(Exception("HTTP 503 — No picture folder loaded").isServerNotReady())
    }

    // ── Regressions from production Sentry issues ────────────────────────────

    @Test
    fun iosCannotFindHostIsExpected() {
        // CHURCH-PRESENTER-MOBILE-H: 766 events, 33 users. Ktor's Darwin engine
        // raises this for any server address iOS cannot resolve — including the
        // address "1-96/2" one user had typed. toFriendlyNetworkMessage already
        // answered Code=-1003 with "Invalid server address", but the reporter
        // filed it anyway, so the app told the user it was their address while
        // telling us it was a bug.
        val raw = "Exception in http request: Error Domain=NSURLErrorDomain Code=-1003 " +
            "\"A server with the specified hostname could not be found.\""
        assertTrue(Exception(raw).isExpectedConnectivityError())
        assertFalse(Exception(raw).shouldReportAsNonFatal())
    }

    @Test
    fun iosNetworkConnectionLostIsExpected() {
        // CHURCH-PRESENTER-MOBILE-H, continued: after -1003 and -1005 were both
        // filed under the same grouped issue, -1005 (NSURLErrorNetworkConnectionLost
        // — the socket severed mid-request, e.g. a Wi-Fi handoff) turned out to be
        // the larger share by far: 805 events across 41 users, none of them matched
        // by any existing marker.
        val raw = "Exception in http request: Error Domain=NSURLErrorDomain Code=-1005 " +
            "\"The network connection was lost.\""
        assertTrue(Exception(raw).isExpectedConnectivityError())
        assertFalse(Exception(raw).shouldReportAsNonFatal())
        assertEquals("Connection lost. Check your Wi-Fi and the server.", Exception(raw).toFriendlyNetworkMessage())
    }

    @Test
    fun iosProxyThatWillNotCarryTheConnectionIsExpected() {
        // CHURCH-PRESENTER-MOBILE-H, continued: a Wi-Fi with an HTTP proxy configured
        // refused the WebSocket upgrade to the desktop's LAN address. The network's
        // settings, not a defect -- but nothing matched it, so it was reported.
        val raw = "Exception in http request: Error Domain=NSURLErrorDomain Code=306 " +
            "\"There was a problem communicating with the web proxy server (HTTP).\" " +
            "UserInfo={NSErrorFailingURLStringKey=ws://192.168.1.100:8765/ws}"
        assertTrue(Exception(raw).isExpectedConnectivityError())
        assertFalse(Exception(raw).shouldReportAsNonFatal())
        assertEquals(
            "The Wi-Fi's proxy blocked the connection. Check its proxy settings.",
            Exception(raw).toFriendlyNetworkMessage(),
        )
    }

    @Test
    fun serverEventServicePauseSentinelIsExpected() {
        // CHURCH-PRESENTER-MOBILE-1H: ServerEventService.pause() completes any
        // in-flight sendAction() with Exception("Paused") when the app is
        // backgrounded mid-request. That is the app's own lifecycle, not a bug,
        // but it reached CrashReporting.recordException because no marker
        // recognised it (network_tag=SongsViewModel, network_error_msg=Paused).
        assertTrue(Exception("Paused").isExpectedConnectivityError())
        assertFalse(Exception("Paused").shouldReportAsNonFatal())
        assertTrue(Exception("Reconnecting").isExpectedConnectivityError())
        assertTrue(Exception("WebSocket session ended").isExpectedConnectivityError())
    }

    @Test
    fun aGatewayTimeoutIsNotTheDesktopsFault() {
        // CHURCH-PRESENTER-MOBILE-A/B/9/14/15: 189 events across five services.
        // Every one came from a phone on cellular with a 192.168.x.x server
        // address — a carrier gateway answering for a desktop it never reached.
        // The companion server has no 504 anywhere in its source; it fails with
        // 500 or 502.
        assertFalse(ApiException(504).shouldReportAsNonFatal())
    }

    @Test
    fun noRouteToHostIsExpected() {
        // CHURCH-PRESENTER-MOBILE-1A. Matched here, but it kept arriving anyway
        // because it escaped an OkHttp dispatcher thread and was captured by the
        // SDK's uncaught-exception integration rather than by our call sites —
        // which is what the beforeSend filter in CrashReporting.initSentry is for.
        assertTrue(SocketException("No route to host").isExpectedConnectivityError())
        assertFalse(SocketException("No route to host").shouldReportAsNonFatal())
    }

    @Test
    fun aConnectTimeoutToALanAddressIsExpected() {
        // CHURCH-PRESENTER-MOBILE-K/T: 941 events between them, the phone on
        // cellular and the desktop on a private address it can never route to.
        val raw = "failed to connect to /192.168.1.100 (port 8765) from /10.63.202.15 (port 41372) after 10000ms"
        assertTrue(SocketTimeoutException(raw).isExpectedConnectivityError())
        assertFalse(SocketTimeoutException(raw).shouldReportAsNonFatal())
    }

    // ── An address that is not a URL ─────────────────────────────────────

    private class IllegalArgumentException(message: String) : Exception(message)

    @Test
    fun anAddressThatIsNotAUrlIsNotADefect() {
        // CHURCH-PRESENTER-MOBILE-1C: the host arrived as "high dynamic range",
        // and the WebSocket's reconnect loop filed one report per attempt —
        // 25 in 18 minutes from a single phone.
        val raw = """Invalid URL host: "high dynamic range""""
        assertTrue(IllegalArgumentException(raw).isUnusableAddressError())
        assertFalse(IllegalArgumentException(raw).shouldReportAsNonFatal())
    }

    @Test
    fun anAddressThatIsNotAUrlSaysSoRatherThanBlamingTheNetwork() {
        // "Server not reachable" would send the operator to check cables and
        // Wi-Fi for something only the address field can fix.
        val message = IllegalArgumentException("""Invalid URL host: "high dynamic range"""")
            .toFriendlyNetworkMessage()

        assertTrue(message.contains("address", ignoreCase = true), message)
        assertTrue(message.contains("Settings"), message)
    }

    @Test
    fun aWrappedInvalidHostIsFoundThroughTheCauseChain() {
        // Ktor wraps the engine's exception, and recordException reports the chain.
        val cause = IllegalArgumentException("""Invalid URL host: "not a host"""")
        assertFalse(Exception("Exception in http request", cause).shouldReportAsNonFatal())
    }

    @Test
    fun aMinifiedUrlParseFailureIsNotADefect() {
        // The release build obfuscates URLParserException, so only the message is left.
        val failure = Exception("Fail to parse url: http://10.0.0.2:8765:8765/api/status")

        assertTrue(failure.isUnusableAddressError())
        assertFalse(failure.shouldReportAsNonFatal())
    }

    @Test
    fun anOrdinaryBugIsStillReported() {
        // The suppression must stay narrow — this is the case it must not swallow.
        assertFalse(Exception("Attempt to invoke method on a null object").isUnusableAddressError())
        assertTrue(Exception("Attempt to invoke method on a null object").shouldReportAsNonFatal())
    }

    // ── Remaining message markers ────────────────────────────────────────
    //
    // Each `||` alternative in the mapper is its own path. The ones below were
    // the alternatives no case reached, so a typo in any of them would have
    // silently downgraded a recognised failure to the raw-message fallback.

    @Test
    fun darwinTlsErrorCodeIsRecognised() {
        // The numeric form, alongside the worded ones already covered.
        assertEquals(
            "SSL error: could not establish a secure connection. Check server settings.",
            Exception("Exception in http request: Error Domain=NSURLErrorDomain Code=-1200")
                .toFriendlyNetworkMessage(),
        )
    }

    @Test
    fun theWordTlsIsRecognisedOnItsOwn() {
        assertEquals(
            "SSL error: could not establish a secure connection. Check server settings.",
            Exception("Exception in http request: TLS handshake failure").toFriendlyNetworkMessage(),
        )
    }

    @Test
    fun androidCertificateFailuresAllReadAsSslErrors() {
        // Four distinct spellings OkHttp/Conscrypt use for the same condition:
        // a self-signed or otherwise untrusted certificate on the desktop.
        val expected = "SSL error: could not establish a secure connection. Check server settings."

        assertEquals(expected, Exception("PKIX path building failed").toFriendlyNetworkMessage())
        assertEquals(expected, Exception("Trust anchor for certification path not found").toFriendlyNetworkMessage())
        assertEquals(
            expected,
            Exception("java.security.cert.CertPathValidatorException: bad").toFriendlyNetworkMessage(),
        )
    }

    @Test
    fun unresolvedAddressExceptionReadsAsABadAddress() {
        // Ktor's own spelling; "Unable to resolve host" is OkHttp's.
        assertEquals(
            "Invalid server address. Check the IP address.",
            Exception("java.nio.channels.UnresolvedAddressException").toFriendlyNetworkMessage(),
        )
    }

    @Test
    fun theBareWordTimeoutIsRecognised() {
        // Distinct from "timed out" and from SocketTimeoutException, both already covered.
        assertEquals(
            "Connection timed out. Make sure the server is running.",
            Exception("Request timeout after 15000 ms").toFriendlyNetworkMessage(),
        )
    }

    @Test
    fun mainThreadNetworkingIsNamedAsAnInternalFault() {
        // Ours, not the network's — the copy tells the user to restart rather
        // than to go and check their router.
        assertEquals(
            "Network error (internal). Please restart the app.",
            Exception("android.os.NetworkOnMainThreadException").toFriendlyNetworkMessage(),
        )
    }

    @Test
    fun anExceptionWithNoMessageStillReadsAsSomething() {
        assertEquals("Connection error", Exception().toFriendlyNetworkMessage())
    }

    @Test
    fun anUnusableAddressSaysSoRatherThanBlamingTheNetwork() {
        // "Server not reachable" would send the operator to check their router
        // when the real problem is the text they typed into Settings.
        assertEquals(
            "That server address isn't valid. Check it in Settings.",
            Exception("""Invalid URL host: "high dynamic range"""").toFriendlyNetworkMessage(),
        )
    }

    @Test
    fun anUnrecognisedMessageIsPassedThroughButCapped() {
        // The fallback: better a long raw string than nothing, but not an
        // entire NSError dictionary in a snackbar.
        val long = "z".repeat(500)

        assertEquals(120, Exception(long).toFriendlyNetworkMessage().length)
    }

    @Test
    fun anUnrecognisedDarwinMessageFallsBackToItsFirstLineOnly() {
        val message = "Exception in http request: something odd\nUserInfo={...}\nmore"

        assertEquals("something odd", Exception(message).toFriendlyNetworkMessage())
    }

    @Test
    fun aRequestTimeoutStatusIsTranslated() {
        assertEquals("The server took too long to respond.", ApiException(408).toFriendlyNetworkMessage())
    }

    @Test
    fun a401ReadsTheSameAsA403() {
        assertEquals(
            "Server refused the request. Check the API key in Settings.",
            ApiException(401).toFriendlyNetworkMessage(),
        )
    }

    @Test
    fun anyOtherServerFaultReadsAsTheDesktopFailing() {
        assertEquals("The desktop app reported an error.", ApiException(502).toFriendlyNetworkMessage())
        assertEquals("The desktop app reported an error.", ApiException(599).toFriendlyNetworkMessage())
    }

    // ── The rest of the words a failure can come wrapped in ──────────────

    private val ssl = "SSL error: could not establish a secure connection. Check server settings."
    private val unreachable = "Server not reachable. Check the IP address and port."
    private val badAddress = "Invalid server address. Check the IP address."
    private val timedOut = "Connection timed out. Make sure the server is running."

    @Test
    fun aRequestTimeoutStatusIsExplained() {
        assertEquals("The server took too long to respond.", ApiException(408).toFriendlyNetworkMessage())
    }

    @Test
    fun aRefusedKeyIsExplainedForBothStatusCodes() {
        assertEquals(ApiException(401).toFriendlyNetworkMessage(), ApiException(403).toFriendlyNetworkMessage())
    }

    @Test
    fun anExceptionWithNoMessageIsStillAConnectionError() {
        assertEquals("Connection error", Exception().toFriendlyNetworkMessage())
    }

    @Test
    fun everyDarwinCertificateWordingIsAnSslError() {
        listOf("Code=-1200 x", "a TLS failure", "the SSL handshake", "no secure connection").forEach {
            assertEquals(ssl, Exception("Exception in http request: $it").toFriendlyNetworkMessage(), it)
        }
    }

    @Test
    fun darwinOfflineIsNoNetwork() {
        val offline = Exception("Exception in http request: device is offline")
        assertEquals("No network connection.", offline.toFriendlyNetworkMessage())
    }

    @Test
    fun darwinHostnameTroubleIsABadAddress() {
        listOf("Code=-1003 x", "hostname could not be found").forEach {
            assertEquals(badAddress, Exception("Exception in http request: $it").toFriendlyNetworkMessage(), it)
        }
    }

    @Test
    fun darwinTimeoutWordingIsATimeout() {
        assertEquals(timedOut, Exception("Exception in http request: the request timed out").toFriendlyNetworkMessage())
    }

    @Test
    fun anUnknownDarwinErrorShowsItsFirstLineOnly() {
        val msg = Exception("Exception in http request: something odd\nwith a second line").toFriendlyNetworkMessage()
        assertEquals("something odd", msg)
    }

    @Test
    fun everyAndroidCertificateWordingIsAnSslError() {
        listOf(
            "Handshake failed",
            "PKIX path building failed",
            "Trust anchor for certification path not found",
            "CertPathValidatorException: x",
        ).forEach {
            assertEquals(ssl, Exception(it).toFriendlyNetworkMessage(), it)
        }
    }

    @Test
    fun everyAndroidUnreachableWordingIsUnreachable() {
        listOf(
            "Connection refused",
            "ECONNREFUSED",
            "Connection reset by peer",
            "ECONNRESET",
            "Software caused connection abort",
            "Broken pipe",
            "Network is unreachable",
            "EHOSTUNREACH",
            "No route to host",
        ).forEach {
            assertEquals(unreachable, Exception(it).toFriendlyNetworkMessage(), it)
        }
    }

    @Test
    fun everyAndroidResolutionWordingIsABadAddress() {
        listOf("Unable to resolve host \"x\"", "java.nio.channels.UnresolvedAddressException").forEach {
            assertEquals(badAddress, Exception(it).toFriendlyNetworkMessage(), it)
        }
    }

    @Test
    fun everyAndroidTimeoutWordingIsATimeout() {
        listOf("java.net.SocketTimeoutException", "read timeout").forEach {
            assertEquals(timedOut, Exception(it).toFriendlyNetworkMessage(), it)
        }
    }

    @Test
    fun networkOnMainThreadAsksForARestart() {
        assertEquals(
            "Network error (internal). Please restart the app.",
            Exception("android.os.NetworkOnMainThreadException").toFriendlyNetworkMessage(),
        )
    }

    @Test
    fun anUnknownMessageIsCappedAt120Characters() {
        val long = "x".repeat(300)
        assertEquals(120, Exception(long).toFriendlyNetworkMessage().length)
    }

    // ── Each Darwin wording on its own ───────────────────────────────────
    //
    // iOS reports the same failure sometimes by code and sometimes only in words,
    // depending on the OS version, so either half alone must still be recognised.

    private fun darwin(inner: String) = Exception("Exception in http request: $inner").toFriendlyNetworkMessage()

    @Test
    fun `the Darwin offline code alone is no network`() {
        assertEquals("No network connection.", darwin("Error Domain=NSURLErrorDomain Code=-1009"))
    }

    @Test
    fun `a lost Darwin connection is recognised by its code or its words`() {
        val lost = "Connection lost. Check your Wi-Fi and the server."
        assertEquals(lost, darwin("Error Domain=NSURLErrorDomain Code=-1005"))
        assertEquals(lost, darwin("the network connection was lost"))
    }

    @Test
    fun `a Darwin proxy refusal is recognised by its code or its words`() {
        val proxy = "The Wi-Fi's proxy blocked the connection. Check its proxy settings."
        assertEquals(proxy, darwin("Error Domain=kCFErrorDomainCFNetwork Code=306 (null)"))
        assertEquals(proxy, darwin("a problem with the web proxy server"))
    }

    @Test
    fun `an unreachable Darwin server is recognised by its code or its words`() {
        assertEquals(unreachable, darwin("Error Domain=NSURLErrorDomain Code=-1004"))
        assertEquals(unreachable, darwin("Could not connect to the server."))
    }

    @Test
    fun `a Darwin error with nothing after its prefix shows nothing rather than the prefix`() {
        assertEquals("", darwin(""))
    }

    @Test
    fun `an unknown Darwin error shows only its first line`() {
        assertEquals("Something odd", darwin("Something odd\nUserInfo={...}"))
    }

    // ── Statuses outside the named ones ──────────────────────────────────

    @Test
    fun `a status past the server-error range is shown by number`() {
        assertEquals("Server error (600).", ApiException(600).toFriendlyNetworkMessage())
        assertEquals("Server error (418).", ApiException(418).toFriendlyNetworkMessage())
    }

    @Test
    fun `a request timeout status says the server was slow`() {
        assertEquals("The server took too long to respond.", ApiException(408).toFriendlyNetworkMessage())
    }

    // ── Odd exception shapes ─────────────────────────────────────────────

    @Test
    fun `an exception with no message is a plain connection error`() {
        assertEquals("Connection error", RuntimeException().toFriendlyNetworkMessage())
    }

    @Test
    fun `recording an exception with no message still returns the friendly text`() {
        // An anonymous class has no simple name; the report must still be filed and the UI told something.
        val nameless = object : RuntimeException() {}

        assertTrue(nameless.shouldReportAsNonFatal())
        assertEquals("Connection error", nameless.recordNetworkError("Test", "load"))
    }

    @Test
    fun `recording an expected failure returns the same text as mapping it`() {
        val refused = Exception("Connection refused")

        assertEquals(refused.toFriendlyNetworkMessage(), refused.recordNetworkError("Test", "load"))
    }

    @Test
    fun `a cause with no message is passed over on the way to one that marks a bad address`() {
        val chain = RuntimeException(null, IllegalArgumentException("Invalid URL port: \"99999\""))

        assertTrue(chain.isUnusableAddressError())
    }

    @Test
    fun `a bad address buried deeper than eight causes is not looked for`() {
        // The depth limit is what stops a cause cycle spinning for ever.
        var chain: Throwable = IllegalArgumentException("Invalid URL host: \"x y\"")
        repeat(8) { chain = RuntimeException("wrapper", chain) }

        assertFalse(chain.isUnusableAddressError())
    }
}
