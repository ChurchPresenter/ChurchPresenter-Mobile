package com.church.presenter.churchpresentermobile.service

import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The presenting notification's drawing, kept off the main thread and newest-only.
 * [mainQueue] stands in for the main looper, so a test can hold a result between
 * "finished drawing" and "posted" the way a busy main thread would.
 */
class LatestOnlyTest {

    private val scope = TestScope(StandardTestDispatcher())
    private val mainQueue = ArrayDeque<() -> Unit>()
    private val delivered = mutableListOf<String>()
    private val drawn = mutableListOf<String>()
    private val renderer = LatestOnly(scope) { mainQueue.addLast(it) }

    private fun submit(slide: String) = renderer.submit(
        work = {
            drawn += slide
            "picture of $slide"
        },
        deliver = { delivered += it },
    )

    private fun drainMain() {
        while (mainQueue.isNotEmpty()) mainQueue.removeFirst()()
    }

    @Test
    fun `drawing does not happen on the caller's thread`() {
        submit("verse 1")
        // Returned straight away: nothing drawn yet, so the frame was not held up.
        assertTrue(drawn.isEmpty())

        scope.testScheduler.advanceUntilIdle()
        drainMain()
        assertEquals(listOf("picture of verse 1"), delivered)
    }

    @Test
    fun `flipping quickly draws and posts only the newest slide`() {
        submit("verse 1")
        submit("verse 2")
        submit("chorus")
        scope.testScheduler.advanceUntilIdle()
        drainMain()

        assertEquals(listOf("chorus"), drawn)
        assertEquals(listOf("picture of chorus"), delivered)
    }

    @Test
    fun `a picture finished just before a newer slide is not posted over it`() {
        submit("verse 1")
        scope.testScheduler.advanceUntilIdle()
        // Drawn and waiting on the main thread when the operator moves on.
        submit("verse 2")
        scope.testScheduler.advanceUntilIdle()
        drainMain()

        assertEquals(listOf("picture of verse 2"), delivered)
    }

    @Test
    fun `nothing is posted once cancelled, even a picture already drawn`() {
        submit("verse 1")
        scope.testScheduler.advanceUntilIdle()
        // The service stops while the finished picture waits for the main thread.
        renderer.cancel()
        drainMain()

        assertTrue(delivered.isEmpty())
    }
}
