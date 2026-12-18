package com.church.presenter.churchpresentermobile.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DocumentExportTest {

    private lateinit var cacheDir: File
    private lateinit var context: Context
    private val shared: Uri = fakeUri()
    private val chooser: Intent = mockk(relaxed = true)
    private val sharedFile = slot<File>()

    @BeforeTest
    fun setUp() {
        cacheDir = Files.createTempDirectory("shared-ui-cache").toFile()
        context = mockk(relaxUnitFun = true) {
            every { this@mockk.cacheDir } returns this@DocumentExportTest.cacheDir
            every { packageName } returns "org.example.app"
        }
        mockkStatic(FileProvider::class)
        every { FileProvider.getUriForFile(context, "org.example.app.fileprovider", capture(sharedFile)) } returns shared
        mockkConstructor(Intent::class)
        every { anyConstructed<Intent>().setType(any()) } answers { self as Intent }
        mockkStatic(Intent::class)
        every { Intent.createChooser(any(), any()) } returns chooser
        every { chooser.addFlags(any()) } returns chooser
    }

    @AfterTest
    fun tearDown() {
        unmockkAll()
        cacheDir.deleteRecursively()
    }

    @Test
    fun `exportFile lives in the cache's exports folder and creates that folder`() {
        val file = exportFile(context, "library.cpset")
        assertEquals(File(File(cacheDir, "exports"), "library.cpset"), file)
        assertTrue(file.parentFile?.isDirectory == true)
    }

    @Test
    fun `writeExportFile streams every piece the writer emits into the file`() {
        val result = writeExportFile(context, "library.cpset") { emit -> emit("{\"songs\":"); emit("[]}") }
        assertEquals("{\"songs\":[]}", result.getOrThrow().readText())
    }

    @Test
    fun `writeExportFile — a writer that fails is a failed result`() {
        val result = writeExportFile(context, "library.cpset") { error("disk full") }
        assertEquals("disk full", result.exceptionOrNull()?.message)
    }

    @Test
    fun `startShare raises a chooser for the file through the FileProvider`() {
        val file = File(cacheDir, "deck.pptx")
        startShare(context, file, "deck.pptx", "application/zip")

        assertEquals(file, sharedFile.captured)
        verify { anyConstructed<Intent>().putExtra(Intent.EXTRA_STREAM, shared) }
        verify { anyConstructed<Intent>().setType("application/zip") }
        verify { anyConstructed<Intent>().putExtra(Intent.EXTRA_TITLE, "deck.pptx") }
        verify { anyConstructed<Intent>().addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        verify { Intent.createChooser(any(), "deck.pptx") }
        verify { chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        verify { context.startActivity(chooser) }
    }

    @Test
    fun `shareFile writes the bytes and shares them under the given type`() {
        val errors = mutableListOf<String>()
        shareFile(context, byteArrayOf(1, 2, 3), "slides.zip", "application/zip") { errors += it }

        assertEquals(listOf<Byte>(1, 2, 3), sharedFile.captured.readBytes().toList())
        assertEquals("slides.zip", sharedFile.captured.name)
        verify { anyConstructed<Intent>().setType("application/zip") }
        verify { context.startActivity(chooser) }
        assertTrue(errors.isEmpty())
    }

    @Test
    fun `shareFile — a failure is reported with its message or the fallback`() {
        val errors = mutableListOf<String>()
        every { context.startActivity(any()) } throws IllegalStateException("no app can share") andThenThrows
            IllegalStateException()

        shareFile(context, byteArrayOf(1), "a.zip", "application/zip") { errors += it }
        shareFile(context, byteArrayOf(1), "b.zip", "application/zip") { errors += it }

        assertEquals(listOf("no app can share", "Could not share that file"), errors)
    }

    @Test
    fun `exportText writes the document and shares it as JSON`() = runTest {
        val errors = mutableListOf<String>()
        exportText(StandardTestDispatcher(testScheduler), context, { emit -> emit("[1]") }, "songs.json") { errors += it }

        assertEquals("[1]", sharedFile.captured.readText())
        verify { anyConstructed<Intent>().setType("application/json") }
        verify { context.startActivity(chooser) }
        assertTrue(errors.isEmpty())
    }

    @Test
    fun `exportText — a failed write or share is reported`() = runTest {
        val errors = mutableListOf<String>()
        val io = StandardTestDispatcher(testScheduler)
        exportText(io, context, { error("disk full") }, "songs.json") { errors += it }
        every { context.startActivity(any()) } throws IllegalStateException()
        exportText(io, context, { emit -> emit("[]") }, "songs.json") { errors += it }

        assertEquals(listOf("disk full", "Could not share that file"), errors)
    }
}
