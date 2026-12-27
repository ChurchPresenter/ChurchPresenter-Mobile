package com.church.presenter.churchpresentermobile.present

import com.church.presenter.churchpresentermobile.util.clearAppContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Waiting for an upright video to be made wide: how far it is, how it ends, and what is left in the folder. */
class StandVideoUpAndroidTest {

    private class FakeConversion : Conversion {
        var onEnd: ((Exception?) -> Unit)? = null
        var done: Int? = null
        var cancelled = false
        override fun start(onEnd: (Exception?) -> Unit) {
            this.onEnd = onEnd
        }

        override fun percent(): Int? = done
        override fun cancel() {
            cancelled = true
        }
    }

    private val root: File = Files.createTempDirectory("wide").toFile()
    private val conversion = FakeConversion()

    @AfterTest
    fun cleanUp() {
        root.deleteRecursively()
    }

    @Test
    fun `progress is reported as it moves and not before it is known`() = runTest {
        val progress = mutableListOf<Float>()
        val job = async { conversion.run { progress += it } }
        runCurrent()
        assertTrue(progress.isEmpty())

        conversion.done = 40
        advanceTimeBy(600)
        conversion.onEnd?.invoke(null)
        job.await()

        assertEquals(listOf(0.4f), progress)
    }

    @Test
    fun `what went wrong is passed on`() = runTest {
        val job = async { runCatching { conversion.run {} } }
        runCurrent()

        conversion.onEnd?.invoke(IllegalStateException("no encoder"))

        assertEquals("no encoder", job.await().exceptionOrNull()?.message)
    }

    @Test
    fun `giving up stops the encoder`() = runTest {
        val job = launch { conversion.run {} }
        runCurrent()
        assertFalse(conversion.cancelled)

        job.cancel()
        job.join()

        assertTrue(conversion.cancelled)
    }

    @Test
    fun `the new file gets its name only once it is finished`() = runTest {
        var whileWriting = emptyList<String>()
        val files = MobileVideoFiles(root.absolutePath) { _, to, _ ->
            File(to).writeText("wide")
            whileWriting = root.list().orEmpty().toList()
        }

        files.standUp("v1.mp4", "v1-wide.mp4") {}

        assertEquals(listOf("v1-wide.mp4.part"), whileWriting)
        assertEquals(listOf("v1-wide.mp4"), root.list().orEmpty().toList())
        assertTrue(files.canStandUp)
    }

    @Test
    fun `a conversion that fails part-way leaves nothing behind`() = runTest {
        val files = MobileVideoFiles(root.absolutePath) { _, to, _ ->
            File(to).writeText("half")
            error("no encoder")
        }

        assertFailsWith<IllegalStateException> { files.standUp("v1.mp4", "v1-wide.mp4") {} }

        assertTrue(root.list().orEmpty().isEmpty())
    }

    @Test
    fun `before the app is ready it fails rather than crashing`() = runTest {
        clearAppContext()
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        try {
            assertFailsWith<IllegalStateException> { standVideoUp("/a.mp4", "/b.mp4") {} }
        } finally {
            Dispatchers.resetMain()
        }
    }
}
