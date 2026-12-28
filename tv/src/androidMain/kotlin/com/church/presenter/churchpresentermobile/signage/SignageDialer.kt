package com.church.presenter.churchpresentermobile.signage

import android.annotation.SuppressLint
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import org.churchpresenter.signage.core.PROVE_PATH
import org.churchpresenter.signage.core.ProofRequest
import org.churchpresenter.signage.core.ProofResponse
import org.churchpresenter.signage.core.SECURE_PORT_PATH
import org.churchpresenter.signage.core.SignageJson
import org.churchpresenter.signage.core.serverProof
import org.churchpresenter.signage.core.sha256Hex
import java.io.IOException
import java.net.Proxy
import java.security.SecureRandom
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.X509TrustManager

/** An open way to one ChurchPresenter: its addresses and the client that reaches them. */
internal class SignageLink(
    /** `http://host:port`, or `https://host:port` over the encrypted link. */
    val http: String,
    /** `ws://host:port`, or `wss://host:port` over the encrypted link. */
    val ws: String,
    val client: HttpClient,
    /** Encrypted and, for a paired screen, proven to know it. */
    val secure: Boolean,
) : AutoCloseable {
    /** Closes the client made for this link; the TV's own plain one is left open. */
    override fun close() {
        if (secure) client.close()
    }
}

/**
 * Opens the way to a ChurchPresenter at an address, as the Pi player's `Dialer` does. One with an
 * encrypted port is reached over it, and a paired TV sends its token there only after the other end
 * has shown it knows this screen ([serverProof]). A TV that has connected that way once never goes
 * back to the plain port.
 */
internal class SignageDialer(
    private val plain: HttpClient,
    private val store: SignageStore,
    private val encrypted: (X509TrustManager) -> HttpClient = ::encryptedClient,
    private val random: SecureRandom = SecureRandom(),
) {
    /** The link to [address] (`host:port`); [IOException] when it cannot be reached or trusted. */
    suspend fun open(address: String): SignageLink {
        val port = securePort(address)
        if (port == null) {
            if (store.identity().secure) throw IOException("no encrypted link, which this screen requires")
            return SignageLink("http://$address", "ws://$address", plain, secure = false)
        }
        val authority = "${address.substringBeforeLast(':')}:$port"
        val trust = OneCertificate()
        val client = encrypted(trust)
        var trusted = false
        try {
            prove(client, "https://$authority", trust)
            trusted = true
        } finally {
            if (!trusted) client.close()
        }
        return SignageLink("https://$authority", "wss://$authority", client, secure = true)
    }

    private suspend fun securePort(address: String): Int? {
        val response = plain.get("http://$address$SECURE_PORT_PATH")
        if (!response.status.isSuccess()) return null
        return response.bodyAsText().trim().toIntOrNull()?.takeIf { it in PORTS }
    }

    /** Asks the other end to show it knows this screen. An unpaired TV has nothing to protect yet. */
    private suspend fun prove(client: HttpClient, base: String, trust: OneCertificate) {
        val identity = store.identity()
        val token = identity.token ?: return
        val nonce = ByteArray(NONCE_BYTES).also(random::nextBytes).joinToString("") { "%02x".format(it) }
        val response = client.post("$base$PROVE_PATH") {
            contentType(ContentType.Application.Json)
            setBody(SignageJson.encodeToString(ProofRequest.serializer(), ProofRequest(identity.playerId, nonce)))
        }
        val proofs = if (response.status.isSuccess()) decode(response.bodyAsText()) else emptyList()
        val tokenHash = sha256Hex(token.toByteArray())
        val expected = trust.fingerprint?.let { serverProof(tokenHash, identity.playerId, nonce, it) }
        if (expected == null || expected !in proofs) throw IOException("it did not show it knows this screen")
        if (!identity.secure) store.saveIdentity(store.identity().copy(secure = true))
    }

    private fun decode(body: String): List<String> = runCatching {
        SignageJson.decodeFromString(ProofResponse.serializer(), body).proofs
    }.getOrDefault(emptyList())

    private companion object {
        const val NONCE_BYTES = 32
        val PORTS = 1..65_535
    }
}

/**
 * Takes the first certificate it is shown, whoever signed it, and no other after it: ChurchPresenter's
 * is its own, so what makes it trusted is the proof tied to it ([serverProof]), not a signature. The
 * token is sent only once that proof has matched, which is why this is not a trust-everything manager.
 */
@SuppressLint("CustomX509TrustManager")
internal class OneCertificate : X509TrustManager {
    @Volatile
    var fingerprint: String? = null
        private set

    @Synchronized
    override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {
        val shown = sha256Hex(chain.first().encoded)
        if (fingerprint == null) fingerprint = shown
        if (fingerprint != shown) throw CertificateException("not the certificate this link began with")
    }

    override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String): Unit =
        throw CertificateException("this player has no clients")

    override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
}

/** A client for one encrypted link. It has no request timeout, which a large video needs. */
private fun encryptedClient(trust: X509TrustManager): HttpClient {
    val context = SSLContext.getInstance("TLS").apply { init(null, arrayOf(trust), null) }
    return HttpClient(OkHttp) {
        engine {
            config {
                sslSocketFactory(context.socketFactory, trust)
                // The certificate names no address; the proof is what says who is there.
                @SuppressLint("BadHostnameVerifier")
                hostnameVerifier { _, _ -> true }
                proxy(Proxy.NO_PROXY)
            }
        }
        install(HttpTimeout) { connectTimeoutMillis = CONNECT_TIMEOUT_MS }
        install(WebSockets) { pingIntervalMillis = PING_MS }
    }
}

private const val CONNECT_TIMEOUT_MS = 5_000L
private const val PING_MS = 15_000L
