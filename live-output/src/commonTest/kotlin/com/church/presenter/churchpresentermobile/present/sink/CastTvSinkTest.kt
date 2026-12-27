package com.church.presenter.churchpresentermobile.present.sink

import com.church.presenter.churchpresentermobile.model.SlideEnvelope
import com.church.presenter.churchpresentermobile.present.SinkState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A Cast TV reached through Swift: what its row says, and when it is sent a slide. */
@OptIn(ExperimentalCoroutinesApi::class)
class CastTvSinkTest {

    private class FakeTv : CastTv {
        val sent = mutableListOf<String>()
        var stops = 0
        override fun choose() = Unit
        override fun stop() {
            stops++
        }
        override fun send(message: String) {
            sent += message
        }
        val revs get() = sent.map { Json.decodeFromString<SlideEnvelope>(it).rev }
    }

    private val tv = FakeTv()
    private val state = MutableStateFlow<CastTvState>(CastTvState.None)

    private fun sinkTest(body: suspend TestScope.(CastTvSink) -> Unit) = runTest(UnconfinedTestDispatcher()) {
        val sink = CastTvSink(tv, state, backgroundScope)
        sink.attach()
        body(sink)
    }

    @Test
    fun `the row follows the TV`() = sinkTest { sink ->
        assertEquals(CAST_SINK_ID, sink.id)
        assertEquals(SinkState.DETACHED, sink.status.value.state)

        state.value = CastTvState.Connecting
        assertEquals(SinkState.ATTACHING, sink.status.value.state)

        state.value = CastTvState.Connected("Hall TV")
        assertEquals(SinkState.ATTACHED, sink.status.value.state)
        assertEquals("Hall TV", sink.status.value.displayName)

        state.value = CastTvState.None
        assertEquals(SinkState.DETACHED, sink.status.value.state)
    }

    @Test
    fun `a TV with no name is called by what it is`() = sinkTest { sink ->
        state.value = CastTvState.Connected(null)

        assertEquals("Google Cast", sink.status.value.displayName)
    }

    @Test
    fun `a failure says why`() = sinkTest { sink ->
        state.value = CastTvState.Failed("Timed out")

        assertEquals(SinkState.FAILED, sink.status.value.state)
        assertTrue("Timed out" in sink.status.value.toString())
    }

    @Test
    fun `slides wait for the TV and then go straight to it`() = sinkTest { sink ->
        sink.render(SlideEnvelope(rev = 1))
        assertTrue(tv.sent.isEmpty())

        state.value = CastTvState.Connected("Hall TV")
        sink.render(SlideEnvelope(rev = 2))

        assertEquals(listOf(1L, 2L), tv.revs)
    }

    @Test
    fun `a TV that comes back is sent what is showing now`() = sinkTest { sink ->
        state.value = CastTvState.Connected("Hall TV")
        state.value = CastTvState.Waiting
        sink.render(SlideEnvelope(rev = 3))
        assertTrue(!sink.status.value.isAttached)

        state.value = CastTvState.Connected("Hall TV")

        assertEquals(listOf(3L), tv.revs)
    }

    @Test
    fun `letting go stops the TV once and no longer follows it`() = sinkTest { sink ->
        sink.attach()
        state.value = CastTvState.Connected("Hall TV")

        sink.detach()
        sink.detach()
        state.value = CastTvState.Connecting

        assertEquals(1, tv.stops)
        assertEquals(SinkState.DETACHED, sink.status.value.state)
    }
}
