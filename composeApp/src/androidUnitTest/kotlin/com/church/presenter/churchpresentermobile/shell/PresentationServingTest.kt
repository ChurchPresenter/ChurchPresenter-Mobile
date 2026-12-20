package com.church.presenter.churchpresentermobile.shell

import android.app.Activity
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.present.LocalVideoFiles
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.RecordingContext
import com.church.presenter.churchpresentermobile.util.ActivityHolder
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** What the phone does while it serves the web page: it stays awake, and its photos have an address. */
class PresentationServingTest {

    private val context = RecordingContext()
    private val activity = mockk<Activity>(relaxed = true) { every { applicationContext } returns context }
    private val app = AppDependencies(
        AppSettings(InMemorySettingsStorage()),
        MutableStateFlow(AppMode.STANDALONE),
        now = { 1_000L },
        newId = { "id" },
    )

    @BeforeTest
    fun open() = ActivityHolder.attach(activity)

    @AfterTest
    fun close() {
        ActivityHolder.detach(activity)
        app.desktop.closeClient()
        LocalVideoFiles.resolve = { null }
    }

    @Test
    fun `the phone is kept awake from the page being served until it stops`() {
        app.presentation.servedFrom("http://192.168.1.5:8766")

        assertEquals(1, context.startedServices.size)
        assertEquals(0, context.stopCount)
        assertEquals("http://192.168.1.5:8766", app.presentation.photos.baseUrl.value)

        app.presentation.servedFrom(null)

        assertEquals(1, context.startedServices.size)
        assertEquals(1, context.stopCount)
        assertNull(app.presentation.photos.baseUrl.value)
    }
}
