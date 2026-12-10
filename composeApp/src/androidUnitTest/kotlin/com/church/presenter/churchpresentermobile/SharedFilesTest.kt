package com.church.presenter.churchpresentermobile

import android.content.ContentResolver
import android.content.Intent
import java.io.ByteArrayInputStream
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SharedFilesTest {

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
    fun `a stream is read whole up to the limit and refused past it`() {
        val bytes = byteArrayOf(1, 2, 3, 4)

        assertContentEquals(bytes, ByteArrayInputStream(bytes).readNBytesCapped(4))
        assertNull(ByteArrayInputStream(bytes).readNBytesCapped(3))
    }
}
