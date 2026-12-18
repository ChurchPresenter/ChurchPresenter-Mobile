package com.church.presenter.churchpresentermobile

import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.church.presenter.churchpresentermobile.util.initAppContext
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import io.mockk.verify
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The Android platform basics: the name an operator reads when approving a connection, and the
 * link out to a browser.
 *
 * `Settings.Global` is stubbed with MockK; everything else runs against the stub android.jar.
 */
class PlatformAndroidTest {

    @AfterTest
    fun unmock() = unmockkAll()

    private fun contextNamed(name: String?): Context {
        val context = mockk<Context>(relaxed = true)
        every { context.applicationContext } returns context
        mockkStatic(Settings.Global::class)
        every { Settings.Global.getString(any(), Settings.Global.DEVICE_NAME) } returns name
        initAppContext(context)
        return context
    }

    @Test
    fun `the name the owner gave the phone is the one reported`() {
        contextNamed("Sam's phone")

        assertEquals("Sam's phone", deviceName())
    }

    @Test
    fun `a phone never named falls back to its model rather than nothing`() {
        contextNamed(null)

        // The stub android.jar has no real manufacturer or model; what matters is that the
        // fallback is used, not the empty setting.
        assertTrue(deviceName().isNotBlank())
    }

    @Test
    fun `a blank name counts as no name`() {
        contextNamed("   ")

        assertTrue(deviceName().isNotBlank())
        assertTrue(deviceName() != "   ")
    }

    @Test
    fun `a settings read that fails still yields a name`() {
        contextNamed(null)
        every { Settings.Global.getString(any(), any()) } throws SecurityException("denied")

        assertTrue(deviceName().isNotBlank())
    }

    @Test
    fun `opening a link starts an activity`() {
        val context = contextNamed(null)

        openUrl("https://example.com")

        verify { context.startActivity(any<Intent>()) }
    }

    @Test
    fun `the platform is tagged android`() {
        assertEquals("android", getPlatform().os)
        assertTrue(getPlatform().name.startsWith("Android"))
    }

    @Test
    fun `the store link is the Play listing`() {
        assertTrue(storeReviewUrl?.startsWith("https://play.google.com/") == true)
    }
}
