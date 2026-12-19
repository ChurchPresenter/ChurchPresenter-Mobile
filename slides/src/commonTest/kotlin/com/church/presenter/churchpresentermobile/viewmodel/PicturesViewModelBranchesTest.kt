package com.church.presenter.churchpresentermobile.viewmodel

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppModeHolder
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.DemoData
import com.church.presenter.churchpresentermobile.network.PicturesService
import com.church.presenter.churchpresentermobile.network.WsMessageType
import com.church.presenter.churchpresentermobile.network.WsSender
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.mockClient
import com.church.presenter.churchpresentermobile.testutil.runVmTest
import com.church.presenter.churchpresentermobile.testutil.runVmTestUnconfined
import com.church.presenter.churchpresentermobile.testutil.tearDown
import com.church.presenter.churchpresentermobile.ui.PickedPhoto
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** A socket whose sends wait until the test lets them through, like a desktop awaiting its operator. */
private class GatedWsSender : WsSender {
    val gate = CompletableDeferred<Unit>()
    val types = mutableListOf<String>()

    override suspend fun sendAction(type: String, payloadJson: String, fireAndForget: Boolean): Result<Unit> {
        types += type
        gate.await()
        return Result.success(Unit)
    }
}

/** The pictures screen's guards: no desktop, a request still out, a folder that will not load, a photo unread. */
class PicturesViewModelBranchesTest {

    @BeforeTest fun setUp() = AppModeHolder.resetForTest()

    @AfterTest fun resetMode() = AppModeHolder.resetForTest()

    private val folderJson = """
        {"folder-id":"f1","folder-name":"Nature","image-total":2,
         "images":[{"index":0,"file-name":"a.jpg"},{"index":1,"file-name":"b.jpg"}]}
    """.trimIndent()

    private fun liveVm(
        ws: WsSender = FakeWsSender(),
        client: HttpClient? = null,
        handler: MockRequestHandleScope.(path: String) -> HttpResponseData = { respond(folderJson) },
    ): PicturesViewModel = PicturesViewModel(AppSettings(InMemorySettingsStorage()), ws, isDemoMode = false) {
        PicturesService(it, ws, client ?: mockClient(handler))
    }

    @Test
    fun `with no desktop the folder is never requested but demo content still shows`() = runVmTest {
        AppModeHolder.set(AppSettings(InMemorySettingsStorage()), AppMode.CALENDAR)
        var requests = 0
        val live = liveVm {
            requests++
            respond(folderJson)
        }
        val demo = PicturesViewModel(AppSettings(InMemorySettingsStorage()), FakeWsSender(), isDemoMode = true)
        try {
            advanceUntilIdle()

            assertEquals(0, requests)
            assertNull(live.folder.value)
            assertEquals(DemoData.picturesFolder, demo.folder.value)
        } finally {
            tearDown(live, demo)
        }
    }

    @Test
    fun `navigating while the desktop has no folder open shows the empty state`() = runVmTestUnconfined {
        var calls = 0
        val vm = liveVm {
            calls++
            if (calls == 1) respond(folderJson) else respond("No folder", HttpStatusCode.ServiceUnavailable)
        }
        try {
            vm.folder.first { it != null }

            vm.navigateTo(folderId = "f2", imageIndex = 3)
            vm.folder.first { it == null }

            assertNull(vm.error.value)
            assertNull(vm.pendingScrollIndex.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `navigating to a folder that fails to load is reported`() = runVmTestUnconfined {
        var calls = 0
        val vm = liveVm {
            calls++
            if (calls == 1) respond(folderJson) else respond("boom", HttpStatusCode.InternalServerError)
        }
        try {
            vm.folder.first { it != null }

            vm.navigateTo(folderId = "f2", imageIndex = 3)
            val error = vm.error.first { it != null }

            assertTrue(error.orEmpty().startsWith("Failed to load pictures"), "saw $error")
            assertNull(vm.pendingScrollIndex.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `taps while a picture is still on its way are ignored`() = runVmTestUnconfined {
        val ws = GatedWsSender()
        val vm = liveVm(ws)
        try {
            val folder = vm.folder.first { it != null }
            val (first, second) = folder?.allImages.orEmpty()

            vm.selectPicture(first)
            vm.selectPicture(second)
            vm.clearDisplay()

            assertEquals(first, vm.selectedImage.value)
            assertTrue(vm.isProjecting.value)
            assertEquals(listOf(WsMessageType.SELECT_PICTURE), ws.types)
            ws.gate.complete(Unit)
            vm.pendingRequests.first { it.isEmpty() }
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a clear the desktop refuses still stops projecting on the phone`() = runVmTestUnconfined {
        val ws = FakeWsSender()
        val vm = liveVm(ws)
        try {
            val folder = vm.folder.first { it != null }
            vm.selectPicture(folder?.allImages.orEmpty().first())
            vm.pendingRequests.first { it.isEmpty() }
            ws.failWith(IllegalStateException("socket closed"))

            vm.clearDisplay()
            vm.pendingRequests.first { it.isEmpty() }

            assertFalse(vm.isProjecting.value)
            assertEquals(WsMessageType.CLEAR, ws.lastType)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `adding to the schedule with no folder loaded sends nothing`() = runVmTestUnconfined {
        val ws = FakeWsSender()
        val vm = liveVm(ws) { respond("boom", HttpStatusCode.InternalServerError) }
        try {
            vm.error.first { it != null }
            vm.selectPicture(DemoData.picturesFolder.allImages.first())

            vm.addToSchedule()

            assertTrue(ws.calls.isEmpty())
            assertFalse(vm.isProjecting.value, "a picture with no folder cannot be projected")
            assertFalse(vm.scheduleAdded.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `adding to the schedule from a folder with no id sends nothing`() = runVmTestUnconfined {
        val ws = FakeWsSender()
        val vm = liveVm(ws) { respond("""{"images":[{"index":0,"file-name":"a.jpg"}]}""") }
        try {
            val folder = vm.folder.first { it != null }
            vm.selectPicture(folder?.allImages.orEmpty().first())

            vm.addToSchedule()

            assertTrue(ws.calls.isEmpty())
            assertFalse(vm.scheduleAdded.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a photo that cannot be read is reported and nothing goes live`() = runVmTestUnconfined {
        val vm = liveVm()
        try {
            vm.isLoading.first { !it }

            vm.uploadDevicePhotos(listOf(PickedPhoto("lost.jpg") { null }))
            vm.isUploading.first { !it }

            val error = vm.error.value.orEmpty()
            assertTrue("lost.jpg" in error && "could not be read" in error, "saw $error")
            assertFalse(vm.isProjecting.value)
            assertNull(vm.uploadProgress.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `closing the screen closes its connection`() = runVmTestUnconfined {
        val client = mockClient { respond(folderJson) }
        val ws = FakeWsSender()
        val store = ViewModelStore()
        val vm = ViewModelProvider.create(
            store,
            viewModelFactory {
                initializer {
                    PicturesViewModel(AppSettings(InMemorySettingsStorage()), ws, isDemoMode = false) {
                        PicturesService(it, ws, client)
                    }
                }
            },
        )[PicturesViewModel::class]
        vm.folder.first { it != null }

        store.clear()

        assertFalse(client.isActive)
    }

    @Test
    fun `a picture is confirmed as scheduled only once the desktop has answered`() = runVmTestUnconfined {
        val ws = GatedWsSender()
        val vm = liveVm(ws)
        try {
            vm.navigateTo("f1", 0)
            vm.pendingScrollIndex.first { it == 0 }
            val folder = vm.folder.first { it != null }
            ws.gate.complete(Unit)
            vm.selectPicture(folder?.allImages.orEmpty().first())
            vm.pendingRequests.first { it.isEmpty() }

            vm.addToSchedule()
            vm.scheduleAdded.first { it }

            assertEquals(listOf(WsMessageType.SELECT_PICTURE, WsMessageType.ADD_TO_SCHEDULE), ws.types)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a picture tapped while a clear is waiting on the desktop is ignored`() = runVmTestUnconfined {
        val ws = GatedWsSender()
        val vm = liveVm(ws)
        try {
            val folder = vm.folder.first { it != null }

            vm.clearDisplay()
            vm.selectPicture(folder?.allImages.orEmpty().first())

            assertNull(vm.selectedImage.value)
            ws.gate.complete(Unit)
            vm.pendingRequests.first { it.isEmpty() }
            assertEquals(listOf(WsMessageType.CLEAR), ws.types)
        } finally {
            tearDown(vm)
        }
    }
}
