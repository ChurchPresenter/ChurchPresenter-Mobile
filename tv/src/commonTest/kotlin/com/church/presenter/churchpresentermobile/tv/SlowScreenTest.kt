package com.church.presenter.churchpresentermobile.tv

import androidx.compose.ui.graphics.ImageBitmap
import com.church.presenter.churchpresentermobile.model.Slide
import com.church.presenter.churchpresentermobile.model.SlideEnvelope
import com.church.presenter.churchpresentermobile.model.SlideMessageType
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A TV slower than what it follows: everything sent still arrives, in order. */
class SlowScreenTest {

    private val phone = TvSource("Pixel", "10.0.0.2", 8766)

    private fun say(type: SlideMessageType, rev: Long, slide: Slide? = null) =
        Json.encodeToString(SlideEnvelope(rev = rev, type = type, slide = slide))

    @Test
    fun `a burst of slides is shown to the last one on a TV that draws slowly`() = runTest {
        val states = phoneLiveStates(phone) { _, onText ->
            repeat(BURST) { onText(Json.encodeToString(SlideEnvelope(rev = it.toLong(), slide = Slide(body = "$it")))) }
            awaitCancellation()
        }

        val seen = states.onEach { delay(SLOW_MS) }.take(BURST + 1).toList()

        assertEquals(List(BURST) { "$it" }, seen.filterIsInstance<LiveState.Showing>().map { it.slide.body })
    }

    @Test
    fun `an ending is told however far behind the TV is`() = runTest {
        val states = phoneLiveStates(phone) { _, onText ->
            repeat(BURST) { onText(say(SlideMessageType.BYE, it.toLong())) }
            repeat(BURST) { onText("""{"v":999,"rev":$it}""") }
            error("the phone was closed")
        }

        val seen = states.onEach { delay(SLOW_MS) }.take(2 * BURST + 2).toList()

        assertEquals(BURST, seen.count { it == LiveState.Ended })
        assertEquals(BURST, seen.count { it == LiveState.TooNew })
        assertEquals(LiveState.Lost(null), seen[2 * BURST + 1])
    }

    @Test
    fun `a phone that keeps vanishing is tried again behind a TV that has not caught up`() = runTest {
        var tries = 0
        val states = phoneLiveStates(phone) { _, _ -> tries++ }

        states.onEach { delay(VERY_SLOW_MS) }.take(BURST).toList()

        assertTrue(tries >= BURST - 1, "tried $tries times")
    }

    @Test
    fun `an address is read with whatever it is typed with around it`() {
        assertEquals(phone.copy(name = "10.0.0.2"), parseAddress("  ws://10.0.0.2:8766/ "))
        assertEquals(1234, parseAddress("10.0.0.2", defaultPort = 1234)?.port)
        listOf("", ":8766", "10.0 .0.2", "10.0.0.2:0", "10.0.0.2:65536", "10.0.0.2:x", "10.0.0.2:99999999999").forEach {
            assertEquals(null, parseAddress(it), it)
        }
    }

    @Test
    fun `a desktop's pictures all arrive on a TV that draws slowly`() = runTest {
        val picture = object : ImageBitmap {
            override val width = 1
            override val height = 1
            override val colorSpace get() = error("not drawn")
            override val hasAlpha = false
            override val config get() = error("not drawn")
            override fun readPixels(
                buffer: IntArray,
                startX: Int,
                startY: Int,
                width: Int,
                height: Int,
                bufferOffset: Int,
                stride: Int,
            ) = Unit
            override fun prepareToDraw() = Unit
        }
        val frame = ByteArray(FRAME_HEADER_BYTES + 1).also { bytes ->
            listOf(11, 15, 19, 23).forEach { bytes[it] = 1 }
        }
        val states = desktopLiveStates(
            phone,
            connect = { _, onBytes ->
                onBytes(byteArrayOf(1)) // Too short to be a picture: passed over.
                repeat(BURST) { onBytes(frame) }
            },
            compositor = {
                FrameCompositor(decode = { picture }, paint = { _, _, _ -> }, create = { _, _ -> picture })
            },
        )

        val seen = states.onEach { delay(SLOW_MS) }.take(2 * BURST + 2).toList()

        assertEquals(List(BURST) { it + 1 }, seen.filterIsInstance<LiveState.Picture>().take(BURST).map { it.version })
        assertEquals(picture, (seen[BURST + 1] as LiveState.Lost).lastPicture)
    }

    private companion object {
        const val BURST = 200
        const val SLOW_MS = 1L
        const val VERY_SLOW_MS = 60_000L
    }
}
