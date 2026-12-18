package com.church.presenter.churchpresentermobile.model

import android.content.Context
import android.content.Intent
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.util.clearAppContext
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.unmockkAll
import io.mockk.verify
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * What an Android phone can do, and the cast picker it opens. The context is process-wide, so each
 * test sets the one it needs and clears it after.
 */
class PlatformCapabilitiesAndroidTest {

    @AfterTest
    fun forgetContext() {
        clearAppContext()
        unmockkAll()
    }

    @Test
    fun `an Android phone can present standalone and casts to mirror`() {
        assertTrue(supportsStandalone)
        assertTrue(supportsEmbeddedServer)
        assertTrue(supportsExternalDisplay)
        assertTrue(canOpenMirroringSettings)
        assertEquals(false, isForegroundOnlyServer)
        assertEquals(MirroringRoute.CAST, mirroringRoute)
    }

    @Test
    fun `asking for standalone on Android keeps it`() {
        val settings = AppSettings(InMemorySettingsStorage())

        settings.appMode = AppMode.STANDALONE

        assertEquals(AppMode.STANDALONE, settings.appMode)
    }

    @Test
    fun `opening the mirroring settings starts an activity`() {
        // The stub android.jar's Intent answers null from addFlags; a real one returns itself.
        mockkConstructor(Intent::class)
        every { anyConstructed<Intent>().addFlags(any()) } answers { self as Intent }
        val context = mockk<Context>(relaxed = true)
        every { context.applicationContext } returns context
        initSettingsContext(context)

        openMirroringSettings()

        verify { context.startActivity(any<Intent>()) }
    }

    @Test
    fun `a phone with no cast settings screen does not crash`() {
        // Some OEM builds ship ACTION_CAST_SETTINGS with no activity behind it.
        val context = mockk<Context>(relaxed = true)
        every { context.applicationContext } returns context
        every { context.startActivity(any()) } throws IllegalStateException("No Activity found")
        initSettingsContext(context)

        openMirroringSettings()
    }

    @Test
    fun `with no context there is nothing to open`() {
        clearAppContext()

        openMirroringSettings()
    }
}
