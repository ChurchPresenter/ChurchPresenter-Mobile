package com.church.presenter.churchpresentermobile

import android.content.ContentResolver
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import io.mockk.every
import io.mockk.mockk
import java.io.ByteArrayInputStream
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SharedFilesTest {

    @Suppress("DEPRECATION")
    private fun intent(
        action: String,
        stream: Uri? = null,
        streams: ArrayList<Uri>? = null,
        view: Uri? = null,
        text: String? = null,
        subject: String? = null,
    ): Intent = mockk {
        every { this@mockk.action } returns action
        every { data } returns view
        every { getParcelableExtra<Uri>(Intent.EXTRA_STREAM) } returns stream
        every { getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM) } returns streams
        every { getCharSequenceExtra(Intent.EXTRA_TEXT) } returns text
        every { getStringExtra(Intent.EXTRA_SUBJECT) } returns subject
    }

    /** A resolver holding [files], each with the display name its provider reports (null: none). */
    private fun resolver(vararg files: Triple<Uri, String?, String>): ContentResolver {
        val resolver = mockk<ContentResolver>()
        files.forEach { (uri, name, body) ->
            val cursor = mockk<Cursor>(relaxUnitFun = true) {
                every { moveToFirst() } returns (name != null)
                every { getString(0) } returns name
            }
            every { resolver.query(uri, any(), null, null, null) } returns cursor
            every { resolver.openInputStream(uri) } returns ByteArrayInputStream(body.encodeToByteArray())
        }
        return resolver
    }

    private fun uri(last: String?): Uri = mockk { every { lastPathSegment } returns last }

    private fun read(intent: Intent, resolver: ContentResolver = resolver()) =
        readSharedFiles(intent, resolver).map { it.fileName to it.bytes.decodeToString() }

    @Test
    fun `a share of one or several files is one`() {
        assertTrue(carriesFiles(Intent.ACTION_SEND, null))
        assertTrue(carriesFiles(Intent.ACTION_SEND_MULTIPLE, null))
    }

    @Test
    fun `opening a file counts but a connect link does not`() {
        assertTrue(carriesFiles(Intent.ACTION_VIEW, ContentResolver.SCHEME_CONTENT))
        assertTrue(carriesFiles(Intent.ACTION_VIEW, ContentResolver.SCHEME_FILE))
        assertFalse(carriesFiles(Intent.ACTION_VIEW, "churchpresenter"))
        assertFalse(carriesFiles(Intent.ACTION_MAIN, null))
        assertFalse(carriesFiles(null, null))
    }

    @Test
    fun `an attached file is read under the name its provider gives`() {
        val file = uri("12345")

        val read = read(intent(Intent.ACTION_SEND, stream = file), resolver(Triple(file, "Grace.txt", "words")))

        assertEquals(listOf("Grace.txt" to "words"), read)
    }

    @Test
    fun `without a display name the path names it, and failing that a stand-in`() {
        val named = uri("hymn.cho")
        val bare = uri(null)

        val read = read(
            intent(Intent.ACTION_SEND_MULTIPLE, streams = arrayListOf(named, bare)),
            resolver(Triple(named, null, "a"), Triple(bare, null, "b")),
        )

        assertEquals(listOf("hymn.cho" to "a", "Shared hymn" to "b"), read)
    }

    @Test
    fun `an opened file comes from the intent's data`() {
        val file = uri("set.cpset")

        val read = read(intent(Intent.ACTION_VIEW, view = file), resolver(Triple(file, "set.cpset", "{}")))

        assertEquals(listOf("set.cpset" to "{}"), read)
    }

    @Test
    fun `a file that cannot be read is left out`() {
        val gone = uri("gone")
        val closed = uri("closed")
        val broken = mockk<ContentResolver> {
            every { query(any(), any(), null, null, null) } returns null
            every { openInputStream(gone) } throws IOException("revoked")
            every { openInputStream(closed) } returns null
        }

        val read = read(intent(Intent.ACTION_SEND_MULTIPLE, streams = arrayListOf(gone, closed)), broken)

        assertTrue(read.isEmpty())
    }

    @Test
    fun `shared text is a hymn titled by its subject`() {
        val read = read(intent(Intent.ACTION_SEND, text = "words", subject = "Grace"))

        assertEquals(listOf("Grace" to "words"), read)
    }

    @Test
    fun `shared text without a subject gets a stand-in title`() {
        assertEquals(listOf("Shared hymn" to "words"), read(intent(Intent.ACTION_SEND, text = "words")))
        assertEquals(
            listOf("Shared hymn" to "words"),
            read(intent(Intent.ACTION_SEND, text = "words", subject = " ")),
        )
    }

    @Test
    fun `a share with nothing in it brings nothing`() {
        assertTrue(read(intent(Intent.ACTION_SEND)).isEmpty())
        assertTrue(read(intent(Intent.ACTION_SEND, text = "  ")).isEmpty())
        assertTrue(read(intent(Intent.ACTION_SEND_MULTIPLE)).isEmpty())
    }

    @Test
    fun `a stream is read whole up to the limit and refused past it`() {
        val bytes = byteArrayOf(1, 2, 3, 4)

        assertContentEquals(bytes, ByteArrayInputStream(bytes).readNBytesCapped(4))
        assertNull(ByteArrayInputStream(bytes).readNBytesCapped(3))
    }
}
