package com.church.presenter.churchpresentermobile.bibleimport.catalog

import kotlin.test.Test
import kotlin.test.assertEquals

/** How a translation is described from the little its catalogue says about it. */
class CatalogBibleTest {

    private fun bible(name: String, ot: Int = 0, nt: Int = 0) = CatalogBible(
        source = BibleSource.ZEFANIA,
        downloadKey = "key",
        language = "ENG",
        identifier = "id",
        displayName = name,
        otBookCount = ot,
        ntBookCount = nt,
        fileStem = "stem",
    )

    @Test
    fun withoutBookCountsTheNameSaysWhichTestament() {
        assertEquals(Testament.NEW, bible("Tyndale NT").testament)
        assertEquals(Testament.OLD, bible("Leeser OT").testament)
        assertEquals(Testament.FULL, bible("Geneva OT NT").testament)
        assertEquals(Testament.FULL, bible("World English Bible").testament)
    }

    @Test
    fun aTestamentInsideAnotherWordIsNotOne() {
        assertEquals(Testament.FULL, bible("SCOTS GIANT").testament)
    }

    @Test
    fun bookCountsWinOverTheName() {
        assertEquals(Testament.OLD, bible("Misnamed NT", ot = 39).testament)
        assertEquals(Testament.NEW, bible("Misnamed OT", nt = 27).testament)
        assertEquals(Testament.FULL, bible("Misnamed NT", ot = 39, nt = 27).testament)
    }

    @Test
    fun aLanguageCodeIsNamedWhateverItsSpacingOrCase() {
        assertEquals("Hindi", BibleLanguageNames.nameOf(" hin "))
    }

    @Test
    fun aCodeNothingKnowsIsShownAsItIs() {
        assertEquals("QQQ", BibleLanguageNames.nameOf("qqq"))
        assertEquals("", BibleLanguageNames.nameOf(null))
    }
}
