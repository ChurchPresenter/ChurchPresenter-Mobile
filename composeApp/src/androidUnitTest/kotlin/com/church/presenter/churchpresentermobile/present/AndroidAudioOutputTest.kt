package com.church.presenter.churchpresentermobile.present

import android.content.ContentResolver
import android.database.Cursor
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import com.church.presenter.churchpresentermobile.ui.standalone.pickedAudio
import io.ktor.utils.io.ByteChannel
import io.ktor.utils.io.readRemaining
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.slot
import io.mockk.unmockkAll
import io.mockk.verify
import java.io.ByteArrayInputStream
import java.io.IOException
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.io.readByteArray
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The phone's player and the audio picker, with the framework classes stood in for. */
class AndroidAudioOutputTest {

    @BeforeTest
    fun stubTheAttributes() {
        mockkConstructor(AudioAttributes.Builder::class)
        val builder = mockk<AudioAttributes.Builder>(relaxed = true)
        every { anyConstructed<AudioAttributes.Builder>().setUsage(any()) } returns builder
        every { builder.setContentType(any()) } returns builder
        every { builder.build() } returns mockk()
    }

    @AfterTest
    fun restore() = unmockkAll()

    @Test
    fun aTrackPlaysAtTheChosenLevelAndSaysWhenItEnds() {
        val player = mockk<MediaPlayer>(relaxed = true)
        val finished = slot<MediaPlayer.OnCompletionListener>()
        every { player.setOnCompletionListener(capture(finished)) } returns Unit
        var ended = false
        val output = AndroidAudioOutput { player }
        output.setVolume(0.5f)

        assertTrue(output.play("/music/a.mp3") { ended = true })
        finished.captured.onCompletion(player)
        output.pause()
        output.resume()
        output.setVolume(0.2f)
        output.stop()

        assertTrue(ended)
        verify { player.setVolume(0.5f, 0.5f) }
        verify { player.setVolume(0.2f, 0.2f) }
        verify { player.release() }
    }

    @Test
    fun anUnplayableFileIsReleasedAndRefused() {
        val player = mockk<MediaPlayer>(relaxed = true)
        every { player.prepare() } throws IOException("not audio")
        val output = AndroidAudioOutput { player }

        assertFalse(output.play("/music/a.mp3") {})
        output.pause()
        output.resume()
        output.setVolume(1f)

        verify { player.release() }
        verify(exactly = 0) { player.start() }
    }

    @Test
    fun aPickedFileIsNamedByItsProviderAndStreamedWhole() = runBlocking {
        val uri = mockk<Uri>()
        val cursor = mockk<Cursor>(relaxUnitFun = true) {
            every { moveToFirst() } returns true
            every { getString(0) } returns "Prelude.mp3"
        }
        val resolver = mockk<ContentResolver> {
            every { query(uri, any(), null, null, null) } returns cursor
            every { openInputStream(uri) } returns ByteArrayInputStream(byteArrayOf(1, 2, 3))
        }
        val picked = pickedAudio(uri, resolver)
        val channel = ByteChannel()

        val read = async { channel.readRemaining().readByteArray() }
        picked.streamTo(channel) {}
        channel.flushAndClose()

        assertEquals("Prelude.mp3", picked.fileName)
        assertContentEquals(byteArrayOf(1, 2, 3), read.await())
    }

    @Test
    fun aFileWithNoNameGetsAStandIn() {
        val uri = mockk<Uri>()
        val resolver = mockk<ContentResolver> { every { query(uri, any(), null, null, null) } returns null }

        assertEquals("music.mp3", pickedAudio(uri, resolver).fileName)
    }
}
