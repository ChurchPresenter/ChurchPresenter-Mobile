package com.church.presenter.churchpresentermobile.bibleimport.catalog

import com.church.presenter.churchpresentermobile.library.FileStore
import com.church.presenter.churchpresentermobile.library.LocalBibleRepository
import com.church.presenter.churchpresentermobile.library.StoredZip
import com.church.presenter.churchpresentermobile.testutil.InMemoryFileStorage
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** The install queue's less travelled paths: late progress, repeated asks and odd failures. */
@OptIn(ExperimentalCoroutinesApi::class)
class BibleDownloadsBranchesTest {

    private val zefania = """
        <XMLBIBLE biblename="Біблія (Огієнко)">
          <INFORMATION><language>UKR</language></INFORMATION>
          <BIBLEBOOK bnumber="43"><CHAPTER cnumber="3">
            <VERS vnumber="16">Бо так полюбив Бог світ</VERS>
          </CHAPTER></BIBLEBOOK>
        </XMLBIBLE>
    """.trimIndent().encodeToByteArray()

    /** Filed under the Russian folder, as the Zefania archive really does with this one. */
    private val ogienko = CatalogBible(
        source = BibleSource.ZEFANIA,
        downloadKey = "Bibles/RUS/ogi/SF_UKR_OGI.zip",
        language = "RUS",
        languageName = "Russian",
        identifier = "OGI",
        displayName = "Ogienko",
        fileStem = "UKR_OGI",
    )

    private val url = ZefaniaCatalog.downloadUrl(ogienko.downloadKey)

    private val zip = StoredZip.write(listOf("SF_UKR_OGI.xml" to zefania))

    private fun TestScope.downloads(
        fetcher: WebFetcher,
        repository: LocalBibleRepository = LocalBibleRepository(InMemoryFileStorage()),
    ) = BibleDownloads(
        repository,
        fetcher,
        clock = { 0L },
        scope = this,
        convertDispatcher = UnconfinedTestDispatcher(testScheduler),
    )

    @Test
    fun `a Bible filed under another language is labelled by the language it turned out to be`() = runTest {
        val repository = LocalBibleRepository(InMemoryFileStorage())
        val downloads = downloads(FakeWebFetcher(mapOf(url to ok(zip))), repository)

        downloads.install(ogienko)
        val done = downloads.states.first { it[ogienko.key] is InstallState.Done }[ogienko.key]

        assertEquals("Ukrainian", assertIs<InstallState.Done>(done).installed.languageName)
        assertEquals("Zefania", repository.index.value.bibles.single().origin)
    }

    @Test
    fun `asking again while an install is running changes nothing`() = runTest {
        val fetcher = FakeWebFetcher(mapOf(url to ok(zip))).apply { gate = CompletableDeferred() }
        val downloads = downloads(fetcher)
        downloads.install(ogienko)
        testScheduler.advanceUntilIdle()
        assertIs<InstallState.Running>(downloads.states.value[ogienko.key])

        downloads.install(ogienko)
        testScheduler.advanceUntilIdle()

        assertEquals(1, fetcher.requested.size)
        downloads.cancel(ogienko.key)
    }

    @Test
    fun `cancelling or dismissing an install nobody started is harmless`() = runTest {
        val downloads = downloads(FakeWebFetcher(emptyMap()))

        downloads.cancel("ZEFANIA:nothing")
        downloads.dismiss("ZEFANIA:nothing")
        downloads.retry("ZEFANIA:nothing")

        assertTrue(downloads.states.value.isEmpty())
    }

    @Test
    fun `a failed install can be dismissed once the operator has seen it`() = runTest {
        val downloads = downloads(FakeWebFetcher(emptyMap()))
        downloads.install(ogienko)
        downloads.states.first { it[ogienko.key] is InstallState.Failed }

        downloads.dismiss(ogienko.key)

        assertFalse(ogienko.key in downloads.states.value)
    }

    @Test
    fun `progress that lands after a cancel does not bring the install back`() = runTest {
        lateinit var downloads: BibleDownloads
        val repository = LocalBibleRepository(InMemoryFileStorage())
        val fetcher = object : WebFetcher {
            override suspend fun get(
                url: String,
                headers: Map<String, String>,
                onProgress: (Long, Long?) -> Unit,
            ): WebResponse {
                downloads.cancel(ogienko.key)
                onProgress(zip.size.toLong(), zip.size.toLong())
                return ok(zip)
            }
        }
        downloads = downloads(fetcher, repository)

        downloads.install(ogienko)
        testScheduler.advanceUntilIdle()

        assertFalse(ogienko.key in downloads.states.value)
        assertTrue(repository.index.value.isEmpty)
    }

    @Test
    fun `an unexpected failure with no message still ends the install as unknown`() = runTest {
        val inner = InMemoryFileStorage()
        val storage = object : FileStore by inner {
            override fun write(name: String, text: String) = throw UnsupportedOperationException()
        }
        val downloads = downloads(FakeWebFetcher(mapOf(url to ok(zip))), LocalBibleRepository(storage))

        downloads.install(ogienko)
        val failed = downloads.states.first { it[ogienko.key] is InstallState.Failed }[ogienko.key]

        val state = assertIs<InstallState.Failed>(failed)
        assertEquals(InstallFailure.UNKNOWN, state.failure)
        assertEquals("", state.detail)
        assertEquals(InstallStep.INSTALL, state.progress.step)
    }
}
