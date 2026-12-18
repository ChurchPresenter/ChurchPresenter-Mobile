package com.church.presenter.churchpresentermobile.network

import com.church.presenter.churchpresentermobile.library.LocalBibleRepository
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.BibleBook
import com.church.presenter.churchpresentermobile.model.BibleVerse
import com.church.presenter.churchpresentermobile.testutil.InMemoryFileStorage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A translation that finishes downloading while the desktop is being asked — and then fails to
 * answer — is read instead of the desktop's error.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class BibleCatalogBranchesTest {

    private val module = """
        ##Title: King James Version
        ##Abbreviation: KJV
        1 Genesis 50
        -----
        B001C001V001 1 1 1 In the beginning God created the heavens and the earth.
    """.trimIndent()

    /** A desktop that drops off the network, and a download that lands while it is being asked. */
    private class DroppingReader(private val onAsk: () -> Unit) : BibleReader {
        override suspend fun getBooks(): Result<List<BibleBook>> {
            onAsk()
            return Result.failure(IllegalStateException("desktop unreachable"))
        }

        override suspend fun getChapter(bookNumber: Int, chapter: Int): Result<List<BibleVerse>> {
            onAsk()
            return Result.failure(IllegalStateException("desktop unreachable"))
        }
    }

    @Test
    fun `books fall back to a translation installed while the desktop was failing`() = runTest {
        val bibles = LocalBibleRepository(InMemoryFileStorage())
        val reader = DroppingReader { bibles.install("en_KJV.spb", module) }
        val catalog = BibleCatalog(MutableStateFlow(AppMode.REMOTE), reader, bibles)

        val books = catalog.books().getOrThrow()

        assertEquals(listOf("Genesis"), books.map { it.displayName })
    }

    @Test
    fun `a chapter falls back to a translation installed while the desktop was failing`() = runTest {
        val bibles = LocalBibleRepository(InMemoryFileStorage())
        val reader = DroppingReader { bibles.install("en_KJV.spb", module) }
        val catalog = BibleCatalog(
            MutableStateFlow(AppMode.REMOTE),
            reader,
            bibles,
            work = UnconfinedTestDispatcher(testScheduler),
        )

        val verses = catalog.chapter(1, 1).getOrThrow()

        assertEquals("In the beginning God created the heavens and the earth.", verses.single().text)
    }

    @Test
    fun `the abbreviation is the downloaded translation's and empty for a desktop`() {
        val installed = LocalBibleRepository(InMemoryFileStorage()).also { it.install("en_KJV.spb", module) }
        val remote = MutableStateFlow(AppMode.REMOTE)
        val reader = DroppingReader {}
        val standalone = MutableStateFlow(AppMode.STANDALONE)
        val empty = LocalBibleRepository(InMemoryFileStorage())

        assertEquals("KJV", BibleCatalog(remote, reader, installed).activeBibleAbbreviation)
        assertEquals("", BibleCatalog(remote, reader, empty).activeBibleAbbreviation)
        assertEquals("", BibleCatalog(remote, reader).activeBibleAbbreviation)
        assertEquals("", BibleCatalog(standalone, reader, empty).activeBibleAbbreviation)
    }
}
