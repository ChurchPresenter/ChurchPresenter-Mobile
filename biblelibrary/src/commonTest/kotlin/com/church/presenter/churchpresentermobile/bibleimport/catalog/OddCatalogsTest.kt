package com.church.presenter.churchpresentermobile.bibleimport.catalog

import com.church.presenter.churchpresentermobile.viewmodel.installFraction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Catalogues as they really arrive: rows that may not be taken, stray files, and other systems' line endings. */
class OddCatalogsTest {

    private val header = "languageCode,translationId,languageNameInEnglish,Redistributable,downloadable,shortTitle"

    @Test
    fun `only a Bible that may be shared and can be downloaded is offered`() {
        val rows = EBibleCatalog.parse(
            """
            |$header
            |eng,both,English,True,True,Both
            |eng,unshared,English,False,True,Not to be shared
            |eng,undownloadable,English,True,False,Not to be downloaded
            """.trimMargin(),
        )

        assertEquals(listOf("both"), rows.map { it.identifier })
    }

    @Test
    fun `a catalogue that names its Bibles but not their languages lists nothing`() {
        assertTrue(EBibleCatalog.parse("translationId,shortTitle\nengkjv,King James Version").isEmpty())
    }

    @Test
    fun `rows end the same way whichever system wrote the file`() {
        val expected = listOf(listOf("a", "b"), listOf("c", "d"))

        listOf("\n", "\r\n", "\r").forEach { end ->
            assertEquals(expected, Csv.parse("a,b${end}c,d"))
            assertEquals(expected, Csv.parse("a,b${end}c,d$end"))
        }
    }

    @Test
    fun `a quoted field keeps its line breaks and its quotes`() {
        assertEquals(
            listOf(listOf("one\r\ntwo", "say \"amen\"", "")),
            Csv.parse("\"one\r\ntwo\",\"say \"\"amen\"\"\",\"\""),
        )
        assertEquals(listOf(listOf("left open")), Csv.parse("\"left open"))
    }

    @Test
    fun `only zips inside a language's own folder of the Zefania archive are Bibles`() {
        val bibles = "zefania-sharp-sourceforge-backup/Bibles"
        fun file(path: String, type: String = "blob") = """{"path":"$path","type":"$type","sha":"s","size":1}"""
        val tree = listOf(
            file("$bibles/ENG/kjv/KJV.zip"),
            file("$bibles/ENG/folder.zip", type = "tree"),
            file("elsewhere/ENG/kjv/OTHER.zip"),
            file("$bibles//nowhere/NONE.zip"),
            file("$bibles/ENG/kjv/readme.txt"),
        ).joinToString(",", prefix = """{"tree":[""", postfix = "]}")

        val rows = assertNotNull(ZefaniaCatalog.parse(tree, emptyMap()))

        assertEquals(listOf("$bibles/ENG/kjv/KJV.zip"), rows.map { it.downloadKey })
    }

    @Test
    fun `a language the shared table leaves blank takes the manifest's own name`() {
        val manifest = """{"commit":"c","bibles":[{"file":"X.xml","title":"X","lang":"deu","langName":" German "}]}"""
        fun named(names: Map<String, LanguageNaming>) =
            assertNotNull(BebliaCatalog.parse(manifest, names)).single().languageName

        assertEquals("German", named(mapOf("DEU" to LanguageNaming("", ""))))
        assertEquals("Deutsch", named(mapOf("DEU" to LanguageNaming("Deutsch", ""))))
    }

    @Test
    fun `only an answer in the two hundreds is a success`() {
        fun succeeds(status: Int) = WebResponse(status, emptyMap(), ByteArray(0)).isSuccess

        assertTrue(succeeds(200) && succeeds(299))
        assertFalse(succeeds(199) || succeeds(300) || succeeds(404))
    }

    @Test
    fun `a download whose size is unknown does not move the bar until it is converting`() {
        val bible = CatalogBible(
            source = BibleSource.EBIBLE,
            downloadKey = "engwebp",
            language = "ENG",
            identifier = "engwebp",
            displayName = "World English Bible",
            fileStem = "ENG_WEBP",
        )
        fun fraction(progress: InstallProgress) = installFraction(InstallState.Running(bible, progress))

        listOf(null, 0L).forEach { total ->
            assertEquals(0f, fraction(InstallProgress(downloadedBytes = 500, totalBytes = total)))
        }
        assertEquals(0.25f, fraction(InstallProgress(downloadedBytes = 500, totalBytes = 1_000)))
        assertEquals(0.5f, fraction(InstallProgress(downloadedBytes = 500, downloadMs = 10)))
    }
}
