package com.church.presenter.churchpresentermobile

import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.initSettingsContext
import com.church.presenter.churchpresentermobile.testutil.RecordingContext
import com.church.presenter.churchpresentermobile.util.Analytics
import com.church.presenter.churchpresentermobile.util.CrashReporting
import com.church.presenter.churchpresentermobile.util.Logger
import com.church.presenter.churchpresentermobile.util.clearAppContext
import com.church.presenter.churchpresentermobile.util.isDebugBuild
import io.mockk.every
import io.mockk.mockkObject
import io.mockk.spyk
import io.mockk.unmockkAll
import io.mockk.verify
import io.mockk.verifyOrder
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** What happens before any screen: crash reporting starts, and the operator's privacy choice is put back. */
class ChurchPresenterAppTest {

    private val context = RecordingContext()
    private val app = spyk(ChurchPresenterApp()) { every { applicationContext } returns context }

    @BeforeTest
    fun standInForTheServices() {
        mockkObject(CrashReporting, Analytics)
        every { CrashReporting.initSentry(any(), any(), any()) } returns Unit
        every { CrashReporting.setEnabled(any()) } returns Unit
        every { Analytics.init() } returns Unit
        every { Analytics.setEnabled(any()) } returns Unit
    }

    @AfterTest
    fun restore() {
        unmockkAll()
        clearAppContext()
        Logger.enabled = false
    }

    @Test
    fun `whether the app may report is decided by what the operator chose last time`() {
        listOf(false, true).forEach { allowed ->
            initSettingsContext(context)
            AppSettings().isTelemetryEnabled = allowed

            app.onCreate()

            verify { CrashReporting.setEnabled(allowed) }
            verify { Analytics.setEnabled(allowed) }
        }
    }

    @Test
    fun `logging is on in a debug build and off in a release one`() {
        Logger.enabled = !isDebugBuild

        app.onCreate()

        assertEquals(isDebugBuild, Logger.enabled)
    }

    @Test
    fun `crash reporting is started before the choice is applied to it`() {
        app.onCreate()

        verifyOrder {
            CrashReporting.initSentry(app, any(), any())
            CrashReporting.setEnabled(any())
        }
    }
}
