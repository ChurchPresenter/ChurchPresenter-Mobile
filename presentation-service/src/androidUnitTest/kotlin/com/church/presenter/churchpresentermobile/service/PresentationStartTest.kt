package com.church.presenter.churchpresentermobile.service

import android.app.Notification
import android.content.Intent
import android.media.session.MediaSession
import com.church.presenter.churchpresentermobile.present.NowShowing
import com.church.presenter.churchpresentermobile.testutil.RecordingContext
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.spyk
import io.mockk.unmockkAll
import io.mockk.verify
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/** What the service puts up as it starts. The drawing itself is [PresentationNotificationTest]'s. */
class PresentationStartTest {

    private val drawn = mockk<Notification>()
    private val context = RecordingContext()
    private val service = spyk(PresentationForegroundService()) {
        every { applicationContext } returns context
        every { getSystemService(any<String>()) } returns null
    }

    @BeforeTest
    fun standInForTheDrawing() {
        mockkStatic(::buildPresentationNotification)
        every { buildPresentationNotification(any(), any(), any(), any()) } returns drawn
        standInForThePlayer()
    }

    @AfterTest
    fun restore() {
        service.onDestroy()
        PresentationForegroundService.show(context, null)
        unmockkAll()
    }

    private fun start(url: String) =
        service.onStartCommand(mockk(relaxed = true) { every { getStringExtra(any()) } returns url }, 0, 1)

    @Test
    fun `a slide loaded before the service starts is pictured when it does`() {
        val slide = mockk<NowShowing>()
        PresentationForegroundService.show(context, slide)

        start(ADDRESS)

        verify { buildPresentationNotification(service, ADDRESS, slide, any()) }
        verify { service.startForeground(any(), drawn) }
    }

    @Test
    fun `starting again keeps the same player and stopping releases it once`() {
        start(ADDRESS)
        start("http://192.168.1.6:8766")
        service.onDestroy()
        service.onDestroy()

        verify(exactly = 1) { anyConstructed<MediaSession>().release() }
    }

    @Test
    fun `closing with no screen open still stops serving`() {
        service.onTaskRemoved(Intent())

        verify { service.stopSelf() }
    }

    private companion object {
        const val ADDRESS = "http://192.168.1.5:8766"
    }
}
