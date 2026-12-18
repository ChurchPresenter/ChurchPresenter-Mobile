package com.church.presenter.churchpresentermobile.bibleimport

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * How an installed Bible is named. The names must match the desktop's, so a translation installed
 * on both is recognised as the same one.
 */
class BibleNamingTest {

    @Test
    fun `a language and identifier become LANG_ID`() {
        assertEquals("ENG_ACV", BibleNaming.fileStem("eng", "acv"))
    }

    @Test
    fun `an identifier equal to the language is not said twice`() {
        assertEquals("SWA", BibleNaming.fileStem("SWA", "SWA"))
    }

    @Test
    fun `an identifier that starts with the language drops that prefix`() {
        assertEquals("AFR_3353", BibleNaming.fileStem("AFR", "AFR3353"))
    }

    @Test
    fun `no identifier leaves just the language`() {
        assertEquals("ENG", BibleNaming.fileStem("ENG", null))
        assertEquals("ENG", BibleNaming.fileStem("ENG", "  "))
    }

    @Test
    fun `no usable language is named as unknown`() {
        assertEquals("UND_KJV", BibleNaming.fileStem(null, "KJV"))
        assertEquals("UND", BibleNaming.fileStem("--", null))
        assertEquals("UND_X", BibleNaming.fileStem("", "x"))
    }

    @Test
    fun `accented letters fold to their base letter rather than vanish`() {
        assertEquals("CZE_CSP", BibleNaming.fileStem("CZE", "ČSP"))
        assertEquals("NBSOE", BibleNaming.slug("Nb-Sø é"))
    }

    @Test
    fun `a slug keeps only letters and digits`() {
        assertEquals("KJV1611", BibleNaming.slug("kjv 1611!"))
        assertEquals("", BibleNaming.slug(null))
    }

    @Test
    fun `a typed stem keeps the underscores and hyphens the operator used`() {
        assertEquals("UKR_OGI-2", BibleNaming.typedStem("ukr_ogi-2"))
        assertEquals("ELLA", BibleNaming.typedStem("Éllà?"))
        assertEquals("UKR_OGI", BibleNaming.typedStem("ukr_ogi/.."))
    }

    @Test
    fun `a taken stem gets the next free number`() {
        assertEquals("ENG_KJV", BibleNaming.deduplicate("ENG_KJV", setOf("ENG_ACV")))
        assertEquals("ENG_KJV_2", BibleNaming.deduplicate("ENG_KJV", setOf("ENG_KJV")))
        assertEquals("ENG_KJV_3", BibleNaming.deduplicate("ENG_KJV", setOf("ENG_KJV", "ENG_KJV_2")))
    }

    @Test
    fun `the abbreviation is each word's initial`() {
        assertEquals("KJV", BibleNaming.abbreviation("King  James Version"))
    }
}
