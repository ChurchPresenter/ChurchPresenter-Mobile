package com.church.presenter.churchpresentermobile.pickers

import android.content.ContentResolver
import android.database.Cursor
import android.net.Uri
import android.provider.OpenableColumns
import io.mockk.every
import io.mockk.mockk
import java.io.ByteArrayInputStream

/** The column a fake cursor reports the display name in. */
private const val NAME_COLUMN = 0

/** The column a fake cursor reports the size in. */
private const val SIZE_COLUMN = 1

/**
 * A provider's answer for one document: its name and size columns (null when the provider has no
 * such column), whether it has a row at all, and its content (null when it cannot be opened).
 */
internal class FakeDocument(
    val name: String? = null,
    val size: Long? = null,
    val hasRow: Boolean = true,
    val bytes: ByteArray? = null,
    val noCursor: Boolean = false,
)

/** A mocked [Uri] with an optional last path segment; Uri is abstract in the stub android.jar. */
internal fun fakeUri(lastPathSegment: String? = null): Uri = mockk {
    every { this@mockk.lastPathSegment } returns lastPathSegment
}

/** A cursor answering for [doc] the way a document provider does. */
internal fun fakeCursor(doc: FakeDocument): Cursor = mockk(relaxUnitFun = true) {
    every { moveToFirst() } returns doc.hasRow
    every { getColumnIndex(OpenableColumns.DISPLAY_NAME) } returns if (doc.name != null) NAME_COLUMN else -1
    every { getColumnIndex(OpenableColumns.SIZE) } returns if (doc.size != null) SIZE_COLUMN else -1
    every { getString(NAME_COLUMN) } returns doc.name
    every { getLong(SIZE_COLUMN) } answers { doc.size ?: 0L }
}

/** A resolver serving each uri in [docs]; [openCount] counts how often a document is opened. */
internal class FakeResolver(private val docs: Map<Uri, FakeDocument>) {
    var openCount = 0
        private set

    val resolver: ContentResolver = mockk {
        docs.forEach { (uri, doc) ->
            every { query(uri, any(), null, null, null) } returns if (doc.noCursor) null else fakeCursor(doc)
            every { openInputStream(uri) } answers {
                openCount++
                doc.bytes?.let { ByteArrayInputStream(it) }
            }
        }
    }
}

/** A resolver that throws [failure] when [uri] is opened. */
internal fun failingResolver(uri: Uri, failure: Throwable): ContentResolver = mockk {
    every { query(uri, null, null, null, null) } returns null
    every { openInputStream(uri) } throws failure
}
