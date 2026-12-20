package com.church.presenter.churchpresentermobile.pickers

import android.content.ContentResolver
import android.database.Cursor
import android.net.Uri
import com.church.presenter.churchpresentermobile.ui.standalone.pickedAudio
import io.ktor.utils.io.ByteChannel
import io.ktor.utils.io.readRemaining
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.io.readByteArray
import java.io.ByteArrayInputStream
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

/** What a picked audio file is called and how it is read, with the framework classes stood in for. */
class PickedAudioTest {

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
