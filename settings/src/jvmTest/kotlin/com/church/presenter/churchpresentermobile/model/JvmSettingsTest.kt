package com.church.presenter.churchpresentermobile.model

import com.church.presenter.churchpresentermobile.network.ApiConstants
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/**
 * The JVM target is a test host, not a shipping app: its store lives in memory and it claims none
 * of the capabilities a phone has, so nothing downstream ever tries to present from it.
 */
class JvmSettingsTest {

    @Test
    fun `the JVM store reads back what it was given and defaults otherwise`() {
        val storage = createSettingsStorage()

        assertEquals("fallback", storage.getString("name", "fallback"))
        assertEquals(7, storage.getInt("count", 7))

        storage.putString("name", "Sam")
        storage.putInt("count", 3)

        assertEquals("Sam", storage.getString("name", "fallback"))
        assertEquals(3, storage.getInt("count", 7))
    }

    @Test
    fun `each JVM store starts empty`() {
        createSettingsStorage().putString("name", "Sam")

        assertEquals("", createSettingsStorage().getString("name", ""))
    }

    @Test
    fun `the JVM host points at the documented default desktop`() {
        assertEquals(ApiConstants.DEFAULT_HOST, resolveDefaultHost())
        assertEquals(ApiConstants.DEFAULT_HOST, AppSettings().host)
    }

    @Test
    fun `the JVM host can do nothing a phone can`() {
        assertFalse(supportsStandalone)
        assertFalse(supportsEmbeddedServer)
        assertFalse(supportsExternalDisplay)
        assertFalse(isForegroundOnlyServer)
        assertFalse(canOpenMirroringSettings)
        assertEquals(MirroringRoute.NONE, mirroringRoute)
        // Nothing to open; it must simply not throw.
        openMirroringSettings()
    }

    @Test
    fun `asking for standalone on the JVM host stores remote`() {
        val settings = AppSettings()

        settings.appMode = AppMode.STANDALONE

        assertEquals(AppMode.REMOTE, settings.appMode)
    }
}
