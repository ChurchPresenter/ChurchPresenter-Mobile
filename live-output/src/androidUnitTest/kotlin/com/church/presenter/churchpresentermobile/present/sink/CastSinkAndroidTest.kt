package com.church.presenter.churchpresentermobile.present.sink

import android.app.Activity
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.os.Handler
import com.church.presenter.churchpresentermobile.model.Slide
import com.church.presenter.churchpresentermobile.model.SlideEnvelope
import com.church.presenter.churchpresentermobile.present.OutputSink
import com.church.presenter.churchpresentermobile.present.SinkState
import com.church.presenter.churchpresentermobile.util.ActivityHolder
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.SessionManager
import com.google.android.gms.cast.framework.SessionManagerListener
import com.google.android.gms.common.api.PendingResult
import com.google.android.gms.common.api.ResultCallback
import com.google.android.gms.common.api.Status
import com.google.android.gms.tasks.OnFailureListener
import com.google.android.gms.tasks.OnSuccessListener
import com.google.android.gms.tasks.Task
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Casting to a TV: what the operator is told, and that the TV always has the latest slide. */
class CastSinkAndroidTest {

    private val manager = mockk<SessionManager>(relaxed = true) { every { currentCastSession } returns null }
    private val listener = slot<SessionManagerListener<CastSession>>()
    private val sent = mutableListOf<String>()

    @BeforeTest
    fun setUp() {
        mockkConstructor(Handler::class)
        every { anyConstructed<Handler>().post(any()) } answers {
            firstArg<Runnable>().run()
            true
        }
        every { manager.addSessionManagerListener(capture(listener), CastSession::class.java) } returns Unit
        mockkStatic(CastContext::class)
    }

    @AfterTest
    fun cleanUp() {
        ActivityHolder.current?.let { ActivityHolder.detach(it) }
        unmockkAll()
    }

    private fun appWithId(id: String?) {
        val app = ApplicationInfo().apply {
            metaData = mockk<Bundle> { every { getString(any()) } returns id }
        }
        ActivityHolder.attach(
            mockk<Activity>(relaxed = true) {
                every { applicationContext } returns mockk<Context>(relaxed = true)
                every { packageManager.getApplicationInfo(any<String>(), any<Int>()) } returns app
            },
        )
    }

    /** Google's library, loaded at once, or failing with [problem]. */
    private fun library(problem: Exception? = null) {
        val context = mockk<CastContext> { every { sessionManager } returns manager }
        val task = mockk<Task<CastContext>>()
        every { task.addOnSuccessListener(any<OnSuccessListener<CastContext>>()) } answers {
            if (problem == null) firstArg<OnSuccessListener<CastContext>>().onSuccess(context)
            task
        }
        every { task.addOnFailureListener(any<OnFailureListener>()) } answers {
            if (problem != null) firstArg<OnFailureListener>().onFailure(problem)
            task
        }
        every { CastContext.getSharedInstance(any(), any()) } returns task
    }

    private fun session(name: String? = "Living room TV", connected: Boolean = true, delivered: Boolean = true) =
        mockk<CastSession>(relaxed = true) {
            every { isConnected } returns connected
            every { castDevice } returns name?.let { mockk { every { friendlyName } returns it } }
            every { sendMessage(any(), any()) } answers {
                sent += secondArg<String>()
                mockk<PendingResult<Status>> {
                    every { setResultCallback(any()) } answers {
                        val status = mockk<Status>(relaxed = true) { every { isSuccess } returns delivered }
                        firstArg<ResultCallback<Status>>().onResult(status)
                    }
                }
            }
        }

    private suspend fun attached(): OutputSink {
        appWithId("cast:ABCD1234")
        library()
        return assertNotNull(createCastSink()).also { it.attach() }
    }

    private fun slide(body: String) = SlideEnvelope(slide = Slide(body = body))

    @Test
    fun `a build with no app id offers no casting`() {
        assertNull(createCastSink(), "no activity yet")
        appWithId(null)
        assertNull(createCastSink())
        appWithId("cast:")
        assertNull(createCastSink())
    }

    @Test
    fun `the app id is handed to Google's library without its prefix`() {
        appWithId("cast:12345678")

        assertEquals("12345678", castAppId(assertNotNull(ActivityHolder.current)))
        assertEquals(
            "12345678",
            CastOptionsProvider().getCastOptions(assertNotNull(ActivityHolder.current)).receiverApplicationId,
        )
        assertNull(CastOptionsProvider().getAdditionalSessionProviders(mockk()))
    }

    @Test
    fun `connecting names the TV and sends it the slide already up`() = runTest {
        val sink = attached()
        sink.render(slide("Amazing grace"))
        assertTrue(sent.isEmpty(), "nobody to send it to yet")

        listener.captured.onSessionStarting(session())
        assertEquals(SinkState.ATTACHING, sink.status.value.state)
        listener.captured.onSessionStarted(session(), "id")

        assertEquals(SinkState.ATTACHED, sink.status.value.state)
        assertEquals("Living room TV", sink.status.value.displayName)
        assertTrue("Amazing grace" in sent.single())
    }

    @Test
    fun `a slide goes to the connected TV as it changes`() = runTest {
        val sink = attached()
        every { manager.currentCastSession } returns session()

        sink.render(slide("Verse 2"))

        assertTrue("Verse 2" in sent.single())
    }

    @Test
    fun `a slide is not sent to a TV that has dropped off`() = runTest {
        val sink = attached()
        every { manager.currentCastSession } returns session(connected = false)

        sink.render(slide("Verse 2"))

        assertTrue(sent.isEmpty())
    }

    @Test
    fun `a slide that is refused or cannot be sent never crashes the service`() = runTest {
        val sink = attached()
        every { manager.currentCastSession } returns session(delivered = false)
        sink.render(slide("Verse 1"))

        val broken = session()
        every { broken.sendMessage(any(), any()) } throws IllegalStateException("not connected")
        every { manager.currentCastSession } returns broken
        sink.render(slide("Verse 2"))

        assertEquals(1, sent.size)
    }

    @Test
    fun `a session already running is picked up again`() = runTest {
        every { manager.currentCastSession } returns session(name = null)

        val sink = attached()

        assertEquals(SinkState.ATTACHED, sink.status.value.state)
        assertEquals("Google Cast", sink.status.value.displayName, "a TV with no name of its own")
    }

    @Test
    fun `lost Wi-Fi reads as waiting and coming back as connected`() = runTest {
        val sink = attached()
        listener.captured.onSessionStarted(session(), "id")

        listener.captured.onSessionSuspended(session(), 1)
        assertEquals(SinkState.ATTACHING, sink.status.value.state)

        listener.captured.onSessionResuming(session(), "id")
        listener.captured.onSessionResumed(session(), true)
        assertEquals(SinkState.ATTACHED, sink.status.value.state)
    }

    @Test
    fun `a TV that cannot be reached is an error and stopping is not`() = runTest {
        val sink = attached()

        listener.captured.onSessionStartFailed(session(), 15)
        assertEquals(SinkState.ERROR, sink.status.value.state)
        listener.captured.onSessionResumeFailed(session(), 15)
        assertEquals(SinkState.ERROR, sink.status.value.state)

        listener.captured.onSessionEnding(session())
        listener.captured.onSessionEnded(session(), 0)
        assertEquals(SinkState.DETACHED, sink.status.value.state)
    }

    @Test
    fun `leaving standalone ends the session`() = runTest {
        val sink = attached()
        sink.attach()
        listener.captured.onSessionStarted(session(), "id")

        sink.detach()
        sink.detach()

        verify(exactly = 1) { manager.endCurrentSession(true) }
        verify(exactly = 1) { manager.addSessionManagerListener(any(), CastSession::class.java) }
        assertEquals(SinkState.DETACHED, sink.status.value.state)
    }

    @Test
    fun `a phone where Google's library will not load says so`() = runTest {
        appWithId("cast:ABCD1234")
        library(problem = IllegalStateException("no Play services"))
        val failing = assertNotNull(createCastSink())
        failing.attach()
        assertEquals(SinkState.ERROR, failing.status.value.state)

        every { CastContext.getSharedInstance(any(), any()) } throws IllegalStateException("none")
        val throwing = assertNotNull(createCastSink())
        throwing.attach()
        assertEquals(SinkState.ERROR, throwing.status.value.state)
    }

    @Test
    fun `leaving standalone while Google's library is loading starts nothing`() = runTest {
        appWithId("cast:ABCD1234")
        library()
        val loaded = slot<OnSuccessListener<CastContext>>()
        val task = mockk<Task<CastContext>>()
        every { task.addOnSuccessListener(capture(loaded)) } returns task
        every { task.addOnFailureListener(any<OnFailureListener>()) } returns task
        every { CastContext.getSharedInstance(any(), any()) } returns task
        val sink = assertNotNull(createCastSink())
        sink.attach()

        sink.detach()
        loaded.captured.onSuccess(mockk { every { sessionManager } returns manager })

        verify(exactly = 0) { manager.addSessionManagerListener(any(), CastSession::class.java) }
        assertEquals(SinkState.DETACHED, sink.status.value.state)
    }

    @Test
    fun `a library that answers twice is listened to once`() = runTest {
        appWithId("cast:ABCD1234")
        library()
        val loaded = slot<OnSuccessListener<CastContext>>()
        val task = mockk<Task<CastContext>>()
        every { task.addOnSuccessListener(capture(loaded)) } returns task
        every { task.addOnFailureListener(any<OnFailureListener>()) } returns task
        every { CastContext.getSharedInstance(any(), any()) } returns task
        every { manager.currentCastSession } returns session(connected = false)
        val sink = assertNotNull(createCastSink())
        sink.attach()

        repeat(2) { loaded.captured.onSuccess(mockk { every { sessionManager } returns manager }) }

        verify(exactly = 1) { manager.addSessionManagerListener(any(), CastSession::class.java) }
        assertEquals(SinkState.DETACHED, sink.status.value.state)
    }

    @Test
    fun `with the app's screen gone there is nothing to attach to`() = runTest {
        appWithId("cast:ABCD1234")
        val sink = assertNotNull(createCastSink())
        ActivityHolder.current?.let { ActivityHolder.detach(it) }

        sink.detach()
        sink.attach()

        verify(exactly = 0) { CastContext.getSharedInstance(any(), any()) }
    }

    @Test
    fun `an app whose details cannot be read has no casting`() {
        val unreadable = mockk<Context>(relaxed = true) {
            every { packageManager.getApplicationInfo(any<String>(), any<Int>()) } throws IllegalStateException("gone")
        }
        assertNull(castAppId(unreadable))

        val bare = mockk<Context>(relaxed = true) {
            every { packageManager.getApplicationInfo(any<String>(), any<Int>()) } returns ApplicationInfo()
        }
        assertNull(castAppId(bare))
        assertNotNull(CastOptionsProvider().getCastOptions(bare))
    }

    @Test
    fun `stop casting ends the session whatever screen it is pressed on`() {
        stopCasting()
        verify(exactly = 0) { manager.endCurrentSession(any()) }

        appWithId("cast:ABCD1234")
        library()
        stopCasting()

        verify { manager.endCurrentSession(true) }
    }

    @Test
    fun `choosing a TV before there is a screen to ask on does nothing`() {
        chooseCastTv()
        appWithId(null)
        chooseCastTv()

        verify(exactly = 0) { CastContext.getSharedInstance(any(), any()) }
    }
}
