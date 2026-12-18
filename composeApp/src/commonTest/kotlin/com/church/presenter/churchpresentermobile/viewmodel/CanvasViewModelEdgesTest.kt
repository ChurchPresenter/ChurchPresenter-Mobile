package com.church.presenter.churchpresentermobile.viewmodel

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.church.presenter.churchpresentermobile.library.CANVAS_FILE
import com.church.presenter.churchpresentermobile.library.CanvasPictures
import com.church.presenter.churchpresentermobile.library.CanvasRepository
import com.church.presenter.churchpresentermobile.model.CanvasDocument
import com.church.presenter.churchpresentermobile.model.CanvasElement
import com.church.presenter.churchpresentermobile.model.CanvasLogicFixtures.shape
import com.church.presenter.churchpresentermobile.model.CanvasPage
import com.church.presenter.churchpresentermobile.model.CanvasPoint
import com.church.presenter.churchpresentermobile.model.ImageSource
import com.church.presenter.churchpresentermobile.model.StoredPicture
import com.church.presenter.churchpresentermobile.present.CanvasProjection
import com.church.presenter.churchpresentermobile.present.CanvasShowResult
import com.church.presenter.churchpresentermobile.testutil.InMemoryFileStorage
import com.church.presenter.churchpresentermobile.testutil.runVmTest
import com.church.presenter.churchpresentermobile.testutil.tearDown
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The canvas ViewModel's quieter paths: presses that have nothing to act on, the
 * screen changing hands at awkward moments, a pending save written as the editor
 * closes, and which pictures survive a reopen. Frames themselves need Skia, so the
 * frame paths live in jvmTest beside [CanvasViewModelApprovalTest].
 */
class CanvasViewModelEdgesTest {

    private val doc = CanvasDocument(pages = listOf(CanvasPage(listOf(shape("s")))))

    /** A screen whose ownership the test moves by hand; frames never reach it here. */
    private class Screen : CanvasProjection {
        override val asksFirst = false
        val live = MutableStateFlow(false)
        override val showing = live
        var stops = 0

        override suspend fun show(png: ByteArray, paper: String, title: String, takeOver: Boolean) =
            CanvasShowResult.SHOWN

        override suspend fun stop() {
            stops++
        }
    }

    private fun vm(projector: CanvasProjection? = null, store: CanvasRepository? = null) = CanvasViewModel(
        document = doc,
        projector = projector,
        frameWork = EmptyCoroutineContext,
        store = store,
        saveWork = EmptyCoroutineContext,
    )

    private val CanvasViewModel.elements get() = state.value.page.elements

    // ── Live ─────────────────────────────────────────────────────────────

    @Test
    fun `end live with nowhere to project to just turns the button off`() = runVmTest {
        val vm = vm()
        try {
            vm.dispatch(CanvasIntent.SetLive(false))
            advanceUntilIdle()

            assertFalse(vm.state.value.live)
            assertFalse(vm.state.value.canUndo, "ending live is not an edit")
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `the screen changing hands while go live waits for its first frame does not end it`() = runVmTest {
        // Go Live has been pressed but no frame has gone yet: the screen showing
        // something else is the state being taken over, not the canvas losing it.
        val screen = Screen()
        val vm = vm(projector = screen)
        try {
            screen.live.value = true
            runCurrent()
            vm.dispatch(CanvasIntent.SetLive(true))

            screen.live.value = false
            runCurrent()

            assertTrue(vm.state.value.live)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `the screen moving on while the canvas is not live changes nothing`() = runVmTest {
        val screen = Screen()
        val vm = vm(projector = screen)
        try {
            screen.live.value = true
            runCurrent()
            screen.live.value = false
            runCurrent()

            assertFalse(vm.state.value.live)
            assertNull(vm.state.value.liveNote)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `end live tells the screen to take the canvas down`() = runVmTest {
        val screen = Screen()
        val vm = vm(projector = screen)
        try {
            vm.dispatch(CanvasIntent.SetLive(true))
            vm.dispatch(CanvasIntent.SetLive(false))
            advanceUntilIdle()

            assertEquals(1, screen.stops)
            assertFalse(vm.state.value.live)
        } finally {
            tearDown(vm)
        }
    }

    // ── Undo with nothing to undo ────────────────────────────────────────

    @Test
    fun `undo and redo with no history leave the page as it is`() = runVmTest {
        val vm = vm()
        try {
            vm.dispatch(CanvasIntent.Undo)
            vm.dispatch(CanvasIntent.Redo)

            assertEquals(listOf("s"), vm.elements.map { it.id })
            assertFalse(vm.state.value.canUndo)
            assertFalse(vm.state.value.canRedo)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `two separate turns of the knob are two undo steps`() = runVmTest {
        val vm = vm()
        try {
            vm.dispatch(CanvasIntent.Rotate("s", 15f))
            vm.dispatch(CanvasIntent.Rotate("s", 30f))

            vm.dispatch(CanvasIntent.Undo)

            assertEquals(15f, vm.elements.single().angle)
        } finally {
            tearDown(vm)
        }
    }

    // ── Pictures ─────────────────────────────────────────────────────────

    @Test
    fun `a picture handed back with no picker open is ignored`() = runVmTest {
        val pictures = CanvasPictures(InMemoryFileStorage(), newKey = { "k" }, prepare = { it }, measure = { 1 to 1 })
        val vm = CanvasViewModel(
            document = doc,
            frameWork = EmptyCoroutineContext,
            saveWork = EmptyCoroutineContext,
            pictures = pictures,
        )
        try {
            vm.picturePicked(byteArrayOf(1, 2))
            advanceUntilIdle()

            assertEquals(listOf("s"), vm.elements.map { it.id })
            assertNull(pictures.get("k"), "nothing was kept for a pick nobody asked for")
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `pasting from the clipboard places a card without opening a picker`() = runVmTest {
        val pictures = CanvasPictures(InMemoryFileStorage(), newKey = { "k" }, prepare = { it }, measure = { 1 to 1 })
        val vm = CanvasViewModel(
            document = doc,
            frameWork = EmptyCoroutineContext,
            saveWork = EmptyCoroutineContext,
            pictures = pictures,
        )
        try {
            vm.dispatch(CanvasIntent.InsertImage(ImageSource.CLIPBOARD, CanvasPoint(10f, 10f)))

            assertNull(vm.state.value.picking)
            assertEquals(2, vm.elements.size)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a picture already chosen is placed without asking again`() {
        val chosen = CanvasIntent.InsertImage(ImageSource.PHOTOS, picture = StoredPicture("k", 4, 3))

        assertFalse(asksForPicture(chosen, canKeep = true))
        assertTrue(asksForPicture(chosen.copy(picture = null), canKeep = true))
        assertFalse(asksForPicture(chosen.copy(picture = null), canKeep = false))
    }

    @Test
    fun `only pictures that are still placed are kept`() {
        val document = CanvasDocument(
            pages = listOf(
                CanvasPage(listOf(shape("s"), image("a", photo = "kept"), image("b", photo = null))),
                CanvasPage(listOf(image("c", photo = "also-kept"))),
            ),
        )

        assertEquals(setOf("kept", "also-kept"), pictureKeys(document))
    }

    @Test
    fun `a picture still on the canvas survives it being opened again`() = runVmTest {
        val pictures = CanvasPictures(InMemoryFileStorage(), newKey = { "k" }, prepare = { it }, measure = { 1 to 1 })
        val placed = assertNotNull(pictures.put(byteArrayOf(7)))
        val document = CanvasDocument(pages = listOf(CanvasPage(listOf(image("i", photo = placed.key)))))
        val vm = CanvasViewModel(document = document, saveWork = EmptyCoroutineContext, pictures = pictures)
        try {
            advanceUntilIdle()

            assertNotNull(pictures.get(placed.key))
        } finally {
            tearDown(vm)
        }
    }

    private fun image(id: String, photo: String?) = CanvasElement.Image(
        id = id,
        x = 0f,
        y = 0f,
        width = 10f,
        height = 10f,
        fileName = "$id.png",
        photo = photo,
    )

    // ── Closing the editor ───────────────────────────────────────────────

    /** A ViewModel held by a store, so clearing the store runs its onCleared as the app would. */
    private fun heldIn(store: ViewModelStore, files: InMemoryFileStorage): CanvasViewModel =
        ViewModelProvider.create(
            store,
            viewModelFactory {
                initializer {
                    CanvasViewModel(
                        document = doc,
                        frameWork = EmptyCoroutineContext,
                        store = CanvasRepository(files),
                        saveWork = EmptyCoroutineContext,
                    )
                }
            },
        )[CanvasViewModel::class]

    @Test
    fun `an edit still waiting to be saved is written when the editor closes`() = runVmTest {
        val files = InMemoryFileStorage()
        val store = ViewModelStore()
        val vm = heldIn(store, files)
        runCurrent()
        vm.dispatch(CanvasIntent.Rename("Sermon"))
        runCurrent()
        assertEquals(SaveStatus.SAVING, vm.state.value.saveStatus)
        assertEquals(0, files.writeCount)

        store.clear()

        assertEquals(1, files.writeCount, "the pending change is not lost with the editor")
        assertTrue(files.contains(CANVAS_FILE))
        val reopened = CanvasViewModel(store = CanvasRepository(files), saveWork = EmptyCoroutineContext)
        try {
            assertEquals("Sermon", reopened.state.value.document.title)
        } finally {
            tearDown(reopened)
        }
    }

    @Test
    fun `closing the editor with everything saved writes nothing more`() = runVmTest {
        val files = InMemoryFileStorage()
        val store = ViewModelStore()
        val vm = heldIn(store, files)
        runCurrent()
        vm.dispatch(CanvasIntent.Rename("Sermon"))
        advanceUntilIdle()
        assertEquals(1, files.writeCount)

        store.clear()

        assertEquals(1, files.writeCount)
    }
}
