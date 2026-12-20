package com.church.presenter.churchpresentermobile.present

import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.SocketException
import java.util.Collections
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Covers what [localIpAddress] is allowed to return.
 *
 * This is the number the operator reads off the phone and types into a TV, so
 * the shape of it is the whole contract: an IPv4 address another device on the
 * hall's network can reach, or nothing at all. A loopback or IPv6 address here
 * would be typed in and silently fail to connect, with no way for the operator
 * to tell why.
 *
 * The implementation walks `java.net.NetworkInterface`, which is real on the
 * unit-test JVM, so most of these run against the machine's actual interfaces and
 * assert the contract rather than a particular address — a build agent with no
 * network is a legitimate "no address" case. Which of several is chosen needs a
 * phone's own interfaces, which those tests stand in for.
 */
class NetworkInfoAndroidTest {

    private val ipv4 = Regex("""^\d{1,3}\.\d{1,3}\.\d{1,3}\.\d{1,3}$""")

    @Test
    fun `the answer is either an IPv4 address or nothing`() {
        val address = localIpAddress()

        assertTrue(address == null || ipv4.matches(address), "not an IPv4 address: $address")
    }

    @Test
    fun `loopback is never offered`() {
        // 127.0.0.1 is reachable only from the phone itself; a TV typing it in
        // would reach its own web server, or nothing.
        val address = localIpAddress()

        assertTrue(address == null || !address.startsWith("127."), "loopback offered: $address")
    }

    @Test
    fun `an IPv6 address is never offered`() {
        // The display page's URL is built by string concatenation, so an IPv6
        // address would need brackets it never gets.
        val address = localIpAddress()

        assertTrue(address == null || !address.contains(':'), "IPv6 offered: $address")
    }

    @Test
    fun `every octet is in range`() {
        val address = localIpAddress() ?: return

        assertTrue(address.split('.').all { it.toInt() in 0..255 }, "bad octet in $address")
    }

    @Test
    fun `asking twice gives the same answer`() {
        // Nothing is cached, so this is only true if the choice between several
        // interfaces is deterministic — otherwise the URL on the phone and the
        // one the server bound to could disagree.
        assertEquals(localIpAddress(), localIpAddress())
    }

    @Test
    fun `the address is never blank`() {
        // The implementation drops empty host strings rather than passing them on;
        // an empty one would build the URL "http://:8080".
        val address = localIpAddress()

        assertTrue(address == null || address.isNotBlank())
    }

    // ── Choosing between a phone's interfaces ────────────────────────────

    @AfterTest
    fun releaseInterfaces() = unmockkStatic(NetworkInterface::class)

    private fun interfaceOf(
        name: String,
        vararg addresses: InetAddress,
        up: Boolean = true,
        loopback: Boolean = false,
    ): NetworkInterface = mockk {
        every { this@mockk.name } returns name
        every { isUp } returns up
        every { isLoopback } returns loopback
        every { inetAddresses } answers { Collections.enumeration(addresses.toList()) }
    }

    private fun ip(address: String): InetAddress = InetAddress.getByName(address)

    private fun phoneHas(vararg interfaces: NetworkInterface) {
        mockkStatic(NetworkInterface::class)
        every { NetworkInterface.getNetworkInterfaces() } answers { Collections.enumeration(interfaces.toList()) }
    }

    @Test
    fun `Wi-Fi is offered ahead of mobile data a TV could never reach`() {
        phoneHas(interfaceOf("rmnet0", ip("100.64.0.9")), interfaceOf("wlan0", ip("fe80::1"), ip("192.168.1.20")))

        assertEquals("192.168.1.20", localIpAddress())
    }

    @Test
    fun `the phone's own hotspot counts as Wi-Fi`() {
        phoneHas(interfaceOf("rmnet0", ip("100.64.0.9")), interfaceOf("swlan0", ip("192.168.43.1")))

        assertEquals("192.168.43.1", localIpAddress())
    }

    @Test
    fun `an interface that is down or only the phone itself is passed over for whatever is left`() {
        phoneHas(
            interfaceOf("wlan0", ip("192.168.1.20"), up = false),
            interfaceOf("lo", ip("127.0.0.1"), loopback = true),
            interfaceOf("eth0", ip("127.0.0.2"), ip("10.0.0.5")),
        )

        assertEquals("10.0.0.5", localIpAddress())
    }

    @Test
    fun `an address with no text is not offered`() {
        val nameless = listOf(null, "").map { text ->
            mockk<Inet4Address> {
                every { isLoopbackAddress } returns false
                every { hostAddress } returns text
            }
        }
        phoneHas(interfaceOf("wlan0", *nameless.toTypedArray()))

        assertNull(localIpAddress())
    }

    @Test
    fun `a phone that will not list its interfaces has no address rather than crashing`() {
        mockkStatic(NetworkInterface::class)
        every { NetworkInterface.getNetworkInterfaces() } throws SocketException("denied")

        assertNull(localIpAddress())
    }
}
