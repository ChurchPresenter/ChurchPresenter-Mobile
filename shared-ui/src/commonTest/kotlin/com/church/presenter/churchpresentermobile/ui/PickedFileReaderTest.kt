package com.church.presenter.churchpresentermobile.ui

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.coroutines.CoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private class Worker(private val inner: CoroutineDispatcher) : CoroutineDispatcher() {
    var running = false

    override fun dispatch(context: CoroutineContext, block: Runnable) = inner.dispatch(
        context,
        Runnable {
            running = true
            try {
                block.run()
            } finally {
                running = false
            }
        },
    )
}

class PickedFileReaderTest {

    private val results = mutableListOf<Pair<List<String>, Int>>()
    private val said = mutableListOf<String>()

    private fun TestScope.worker() = Worker(StandardTestDispatcher(testScheduler))

    private fun <S> PickedFileReader<S, String>.recorded() = apply {
        onRead = { files, chosen -> results += files to chosen }
    }

    @Test
    fun `files are read on the worker and reported off it`() = runTest {
        val worker = worker()
        val readOnWorker = mutableListOf<Boolean>()
        var reportedOnWorker = true
        val reader = PickedFileReader<String, String>(this, worker) {
            readOnWorker += worker.running
            it
        }
        reader.onRead = { _, _ -> reportedOnWorker = worker.running }

        reader.picked(listOf("a", "b"))
        advanceUntilIdle()

        assertEquals(listOf(true, true), readOnWorker)
        assertFalse(reportedOnWorker)
    }

    @Test
    fun `picking returns before anything is read`() = runTest {
        var reads = 0
        val reader = PickedFileReader<String, String>(this, worker()) { it.also { reads++ } }.recorded()

        reader.picked(listOf("a"))

        assertEquals(0, reads)
        assertTrue(results.isEmpty())
        advanceUntilIdle()
        assertEquals(listOf(listOf("a") to 1), results)
    }

    @Test
    fun `an unreadable file is left out but still counted and the order is kept`() = runTest {
        PickedFileReader<String, String>(this, worker()) { name -> name.takeUnless { it == "bad" } }
            .recorded()
            .picked(listOf("a", "bad", "b"))
        advanceUntilIdle()

        assertEquals(listOf(listOf("a", "b") to 3), results)
    }

    @Test
    fun `leaving the screen while a file is read reports nothing`() = runTest {
        val screen = Job()
        val reader = PickedFileReader<String, String>(CoroutineScope(coroutineContext + screen), worker()) {
            screen.cancel()
            it
        }.recorded()

        reader.picked(listOf("a"))
        advanceUntilIdle()

        assertTrue(screen.isCancelled)
        assertTrue(results.isEmpty())
    }

    @Test
    fun `the callback in place when the read ends is the one called`() = runTest {
        val reader = PickedFileReader<String, String>(this, worker()) { it }.recorded()
        val later = mutableListOf<String>()

        reader.picked(listOf("a"))
        reader.onRead = { files, _ -> later += files }
        advanceUntilIdle()

        assertTrue(results.isEmpty())
        assertEquals(listOf("a"), later)
    }

    @Test
    fun `cancelling the picker reports no files and none chosen`() = runTest {
        PickedFileReader<String, String>(this, worker()) { it }.recorded().cancelled()

        assertEquals(listOf(emptyList<String>() to 0), results)
    }

    @Test
    fun `a single picker hands over its file without an error`() {
        val picked = mutableListOf<String?>()
        reportSingle(listOf("a"), 1, { picked += it }, { said += it })

        assertEquals(listOf<String?>("a"), picked)
        assertTrue(said.isEmpty())
    }

    @Test
    fun `a single picker says when its file could not be read`() {
        val picked = mutableListOf<String?>()
        reportSingle(emptyList<String>(), 1, { picked += it }, { said += it })

        assertEquals(listOf<String?>(null), picked)
        assertEquals(listOf("Could not read that file"), said)
    }

    @Test
    fun `a cancelled single picker hands over null without an error`() {
        val picked = mutableListOf<String?>()
        reportSingle(emptyList<String>(), 0, { picked += it }, { said += it })

        assertEquals(listOf<String?>(null), picked)
        assertTrue(said.isEmpty())
    }

    @Test
    fun `a picker of several hands over what it read and says some were skipped`() {
        val picked = mutableListOf<List<String>>()
        reportSeveral(listOf("a"), 2, { picked += it }, { said += it })

        assertEquals(listOf(listOf("a")), picked)
        assertEquals(listOf("Some files could not be read and were skipped"), said)
    }

    @Test
    fun `a picker of several says nothing when all were read or it was cancelled`() {
        val picked = mutableListOf<List<String>>()
        reportSeveral(listOf("a", "b"), 2, { picked += it }, { said += it })
        reportSeveral(emptyList<String>(), 0, { picked += it }, { said += it })

        assertEquals(listOf(listOf("a", "b"), emptyList()), picked)
        assertTrue(said.isEmpty())
    }
}
