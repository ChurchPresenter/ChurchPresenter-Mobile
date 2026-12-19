package com.church.presenter.churchpresentermobile.viewmodel

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppModeHolder
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.Presentation
import com.church.presenter.churchpresentermobile.model.ToastEvent
import com.church.presenter.churchpresentermobile.network.PresentationService
import com.church.presenter.churchpresentermobile.network.WsMessageType
import com.church.presenter.churchpresentermobile.network.WsSender
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.mockClient
import com.church.presenter.churchpresentermobile.testutil.runVmTest
import com.church.presenter.churchpresentermobile.testutil.runVmTestUnconfined
import com.church.presenter.churchpresentermobile.testutil.tearDown
import com.church.presenter.churchpresentermobile.ui.PickedFile
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The presentations screen while a request is out: a desktop still deciding on an
 * approval prompt, a reload overtaking the last, a mode with no desktop at all,
 * and the upload failures [PresentationsViewModelTest] does not reach.
 */
class PresentationsViewModelRequestsTest {

    @BeforeTest fun setUp() = AppModeHolder.resetForTest()

    @AfterTest fun resetMode() = AppModeHolder.resetForTest()

    /** A socket whose sends wait until [answer] is completed — a desktop showing an approval prompt. */
    private class HeldSender : WsSender {
        val answer = CompletableDeferred<Result<Unit>>()
        val sent = MutableStateFlow<List<String>>(emptyList())

        override suspend fun sendAction(type: String, payloadJson: String, fireAndForget: Boolean): Result<Unit> {
            sent.update { it + type }
            return answer.await()
        }
    }

    private val listJson = """{"presentations":[{"id":"p1","file-name":"Sermon.pptx","slide-total":2}]}"""

    private val sermon = Presentation(id = "p1", fileName = "Sermon.pptx")

    private fun vm(
        settings: AppSettings = AppSettings(InMemorySettingsStorage()),
        ws: WsSender = FakeWsSender(),
        client: HttpClient = mockClient { respond(listJson) },
        uploadClient: HttpClient = mockClient { respond("""{"ok":true}""") },
    ): PresentationsViewModel = PresentationsViewModel(settings, ws, isDemoMode = false) {
        PresentationService(it, ws, client, uploadClient = uploadClient)
    }

    @Test
    fun `with no desktop to ask the list is never requested`() = runVmTest {
        val settings = AppSettings(InMemorySettingsStorage())
        AppModeHolder.set(settings, AppMode.CALENDAR)
        var requests = 0
        val vm = vm(
            settings = settings,
            client = mockClient {
                requests++
                respond(listJson)
            },
        )
        try {
            advanceUntilIdle()

            assertEquals(0, requests)
            assertTrue(vm.presentations.value.isEmpty())
            assertFalse(vm.isLoading.value)
            assertNull(vm.error.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a slide the desktop is slow to answer says it is waiting`() = runVmTest {
        val ws = HeldSender()
        val vm = vm(ws = ws)
        try {
            vm.selectPresentation(sermon, slideIndex = 0)
            runCurrent()
            assertNull(vm.toastEvent.value, "an answer that is merely not instant is not yet slow")

            advanceTimeBy(SLOW_REQUEST_MS + 1)

            assertEquals(ToastEvent.WaitingForDesktop, vm.toastEvent.value)
            assertEquals(setOf(DesktopRequest.PROJECT), vm.pendingRequests.value)
        } finally {
            ws.answer.complete(Result.success(Unit))
            tearDown(vm)
        }
    }

    @Test
    fun `another slide tapped while the last is waiting is ignored`() = runVmTest {
        val ws = HeldSender()
        val vm = vm(ws = ws)
        try {
            vm.selectPresentation(sermon, slideIndex = 0)
            runCurrent()

            vm.selectPresentation(sermon, slideIndex = 1)
            runCurrent()

            assertEquals(0, vm.selectedSlideIndex.value)
            assertEquals(listOf(WsMessageType.SELECT_SLIDE), ws.sent.value)
        } finally {
            ws.answer.complete(Result.success(Unit))
            tearDown(vm)
        }
    }

    @Test
    fun `clear is ignored while a slide is still waiting on the desktop`() = runVmTest {
        // A clear sent now would queue behind the approval and blank the slide
        // the operator is waiting to see.
        val ws = HeldSender()
        val vm = vm(ws = ws)
        try {
            vm.selectPresentation(sermon, slideIndex = 0)
            runCurrent()

            vm.clearDisplay()
            runCurrent()

            assertTrue(vm.isProjecting.value)
            assertEquals(listOf(WsMessageType.SELECT_SLIDE), ws.sent.value)
        } finally {
            ws.answer.complete(Result.success(Unit))
            tearDown(vm)
        }
    }

    @Test
    fun `once the desktop answers the next slide goes through`() = runVmTest {
        val ws = HeldSender()
        val vm = vm(ws = ws)
        try {
            vm.selectPresentation(sermon, slideIndex = 0)
            runCurrent()
            ws.answer.complete(Result.success(Unit))
            runCurrent()

            vm.selectPresentation(sermon, slideIndex = 1)
            runCurrent()

            assertEquals(1, vm.selectedSlideIndex.value)
            assertEquals(2, ws.sent.value.size)
            assertTrue(vm.pendingRequests.value.isEmpty())
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a clear that fails raises no toast and leaves the screen not projecting`() = runVmTestUnconfined {
        // Nothing for the operator to do about it: the next Go Live replaces the screen anyway.
        val ws = FakeWsSender()
        ws.failWith(IllegalStateException("socket closed"))
        val vm = vm(ws = ws)
        try {
            vm.presentations.first { it.isNotEmpty() }

            vm.clearDisplay()
            ws.awaitSent(WsMessageType.CLEAR)
            vm.pendingRequests.first { it.isEmpty() }

            assertFalse(vm.isProjecting.value)
            assertNull(vm.toastEvent.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a reload replaces the one still in flight`() = runVmTestUnconfined {
        val first = CompletableDeferred<Unit>()
        val firstArrived = CompletableDeferred<Unit>()
        var calls = 0
        val client = HttpClient(
            MockEngine {
                calls++
                if (calls == 1) {
                    firstArrived.complete(Unit)
                    first.await()
                    respond("""{"presentations":[{"id":"stale","file-name":"Old.pptx"}]}""")
                } else {
                    respond(listJson)
                }
            },
        )
        val vm = vm(client = client)
        try {
            // The screen's first load is out and waiting on the desktop when the reload starts.
            firstArrived.await()
            vm.loadPresentations()
            // The overtaken request now answers; its stale list must not be shown.
            first.complete(Unit)
            val list = vm.presentations.first { it.isNotEmpty() }
            vm.isLoading.first { !it }

            assertEquals(listOf("p1"), list.map { it.id })
            assertNull(vm.error.value)
        } finally {
            first.complete(Unit)
            tearDown(vm)
        }
    }

    // ── Upload failures that are not the server's answer ─────────────────

    private fun file() = PickedFile(byteArrayOf(1, 2, 3), "Sermon.pptx")

    @Test
    fun `an upload that never reaches the desktop explains why in plain words`() = runVmTestUnconfined {
        val vm = vm(uploadClient = HttpClient(MockEngine { throw IllegalStateException("Connection refused") }))
        try {
            vm.uploadPresentationFile(file())
            val toast = vm.toastEvent.first { it != null }

            assertEquals(ToastEvent.UploadFailed("Server not reachable. Check the IP address and port."), toast)
            vm.isUploading.first { !it }
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a request the desktop rejects as malformed quotes its answer`() = runVmTestUnconfined {
        val vm = vm(
            uploadClient = HttpClient(
                MockEngine {
                    respond(
                        "unreadable deck",
                        HttpStatusCode.BadRequest,
                        headersOf(HttpHeaders.ContentType, "text/plain"),
                    )
                },
            ),
        )
        try {
            vm.uploadPresentationFile(file())
            val toast = vm.toastEvent.first { it != null }

            assertIs<ToastEvent.UploadServerError>(toast)
            assertEquals("HTTP 400: unreadable deck", toast.msg)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `closing the screen closes its connections to the desktop`() = runVmTest {
        val client = mockClient { respond(listJson) }
        val uploads = mockClient { respond("""{"ok":true}""") }
        val store = ViewModelStore()
        val vm = ViewModelProvider.create(
            store,
            viewModelFactory { initializer { vm(client = client, uploadClient = uploads) } },
        )[PresentationsViewModel::class]
        advanceUntilIdle()
        assertTrue(client.coroutineContext[Job]?.isActive == true)

        store.clear()

        assertFalse(client.coroutineContext[Job]?.isActive == true, "the list client is still open")
        assertFalse(uploads.coroutineContext[Job]?.isActive == true, "the upload client is still open")
        tearDown(vm)
    }

    @Test
    fun `a deck is confirmed as scheduled only once the desktop has answered`() = runVmTestUnconfined {
        val ws = HeldSender()
        val vm = vm(ws = ws)
        try {
            vm.navigateTo("p1")
            vm.selectedPresentation.first { it != null }

            vm.addToSchedule()
            vm.addToSchedule()

            assertFalse(vm.scheduleAdded.value)
            assertEquals(setOf(DesktopRequest.SCHEDULE), vm.pendingRequests.value)
            ws.answer.complete(Result.success(Unit))
            vm.scheduleAdded.first { it }
            assertEquals(listOf(WsMessageType.ADD_TO_SCHEDULE), ws.sent.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a slide tapped while a clear is waiting on the desktop is ignored`() = runVmTestUnconfined {
        val ws = HeldSender()
        val vm = vm(ws = ws)
        try {
            vm.clearDisplay()
            vm.selectPresentation(sermon, slideIndex = 1)

            assertNull(vm.selectedSlideIndex.value)
            ws.answer.complete(Result.success(Unit))
            vm.pendingRequests.first { it.isEmpty() }
            assertEquals(listOf(WsMessageType.CLEAR), ws.sent.value)
        } finally {
            tearDown(vm)
        }
    }
}
