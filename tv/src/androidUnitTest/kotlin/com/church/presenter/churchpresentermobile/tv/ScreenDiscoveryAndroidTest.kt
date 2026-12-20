package com.church.presenter.churchpresentermobile.tv

import android.app.Activity
import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import com.church.presenter.churchpresentermobile.util.ActivityHolder
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Finding screens on the network, and being found, against an `NsdManager` the test answers for. */
class ScreenDiscoveryAndroidTest {

    private val browsing = mutableListOf<NsdManager.DiscoveryListener>()
    private val advertising = mutableListOf<NsdManager.RegistrationListener>()
    private val resolving = mutableListOf<Pair<NsdServiceInfo, NsdManager.ResolveListener>>()

    private val nsd = mockk<NsdManager>(relaxUnitFun = true)
    private val activity = mockk<Activity>()

    @BeforeTest
    fun attachAPhone() {
        every { nsd.discoverServices(any<String>(), any(), any<NsdManager.DiscoveryListener>()) } answers {
            browsing += thirdArg<NsdManager.DiscoveryListener>()
        }
        every { nsd.registerService(any(), any<Int>(), any<NsdManager.RegistrationListener>()) } answers {
            advertising += thirdArg<NsdManager.RegistrationListener>()
        }
        @Suppress("DEPRECATION") // What the code under test calls: the replacement is API 34+.
        every { nsd.resolveService(any(), any<NsdManager.ResolveListener>()) } answers {
            resolving += firstArg<NsdServiceInfo>() to secondArg<NsdManager.ResolveListener>()
        }
        every { activity.isFinishing } returns false
        every { activity.isDestroyed } returns false
        every { activity.applicationContext.getSystemService(Context.NSD_SERVICE) } returns nsd
        ActivityHolder.attach(activity)
    }

    @AfterTest
    fun leaveNothingRunning() {
        PhoneAdvert.stop()
        ActivityHolder.detach(activity)
    }

    private fun service(name: String, address: String? = null, port: Int = 8766): NsdServiceInfo = mockk {
        every { serviceName } returns name
        every { host } returns address?.let { mockk { every { hostAddress } returns it } }
        every { this@mockk.port } returns port
    }

    private fun answer(address: String?) {
        val (info, listener) = resolving.removeAt(0)
        listener.onServiceResolved(service(info.serviceName, address))
    }

    // ── Finding ──────────────────────────────────────────────────────────

    @Test
    fun `a screen is listed once its address is known`() {
        val finder = ServiceFinder(TV_SERVICE_TYPE).apply { start() }

        browsing.single().onDiscoveryStarted(TV_SERVICE_TYPE)
        browsing.single().onServiceFound(service("Lobby"))
        assertTrue(finder.found.value.isEmpty())
        answer("192.168.1.30")

        assertEquals(listOf(FoundService("Lobby", "192.168.1.30", 8766)), finder.found.value)
    }

    @Test
    fun `screens found together are resolved one at a time`() {
        val finder = ServiceFinder(TV_SERVICE_TYPE).apply { start() }

        browsing.single().onServiceFound(service("Lobby"))
        browsing.single().onServiceFound(service("Nursery"))
        assertEquals(1, resolving.size)
        answer("192.168.1.30")
        assertEquals(1, resolving.size)
        answer("192.168.1.31")

        assertEquals(listOf("Lobby", "Nursery"), finder.found.value.map { it.name })
    }

    @Test
    fun `a screen that cannot be resolved does not hold up the next`() {
        val finder = ServiceFinder(TV_SERVICE_TYPE).apply { start() }

        browsing.single().onServiceFound(service("Gone"))
        browsing.single().onServiceFound(service("Lobby"))
        val (gone, listener) = resolving.removeAt(0)
        listener.onResolveFailed(gone, NsdManager.FAILURE_INTERNAL_ERROR)
        answer("192.168.1.30")

        assertEquals(listOf("Lobby"), finder.found.value.map { it.name })
    }

    @Test
    fun `a screen with no address is left out`() {
        val finder = ServiceFinder(TV_SERVICE_TYPE).apply { start() }

        browsing.single().onServiceFound(service("Lobby"))
        answer(address = null)

        assertTrue(finder.found.value.isEmpty())
    }

    @Test
    fun `a screen that stops advertising drops off the list`() {
        val finder = ServiceFinder(TV_SERVICE_TYPE).apply { start() }
        browsing.single().onServiceFound(service("Lobby"))
        answer("192.168.1.30")

        browsing.single().onServiceLost(service("Lobby"))

        assertTrue(finder.found.value.isEmpty())
    }

    @Test
    fun `starting twice browses once and stopping ends it`() {
        val finder = ServiceFinder(TV_SERVICE_TYPE)
        finder.start()
        finder.start()
        val listener = browsing.single()

        finder.stop()
        finder.stop()
        listener.onDiscoveryStopped(TV_SERVICE_TYPE)
        listener.onStopDiscoveryFailed(TV_SERVICE_TYPE, NsdManager.FAILURE_INTERNAL_ERROR)

        verify(exactly = 1) { nsd.stopServiceDiscovery(listener) }
    }

    @Test
    fun `a search the system refuses can be started again`() {
        every { nsd.discoverServices(any<String>(), any(), any<NsdManager.DiscoveryListener>()) } throws
            SecurityException("no")
        val finder = ServiceFinder(TV_SERVICE_TYPE)
        finder.start()

        every { nsd.discoverServices(any<String>(), any(), any<NsdManager.DiscoveryListener>()) } answers {
            browsing += thirdArg<NsdManager.DiscoveryListener>()
        }
        finder.start()

        browsing.single().onStartDiscoveryFailed(TV_SERVICE_TYPE, NsdManager.FAILURE_MAX_LIMIT)
        assertTrue(finder.found.value.isEmpty())
    }

    @Test
    fun `with no activity nothing is searched for`() {
        ActivityHolder.detach(activity)

        ServiceFinder(TV_SERVICE_TYPE).start()
        PhoneAdvert.start(8766)

        assertTrue(browsing.isEmpty())
        assertTrue(advertising.isEmpty())
    }

    // ── Being found ──────────────────────────────────────────────────────

    @Test
    fun `a new port replaces the old advert`() {
        PhoneAdvert.start(8766)
        PhoneAdvert.start(8767)

        assertEquals(2, advertising.size)
        verify(exactly = 1) { nsd.unregisterService(advertising.first()) }
        verify(exactly = 0) { nsd.unregisterService(advertising.last()) }
    }

    @Test
    fun `stopping withdraws the advert once`() {
        PhoneAdvert.start(8766)
        val advert = advertising.single()
        advert.onServiceRegistered(service("ChurchPresenter"))

        PhoneAdvert.stop()
        PhoneAdvert.stop()
        advert.onServiceUnregistered(service("ChurchPresenter"))
        advert.onUnregistrationFailed(service("ChurchPresenter"), NsdManager.FAILURE_INTERNAL_ERROR)

        verify(exactly = 1) { nsd.unregisterService(advert) }
    }

    @Test
    fun `an advert the system refuses is not withdrawn`() {
        every { nsd.registerService(any(), any<Int>(), any<NsdManager.RegistrationListener>()) } throws
            IllegalArgumentException("no")

        PhoneAdvert.start(8766)
        PhoneAdvert.stop()

        verify(exactly = 0) { nsd.unregisterService(any()) }
    }

    @Test
    fun `an advert that fails later leaves the app running`() {
        PhoneAdvert.start(8766)

        advertising.single().onRegistrationFailed(service("ChurchPresenter"), NsdManager.FAILURE_MAX_LIMIT)
        PhoneAdvert.stop()

        verify(exactly = 1) { nsd.unregisterService(advertising.single()) }
    }

    // ── What kind of device this is ──────────────────────────────────────

    private fun deviceOf(uiMode: Int?): Context = mockk {
        every { getSystemService(Context.UI_MODE_SERVICE) } returns
            uiMode?.let { mode -> mockk<UiModeManager> { every { currentModeType } returns mode } }
    }

    @Test
    fun `only a television starts as a screen`() {
        assertTrue(deviceOf(Configuration.UI_MODE_TYPE_TELEVISION).isTelevision())
        assertFalse(deviceOf(Configuration.UI_MODE_TYPE_NORMAL).isTelevision())
        assertFalse(deviceOf(null).isTelevision())
    }

    @Test
    fun `an advert outlives the screen that started it without trouble`() {
        PhoneAdvert.start(8766)
        assertEquals(1, advertising.size)

        ActivityHolder.detach(activity)
        PhoneAdvert.stop()

        verify(exactly = 0) { nsd.unregisterService(any()) }
    }
}
