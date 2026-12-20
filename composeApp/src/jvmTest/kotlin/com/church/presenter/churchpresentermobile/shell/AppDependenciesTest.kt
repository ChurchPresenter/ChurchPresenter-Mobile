package com.church.presenter.churchpresentermobile.shell

import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.LocalVideo
import com.church.presenter.churchpresentermobile.model.Slide
import com.church.presenter.churchpresentermobile.model.SlideKind
import com.church.presenter.churchpresentermobile.present.LocalVideoFiles
import com.church.presenter.churchpresentermobile.testutil.FakeOutputSink
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** The app's pieces as it puts them together, without drawing any of it. */
class AppDependenciesTest {

    private val mode = MutableStateFlow(AppMode.STANDALONE)
    private val app = AppDependencies(AppSettings(InMemorySettingsStorage()), mode, now = { 1_000L }, newId = { "id" })
    private val presentation = app.presentation

    @AfterTest
    fun close() {
        app.desktop.closeClient()
        LocalVideoFiles.resolve = { null }
    }

    @Test
    fun nothingIsRegisteredOrAttachedUntilItIsRun() {
        assertTrue(presentation.outputs.all().isEmpty())
        assertNull(presentation.photos.baseUrl.value)
    }

    @Test
    fun onlyTheOutputsThisDeviceHasAreRegistered() {
        presentation.registerOutputs(externalDisplay = null, servesWebPage = false)
        assertTrue(presentation.outputs.all().isEmpty())

        val display = FakeOutputSink(id = "display")
        presentation.registerOutputs(externalDisplay = display, servesWebPage = true)

        assertEquals(2, presentation.outputs.all().size)
        assertSame(display, presentation.outputs.sink("display"))
        assertTrue(presentation.outputs.statuses.value.none { it.isAttached }, "registering attaches nothing")
    }

    @Test
    fun outputsAreAttachedOnlyInStandalone() = runTest {
        val display = FakeOutputSink()
        presentation.registerOutputs(externalDisplay = display, servesWebPage = false)

        presentation.attachOutputsFor(AppMode.STANDALONE)
        assertTrue(presentation.outputs.hasAttachedSink)

        listOf(AppMode.REMOTE, AppMode.CALENDAR).forEach {
            presentation.attachOutputsFor(it)
            assertFalse(presentation.outputs.hasAttachedSink, "still attached in $it")
        }
        assertEquals(1, display.attachCount)
    }

    @Test
    fun theEngineAsksTheTransportHowAVideoShouldBePlaying() {
        val url = "http://phone/video/id"
        presentation.videoTransport.load(LocalVideo(id = "id", title = "Clip", fileName = "clip.mp4"), url)

        assertNotNull(presentation.engine.videoCue(Slide(kind = SlideKind.VIDEO, mediaUrl = url)))
    }
}
