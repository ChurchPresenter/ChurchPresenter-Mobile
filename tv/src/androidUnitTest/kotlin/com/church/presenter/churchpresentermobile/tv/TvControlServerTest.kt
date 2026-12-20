package com.church.presenter.churchpresentermobile.tv

import android.app.Activity
import android.content.Context
import android.provider.Settings
import com.church.presenter.churchpresentermobile.util.ActivityHolder
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.HttpStatusCode
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** A phone telling a TV what to show, over a real socket on this machine. */
class TvControlServerTest {

    private val server = TvControlServer()
    private val client = HttpClient(OkHttp)
    private val tv = FoundService("Lobby", "127.0.0.1", TV_CONTROL_PORT)
    private val phone = TvSource("Pixel", "192.168.1.20", 8766)

    private val activity = mockk<Activity> {
        every { isFinishing } returns false
        every { isDestroyed } returns false
        every { contentResolver } returns mockk()
        every { applicationContext.getSystemService(Context.NSD_SERVICE) } returns null
    }

    @BeforeTest
    fun nameTheTv() {
        mockkStatic(Settings.Global::class)
        every { Settings.Global.getString(any(), any()) } returns "Lobby"
        ActivityHolder.attach(activity)
    }

    @AfterTest
    fun stop() {
        server.stop()
        client.close()
        ActivityHolder.detach(activity)
        unmockkStatic(Settings.Global::class)
    }

    private fun listening(block: suspend CoroutineScope.() -> Unit) = runBlocking {
        withTimeout(TEST_BUDGET_MS) {
            server.start()
            block()
        }
    }

    @Test
    fun `a phone asking the TV to show it is passed on once`() = listening {
        assertEquals(true, showOnTv(client, tv, phone).isSuccess)
        assertEquals(phone, server.requested.value)

        server.consume()
        assertNull(server.requested.value)
    }

    @Test
    fun `a request the TV cannot read is refused and changes nothing`() = listening {
        val answer = client.post("http://127.0.0.1:$TV_CONTROL_PORT$TV_SHOW_PATH") { setBody("not a source") }

        assertEquals(HttpStatusCode.BadRequest, answer.status)
        assertNull(server.requested.value)
    }

    @Test
    fun `every request to go home counts so a second one is noticed`() = listening {
        clearTv(client, tv)
        clearTv(client, tv)

        assertEquals(2, server.home.value)
    }

    @Test
    fun `starting twice keeps the one listener and stopping frees it`() = listening {
        server.start()
        assertEquals(true, clearTv(client, tv).isSuccess)

        server.stop()
        assertEquals(false, clearTv(client, tv).isSuccess)
    }

    private companion object {
        const val TEST_BUDGET_MS = 20_000L
    }
}
