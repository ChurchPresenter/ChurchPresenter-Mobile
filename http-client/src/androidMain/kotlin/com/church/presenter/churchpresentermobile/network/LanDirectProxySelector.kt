package com.church.presenter.churchpresentermobile.network

import java.io.IOException
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import java.net.URI

/**
 * Connects directly to addresses on the local network, and leaves every other one to the
 * system's proxy settings.
 *
 * A phone with an HTTP proxy set (by the Wi-Fi network, or by an app on the phone) handed it
 * the requests for the desktop too. A proxy cannot reach a private address, so it answered for
 * the desktop with a 502 or a redirect (CHURCH-PRESENTER-MOBILE-3N, 2S).
 */
internal object LanDirectProxySelector : ProxySelector() {

    override fun select(uri: URI?): List<Proxy> {
        if (uri?.host?.let(::isLanHost) == true) return listOf(Proxy.NO_PROXY)
        return getDefault()?.select(uri) ?: listOf(Proxy.NO_PROXY)
    }

    override fun connectFailed(uri: URI?, address: SocketAddress?, failure: IOException?) {
        getDefault()?.connectFailed(uri, address, failure)
    }
}

/** The private, loopback and link-local IPv4 ranges. */
private val LOCAL_IPV4 = Regex(
    """(10|127|192\.168|169\.254|172\.(1[6-9]|2\d|3[01]))(\.\d{1,3})+""",
)

private val IPV4 = Regex("""\d{1,3}(\.\d{1,3}){3}""")

/** Loopback, link-local (fe80) and unique-local (fc, fd) IPv6 literals. */
private val LOCAL_IPV6 = Regex("""::1|(fe80|f[cd][0-9a-f]{2}):.*""")

/**
 * Whether [host] can only be on this network: a private, link-local or loopback address,
 * `localhost`, or an mDNS `.local` name.
 */
internal fun isLanHost(host: String): Boolean {
    val name = host.removePrefix("[").removeSuffix("]").lowercase()
    return name == "localhost" ||
        name.endsWith(".local") ||
        LOCAL_IPV6.matches(name) ||
        (IPV4.matches(name) && LOCAL_IPV4.matches(name))
}
