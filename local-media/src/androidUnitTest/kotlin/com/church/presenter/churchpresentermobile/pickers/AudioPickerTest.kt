package com.church.presenter.churchpresentermobile.pickers

import android.content.Context
import com.church.presenter.churchpresentermobile.network.PickedMediaFile
import com.church.presenter.churchpresentermobile.ui.standalone.AudioPicker
import com.church.presenter.churchpresentermobile.ui.standalone.pickedAudio
import io.ktor.utils.io.ByteChannel
import io.ktor.utils.io.readRemaining
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlinx.io.readByteArray
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * The music picker, through a real composition: what it asks for and hands over.
 *
 * Outside the `ui` package because testDebugUnitTest leaves that one out: its tests need Skia, this does not.
 */
class AudioPickerTest {

    private val registry = FakeResultRegistry()

    @Test
    fun `the music picker hands over every track by name`() = runTest {
        val first = fakeUri()
        val second = fakeUri()
        val fake = FakeResolver(
            mapOf(
                first to FakeDocument(name = "Prelude.mp3", bytes = byteArrayOf(7)),
                second to FakeDocument(noCursor = true),
            ),
        )
        val context: Context = mockk {
            every { applicationContext } returns this@mockk
            every { contentResolver } returns fake.resolver
        }
        val tracks = mutableListOf<PickedMediaFile>()
        var launch: () -> Unit = {}
        val composition = composeOnce(backgroundScope.coroutineContext, context, registry) {
            AudioPicker(onPicked = { tracks += it }) { launch = it }
        }

        launch()
        registry.answer(listOf(first, second))
        composition.dispose()

        assertEquals(listOf<Any?>("audio/*"), (registry.launches.last().second as Array<*>).toList())
        assertEquals(listOf("Prelude.mp3", "music.mp3"), tracks.map { it.fileName })
        val channel = ByteChannel()
        tracks.first().streamTo(channel) {}
        channel.close()
        assertContentEquals(byteArrayOf(7), channel.readRemaining().readByteArray())
    }

    @Test
    fun `a track that cannot be opened says so when it is copied`() = runTest {
        val gone = fakeUri()
        val track = pickedAudio(gone, FakeResolver(mapOf(gone to FakeDocument(hasRow = false))).resolver)

        assertEquals("music.mp3", track.fileName)
        assertFailsWith<IllegalStateException> { track.streamTo(ByteChannel()) {} }
    }
}
