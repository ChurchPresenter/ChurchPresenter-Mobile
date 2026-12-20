package com.church.presenter.churchpresentermobile.bibleimport.catalog

import com.church.presenter.churchpresentermobile.bibleimport.ImportHints
import com.church.presenter.churchpresentermobile.library.StoredZip
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** A fetcher whose whole behaviour is one lambda, for the download paths a canned map cannot reach. */
private class LambdaFetcher(
    private val answer: suspend (onProgress: (Long, Long?) -> Unit) -> WebResponse,
) : WebFetcher {
    override suspend fun get(
        url: String,
        headers: Map<String, String>,
        onProgress: (Long, Long?) -> Unit,
    ): WebResponse = answer(onProgress)
}

/** The downloader and converter, driven directly: each refusal names the failure the screen explains. */
class BibleInstallerBranchesTest {

    private val usfx = """
        <usfx><languageCode>eng</languageCode>
        <book id="JHN"><c id="3"/><v id="16"/>For God so loved the world.<ve/></book></usfx>
    """.trimIndent().encodeToByteArray()

    private val zefania = """
        <XMLBIBLE biblename="Біблія (Огієнко)">
          <INFORMATION><language>UKR</language></INFORMATION>
          <BIBLEBOOK bnumber="43"><CHAPTER cnumber="3">
            <VERS vnumber="16">Бо так полюбив Бог світ</VERS>
          </CHAPTER></BIBLEBOOK>
        </XMLBIBLE>
    """.trimIndent().encodeToByteArray()

    private val web = CatalogBible(
        source = BibleSource.EBIBLE,
        downloadKey = "engwebp",
        language = "ENG",
        identifier = "engwebp",
        displayName = "World English Bible",
        fileStem = "ENG_WEBP",
    )

    private val ogienko = CatalogBible(
        source = BibleSource.ZEFANIA,
        downloadKey = "Bibles/UKR/ogi/SF_UKR_OGI.zip",
        language = "UKR",
        identifier = "OGI",
        displayName = "Ogienko",
        fileStem = "UKR_OGI",
    )

    private fun installer(fetcher: WebFetcher) = BibleInstaller(fetcher, clock = { 0L })

    private fun offline() = installer(LambdaFetcher { error("unused") })

    /** [zip] with one byte of [entry]'s stored data flipped, so the entry fails its CRC. */
    private fun damaged(zip: ByteArray, entry: ByteArray): ByteArray {
        val at = (0..zip.size - entry.size).first { start -> entry.indices.all { zip[start + it] == entry[it] } }
        return zip.copyOf().also { it[at] = (it[at] + 1).toByte() }
    }

    // ── download ─────────────────────────────────────────────────────────────

    @Test
    fun `a progress report without a total keeps the catalogue's size`() = runTest {
        val seen = mutableListOf<InstallProgress>()
        val fetcher = LambdaFetcher { onProgress ->
            onProgress(3, null)
            WebResponse(200, emptyMap(), usfx)
        }

        installer(fetcher).download(web.copy(sizeBytes = usfx.size.toLong())) { seen += it }

        assertEquals(usfx.size.toLong(), seen[1].totalBytes)
        assertEquals(3, seen[1].downloadedBytes)
        assertEquals("engwebp_usfx.zip", seen.first().downloadName)
    }

    @Test
    fun `a dropped connection with no message is still a network failure`() = runTest {
        val failure = assertFailsWith<InstallException> {
            installer(LambdaFetcher { throw IllegalStateException() }).download(web) {}
        }

        assertEquals(InstallFailure.NETWORK, failure.failure)
        assertEquals("download failed", failure.message)
    }

    @Test
    fun `a cancelled download is not reported as a failure`() = runTest {
        assertFailsWith<CancellationException> {
            installer(LambdaFetcher { throw CancellationException("closed") }).download(web) {}
        }
    }

    @Test
    fun `a checksum is compared regardless of case and the download moves on to convert`() = runTest {
        val checked = web.copy(checksum = gitBlobSha1(usfx).uppercase())

        val (body, progress) = installer(LambdaFetcher { WebResponse(200, emptyMap(), usfx) }).download(checked) {}

        assertEquals(usfx.size, body.size)
        assertEquals(InstallStep.CONVERT, progress.step)
        assertEquals(0L, progress.downloadMs)
    }

    // ── convert ──────────────────────────────────────────────────────────────

    @Test
    fun `a Zefania zip converts its largest XML and ignores any book names file`() {
        val zip = StoredZip.write(
            listOf(
                "readme.xml" to "<a/>".encodeToByteArray(),
                "SF_UKR_OGI.xml" to zefania,
                "BookNames.xml" to """<BookNames><book code="JHN" short="X"/></BookNames>""".encodeToByteArray(),
            ),
        )

        val module = offline().convert(ogienko, zip) {}

        assertEquals("Біблія (Огієнко)", module.bible.name)
        assertEquals("UKR", module.bible.language)
        assertEquals(1, module.bible.verseCount)
        assertTrue(module.spbText.contains("Бо так полюбив Бог світ"))
    }

    @Test
    fun `an eBible zip finds its USFX after other entries`() {
        val names = """<BookNames><book code="JHN" short="John (WEB)"/></BookNames>""".encodeToByteArray()
        val zip = StoredZip.write(listOf("BookNames.xml" to names, "engwebp_usfx.xml" to usfx))

        val module = offline().convert(web.copy(copyright = "Public Domain"), zip) {}

        assertEquals("John (WEB)", module.bible.books.single().name)
        assertEquals("Public Domain", module.license)
    }

    @Test
    fun `a BookNames file that fails its checksum costs the names and not the Bible`() {
        val names = """<BookNames><book code="JHN" short="John (WEB)"/></BookNames>""".encodeToByteArray()
        val zip = damaged(StoredZip.write(listOf("engwebp_usfx.xml" to usfx, "BookNames.xml" to names)), names)

        val module = offline().convert(web, zip) {}

        assertEquals("John", module.bible.books.single().name)
    }

    @Test
    fun `a Bible entry that fails its checksum is a corrupt archive`() {
        val zip = damaged(StoredZip.write(listOf("engwebp_usfx.xml" to usfx)), usfx)

        val failure = assertFailsWith<InstallException> { offline().convert(web, zip) {} }

        assertEquals(InstallFailure.CORRUPT, failure.failure)
        assertTrue(failure.message.orEmpty().contains("checksum"), failure.message)
    }

    @Test
    fun `a Holy Bible XML file is read without unzipping and keeps the file's own rights when none are listed`() {
        val xml = """
            <bible translation="Luther 1912" status="Public Domain">
              <testament name="Old"><book number="1"><chapter number="1">
                <verse number="1">Am Anfang schuf Gott Himmel und Erde.</verse>
              </chapter></book></testament>
            </bible>
        """.trimIndent().encodeToByteArray()
        val luther = CatalogBible(
            source = BibleSource.BEBLIA,
            downloadKey = "c0ffee/GermanLutherBible.xml",
            language = "DEU",
            identifier = "LUTH1912",
            displayName = "Luther 1912",
            fileStem = "DEU_LUTH1912",
        )

        val module = offline().convert(luther, xml) {}

        assertEquals("Luther 1912", module.bible.name)
        assertEquals(module.bible.rights, module.license)
    }

    // ── readBible ────────────────────────────────────────────────────────────

    @Test
    fun `XML that is not well formed is refused as not a Bible`() {
        val failure = assertFailsWith<InstallException> {
            readBible("<XMLBIBLE><BIBLEBOOK bnumber=\"1\"><CHAPTER".encodeToByteArray(), ImportHints())
        }

        assertEquals(InstallFailure.NOT_A_BIBLE, failure.failure)
    }

    @Test
    fun `an install exception carries its failure and no cause unless given one`() {
        val plain = InstallException(InstallFailure.STORAGE, "full")
        val caused = InstallException(InstallFailure.UNKNOWN, "odd", IllegalStateException("root"))

        assertNull(plain.cause)
        assertEquals(InstallFailure.STORAGE, plain.failure)
        assertEquals("root", caused.cause?.message)
    }
}
