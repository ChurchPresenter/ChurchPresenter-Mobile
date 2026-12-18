package com.church.presenter.churchpresentermobile.bibleimport.catalog

import com.church.presenter.churchpresentermobile.library.FileStore
import com.church.presenter.churchpresentermobile.testutil.InMemoryFileStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** How each source's status is decided when the network, GitHub or the cache misbehaves. */
@OptIn(ExperimentalCoroutinesApi::class)
class BibleWebCatalogBranchesTest {

    private val csv = """
        |languageCode,translationId,languageNameInEnglish,languageName,Redistributable,downloadable,shortTitle
        |eng,engkjv,English,English,True,True,King James Version
    """.trimMargin()

    private val tree = """
        {"truncated":false,"tree":[{"path":"zefania-sharp-sourceforge-backup/Bibles/ENG/a/b.zip","type":"blob","sha":"s","size":1}]}
    """.trimIndent()

    /** Eight days in: past the cache's one-week lifetime, so a copy dated zero is old. */
    private val eightDays = 8L * 24 * 60 * 60 * 1000

    private fun TestScope.catalog(fetcher: WebFetcher, storage: FileStore = InMemoryFileStorage(), now: Long = 0L) =
        BibleWebCatalog(fetcher, storage, now = { now }, work = UnconfinedTestDispatcher(testScheduler))

    @Test
    fun `a rate limit with nothing cached reports when the limit resets`() = runTest {
        val headers = mapOf("x-ratelimit-remaining" to "0", "x-ratelimit-reset" to "1700")
        val limited = WebResponse(403, headers, ByteArray(0))
        val snapshot = catalog(FakeWebFetcher(mapOf(ZefaniaCatalog.CATALOG_URL to limited))).load()

        val status = snapshot.sources[BibleSource.ZEFANIA]
        assertEquals(SourceStatus.RateLimited(1700L), status)
        assertEquals(1700L, (status as SourceStatus.RateLimited).resetEpochSeconds)
    }

    @Test
    fun `a forbidden answer that is not a rate limit is a failure`() = runTest {
        val forbidden = WebResponse(403, emptyMap(), ByteArray(0))
        val snapshot = catalog(FakeWebFetcher(mapOf(ZefaniaCatalog.CATALOG_URL to forbidden))).load()

        assertEquals(SourceStatus.Failed, snapshot.sources[BibleSource.ZEFANIA])
    }

    @Test
    fun `a not-modified answer with nothing cached is a failure`() = runTest {
        val notModified = WebResponse(304, emptyMap(), ByteArray(0))
        val snapshot = catalog(FakeWebFetcher(mapOf(EBibleCatalog.CATALOG_URL to notModified))).load()

        assertEquals(SourceStatus.Failed, snapshot.sources[BibleSource.EBIBLE])
        assertEquals(0, snapshot.count(BibleSource.EBIBLE))
    }

    @Test
    fun `a cache with no metadata is dated zero and refetched once old`() = runTest {
        val storage = InMemoryFileStorage(mapOf("catalog_ebible.txt" to csv))
        val fetcher = FakeWebFetcher(mapOf(EBibleCatalog.CATALOG_URL to ok(csv.encodeToByteArray())))

        val snapshot = catalog(fetcher, storage, now = eightDays).load()

        assertTrue(EBibleCatalog.CATALOG_URL in fetcher.requested, "a cache dated zero is a week old")
        assertEquals(SourceStatus.Fresh(eightDays), snapshot.sources[BibleSource.EBIBLE])
    }

    @Test
    fun `cache metadata that is not a time counts as ancient and stale when offline`() = runTest {
        val storage = InMemoryFileStorage(
            mapOf("catalog_ebible.txt" to csv, "catalog_ebible.meta" to "yesterday"),
        )
        val offline = FakeWebFetcher(emptyMap()).apply { failWith = IllegalStateException("offline") }

        val snapshot = catalog(offline, storage, now = eightDays).load()

        assertEquals(SourceStatus.Stale(0L), snapshot.sources[BibleSource.EBIBLE])
        assertEquals(1, snapshot.count(BibleSource.EBIBLE))
    }

    @Test
    fun `a cached list that no longer parses is ignored and fetched again`() = runTest {
        val storage = InMemoryFileStorage(
            mapOf("catalog_zefania.txt" to "not json", "catalog_zefania.meta" to "0\n\"v1\""),
        )
        val fetcher = FakeWebFetcher(mapOf(ZefaniaCatalog.CATALOG_URL to ok(tree.encodeToByteArray())))

        val snapshot = catalog(fetcher, storage).load()

        assertEquals(SourceStatus.Fresh(0L), snapshot.sources[BibleSource.ZEFANIA])
        assertEquals(1, snapshot.count(BibleSource.ZEFANIA))
    }

    @Test
    fun `a cache that cannot be written still serves the fresh list`() = runTest {
        val inner = InMemoryFileStorage()
        val readOnly = object : FileStore by inner {
            override fun write(name: String, text: String) = error("read-only")
        }
        val fetcher = FakeWebFetcher(mapOf(EBibleCatalog.CATALOG_URL to ok(csv.encodeToByteArray())))

        val snapshot = catalog(fetcher, readOnly, now = 9L).load()

        assertEquals(SourceStatus.Fresh(9L), snapshot.sources[BibleSource.EBIBLE])
        assertEquals(listOf("King James Version"), snapshot.bibles.map { it.displayName })
        assertEquals(9L, snapshot.fetchedAtMs)
    }

    @Test
    fun `a cancelled load is not mistaken for an offline source`() = runTest {
        val fetcher = FakeWebFetcher(emptyMap()).apply { failWith = CancellationException("left the screen") }

        assertFailsWith<CancellationException> { catalog(fetcher).load() }
    }

    @Test
    fun `an empty snapshot is unavailable and has no fetch time`() {
        assertTrue(CatalogSnapshot.EMPTY.isUnavailable)
        assertEquals(null, CatalogSnapshot.EMPTY.fetchedAtMs)
    }
}
