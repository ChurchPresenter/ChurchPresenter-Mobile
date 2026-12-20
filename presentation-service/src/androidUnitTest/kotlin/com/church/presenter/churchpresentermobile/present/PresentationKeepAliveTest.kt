package com.church.presenter.churchpresentermobile.present

import android.app.Activity
import com.church.presenter.churchpresentermobile.testutil.RecordingContext
import com.church.presenter.churchpresentermobile.util.ActivityHolder
import io.mockk.every
import io.mockk.mockk
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the app calls to keep the phone serving, which needs an open screen to start from. */
class PresentationKeepAliveTest {

    private val context = RecordingContext()
    private val activity = mockk<Activity>(relaxed = true) { every { applicationContext } returns context }

    @AfterTest
    fun close() = ActivityHolder.detach(activity)

    @Test
    fun `with the app open it starts and stops the service`() {
        ActivityHolder.attach(activity)

        PresentationKeepAlive.start("http://192.168.1.5:8766")
        PresentationKeepAlive.show(null)
        PresentationKeepAlive.stop()

        assertEquals(1, context.startedServices.size)
        assertEquals(1, context.stopCount)
    }

    @Test
    fun `with no screen open there is nothing to start`() {
        PresentationKeepAlive.start("http://192.168.1.5:8766")
        PresentationKeepAlive.show(null)
        PresentationKeepAlive.stop()

        assertEquals(emptyList(), context.startedServices)
        assertEquals(0, context.stopCount)
    }
}
