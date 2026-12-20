package com.church.presenter.churchpresentermobile.ui.standalone

import android.app.Activity
import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.provider.Settings
import com.church.presenter.churchpresentermobile.tv.TV_CONTROL_PORT
import com.church.presenter.churchpresentermobile.tv.TvControlServer
import com.church.presenter.churchpresentermobile.tv.TvSource
import com.church.presenter.churchpresentermobile.ui.ComposedTv
import com.church.presenter.churchpresentermobile.util.ActivityHolder
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import java.io.File
import java.net.InetAddress
import java.nio.file.Files
import kotlin.coroutines.ContinuationInterceptor
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The phone's list of TVs with one on the network: an `NsdManager` the test answers for finds it, and a tap
 * reaches its real listener over a socket on this machine. Real time with a hard budget, for that socket.
 */
class TvPickerLiveTest {

    private val files: File = Files.createTempDirectory("tv-picker").toFile()
    private val phone = TvSource("Pixel", "192.168.1.20", 8766)
    private val tv = TvControlServer()

    private val lobby = mockk<NsdServiceInfo> {
        every { serviceName } returns "Lobby"
        @Suppress("DEPRECATION") // What the code under test reads: the replacement is API 34+.
        every { host } returns InetAddress.getByName("127.0.0.1")
        every { port } returns TV_CONTROL_PORT
    }
    private val nsd = mockk<NsdManager>(relaxUnitFun = true) {
        every { discoverServices(any<String>(), any(), any<NsdManager.DiscoveryListener>()) } answers {
            thirdArg<NsdManager.DiscoveryListener>().onServiceFound(lobby)
        }
        @Suppress("DEPRECATION")
        every { resolveService(any(), any<NsdManager.ResolveListener>()) } answers {
            secondArg<NsdManager.ResolveListener>().onServiceResolved(lobby)
        }
    }
    private val activity = mockk<Activity> {
        every { isFinishing } returns false
        every { isDestroyed } returns false
        every { contentResolver } returns mockk()
        every { applicationContext.getSystemService(Context.NSD_SERVICE) } returns nsd
    }

    @BeforeTest
    fun joinTheNetwork() {
        mockkStatic(Settings.Global::class)
        every { Settings.Global.getString(any(), any()) } returns "Lobby"
        ActivityHolder.attach(activity)
    }

    @AfterTest
    fun leaveTheNetwork() {
        tv.stop()
        ActivityHolder.detach(activity)
        unmockkStatic(Settings.Global::class)
        Dispatchers.resetMain()
        files.deleteRecursively()
    }

    @Test
    fun `tapping a TV shows this phone on it and one that has gone says so`() = runBlocking {
        Dispatchers.setMain(coroutineContext[ContinuationInterceptor] as CoroutineDispatcher)
        tv.start()
        withTimeout(TEST_BUDGET_MS) {
            coroutineScope {
                val screen = ComposedTv(files, this)
                try {
                    screen.show { TvPicker(phone) }
                    screen.until { TvPickerTags.tv("Lobby") in screen.tags() }

                    screen.click(TvPickerTags.tv("Lobby"))
                    screen.until { TvPickerTags.tvStop("Lobby") in screen.tags() }
                    assertEquals(phone, tv.requested.value)

                    screen.click(TvPickerTags.tvStop("Lobby"))
                    screen.until { TvPickerTags.tvStop("Lobby") !in screen.tags() }
                    assertEquals(1, tv.home.value)

                    tv.stop()
                    screen.click(TvPickerTags.tv("Lobby"))
                    screen.until { TvPickerTags.tvFailed("Lobby") in screen.tags() }
                } finally {
                    screen.leave()
                }
            }
        }
    }

    private companion object {
        const val TEST_BUDGET_MS = 20_000L
    }
}
