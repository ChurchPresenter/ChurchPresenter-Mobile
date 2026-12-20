package com.church.presenter.churchpresentermobile.ui.tv

import android.app.Activity
import android.content.Context
import android.provider.Settings
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.tv.FoundService
import com.church.presenter.churchpresentermobile.tv.SourceKind
import com.church.presenter.churchpresentermobile.tv.TV_CONTROL_PORT
import com.church.presenter.churchpresentermobile.tv.TvSource
import com.church.presenter.churchpresentermobile.tv.clearTv
import com.church.presenter.churchpresentermobile.tv.showOnTv
import com.church.presenter.churchpresentermobile.ui.ComposedTv
import com.church.presenter.churchpresentermobile.util.ActivityHolder
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The whole TV app with a remote in one hand and a phone in the other: Back goes one step out, and a phone
 * can put itself on the screen from any page. Real time with a hard budget, because the phone asks over a
 * real socket on this machine.
 */
class TvRemoteLiveTest {

    private val files: File = Files.createTempDirectory("tv-remote").toFile()
    private val settings = AppSettings(InMemorySettingsStorage())
    private val client = HttpClient(OkHttp)
    private val lobby = FoundService("Lobby", "127.0.0.1", TV_CONTROL_PORT)
    private val phone = TvSource("Pixel", "127.0.0.1", 1)
    private val desktop = TvSource("Main hall", "127.0.0.1", 2, SourceKind.DESKTOP)
    private var exits = 0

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
    fun cleanUp() {
        ActivityHolder.detach(activity)
        unmockkStatic(Settings.Global::class)
        client.close()
        files.deleteRecursively()
    }

    private fun onTv(block: suspend ComposedTv.() -> Unit) = runBlocking {
        withTimeout(TEST_BUDGET_MS) {
            coroutineScope {
                val tv = ComposedTv(files, this)
                try {
                    tv.show { TestTvApp(settings, onExit = { exits++ }) }
                    tv.block()
                } finally {
                    tv.leave()
                }
            }
        }
    }

    @Test
    fun `back on the home page leaves and back anywhere else goes one step out`() = onTv {
        back()
        assertEquals(1, exits)

        click(TvTags.HOME_LIVE)
        until { TvTags.ADDRESS in tags() }
        back()
        until { TvTags.HOME_LIVE in tags() }
        assertEquals(1, exits)
    }

    @Test
    fun `a phone puts itself on the TV and takes itself off again`() = onTv {
        assertTrue(showOnTv(client, lobby, phone).isSuccess)
        until { TvTags.LIVE in tags() }
        assertEquals(phone, settings.tvLastSource)

        assertTrue(clearTv(client, lobby).isSuccess)
        until { TvTags.HOME_LIVE in tags() }
        assertNull(settings.tvLastSource)
    }

    @Test
    fun `back from a phone's slides forgets it so a restart does not jump back in`() = onTv {
        assertTrue(showOnTv(client, lobby, phone).isSuccess)
        until { TvTags.LIVE in tags() }

        back()
        until { TvTags.ADDRESS in tags() }

        assertNull(settings.tvLastSource)
    }

    @Test
    fun `a computer sent from a phone is asked which output to show`() = onTv {
        assertTrue(showOnTv(client, lobby, desktop).isSuccess)
        until { TvTags.NO_OUTPUTS in tags() }
        assertNull(settings.tvLastSource)

        back()
        until { TvTags.ADDRESS in tags() }
    }

    private companion object {
        const val TEST_BUDGET_MS = 20_000L
    }
}
