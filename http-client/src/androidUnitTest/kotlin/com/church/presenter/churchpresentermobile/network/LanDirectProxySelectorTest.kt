package com.church.presenter.churchpresentermobile.network

import java.io.IOException
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import java.net.URI
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LanDirectProxySelectorTest {

    private val original: ProxySelector? = ProxySelector.getDefault()
    private val proxy = Proxy(Proxy.Type.HTTP, InetSocketAddress.createUnresolved("proxy.example", 8080))
    private val failed = mutableListOf<URI?>()

    private fun useSystemProxy() = ProxySelector.setDefault(object : ProxySelector() {
        override fun select(uri: URI?): List<Proxy> = listOf(proxy)
        override fun connectFailed(uri: URI?, address: SocketAddress?, failure: IOException?) {
            failed += uri
        }
    })

    @AfterTest
    fun restore() = ProxySelector.setDefault(original)

    @Test
    fun localAddressesAreRecognised() {
        val local = "192.168.1.100 10.0.2.2 172.16.0.1 172.31.255.1 169.254.3.4 127.0.0.1 " +
            "localhost Church-PC.local [::1] [fe80::1] [fd12:3456::1]"

        local.split(" ").forEach { assertTrue(isLanHost(it), it) }
    }

    @Test
    fun otherAddressesAreNot() {
        val remote = "8.8.8.8 100.1.1.1 172.15.0.1 172.32.0.1 192.169.1.1 169.253.1.1 10.example.com " +
            "example.com fd-church.example.com [2001:db8::1]"

        remote.split(" ").forEach { assertFalse(isLanHost(it), it) }
    }

    @Test
    fun aDesktopOnTheNetworkSkipsTheSystemProxy() {
        useSystemProxy()

        val chosen = LanDirectProxySelector.select(URI("http://192.168.1.100:8765/api"))

        assertEquals(listOf(Proxy.NO_PROXY), chosen)
    }

    @Test
    fun theInternetStillGoesThroughTheSystemProxy() {
        useSystemProxy()

        assertEquals(listOf(proxy), LanDirectProxySelector.select(URI("https://example.com")))
    }

    @Test
    fun withNoSystemSelectorTheConnectionIsDirect() {
        ProxySelector.setDefault(null)

        assertEquals(listOf(Proxy.NO_PROXY), LanDirectProxySelector.select(URI("https://example.com")))
        assertEquals(listOf(Proxy.NO_PROXY), LanDirectProxySelector.select(null))
        LanDirectProxySelector.connectFailed(null, null, null)
    }

    @Test
    fun aFailedProxyConnectionIsPassedOn() {
        useSystemProxy()
        val uri = URI("https://example.com")

        val address = InetSocketAddress.createUnresolved("proxy.example", 8080)
        LanDirectProxySelector.connectFailed(uri, address, IOException())

        assertEquals(listOf<URI?>(uri), failed)
    }
}
