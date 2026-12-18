package com.church.presenter.churchpresentermobile.model

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Tests the H/G prefix + numeric-value logic on [StrongsEntry]. */
class StrongsEntryTest {

    private fun entry(number: String) = StrongsEntry(number = number, word = "w")

    @Test
    fun hebrewIsDetectedByHPrefix() {
        val e = entry("H430")
        assertTrue(e.isHebrew)
        assertFalse(e.isGreek)
        assertEquals(430, e.numericValue)
    }

    @Test
    fun greekIsDetectedByGPrefix() {
        val e = entry("G26")
        assertTrue(e.isGreek)
        assertFalse(e.isHebrew)
        assertEquals(26, e.numericValue)
    }

    @Test
    fun unknownPrefixIsNeitherButStillParsesNumber() {
        val e = entry("X1")
        assertFalse(e.isHebrew)
        assertFalse(e.isGreek)
        assertEquals(1, e.numericValue)
    }

    @Test
    fun malformedNumberYieldsZero() {
        assertEquals(0, entry("H").numericValue)
        assertEquals(0, entry("Habc").numericValue)
    }

    @Test
    fun anEntryFromTheDesktopDecodesEveryFieldTheSheetShows() {
        val body = """
            {"number":"H430","word":"אֱלֹהִים","transliteration":"ʼĕlôhîym","pronunciation":"el-o-heem'",
             "definition":"plural of H433; gods","kjvUsage":"God, god","occurrences":2606,"root":"H433"}
        """.trimIndent()

        val e = Json { ignoreUnknownKeys = true }.decodeFromString<StrongsEntry>(body)

        assertEquals("H430", e.number)
        assertEquals("אֱלֹהִים", e.word)
        assertEquals("ʼĕlôhîym", e.transliteration)
        assertEquals("el-o-heem'", e.pronunciation)
        assertEquals("plural of H433; gods", e.definition)
        assertEquals("God, god", e.kjvUsage)
        assertEquals(2606, e.occurrences)
        assertEquals("H433", e.root)
    }

    @Test
    fun aSearchResultWithOnlyNumberAndWordLeavesTheRestBlank() {
        val e = Json.decodeFromString<StrongsEntry>("""{"number":"G26","word":"ἀγάπη"}""")

        assertEquals("", e.definition)
        assertEquals("", e.kjvUsage)
        assertEquals(0, e.occurrences)
        assertEquals(entry("G26").copy(word = "ἀγάπη"), e)
    }

    @Test
    fun aVersesListBuiltWithDefaultsIsEmptyAndAVerseWithoutTextIsBlank() {
        val response = DictionaryVersesResponse(number = "H9999")
        val verse = DictionaryVerse(bookName = "John", chapter = 3, verse = 16, reference = "John 3:16")

        assertEquals(0, response.total)
        assertTrue(response.verses.isEmpty())
        assertEquals("", verse.text)
        assertEquals(response, Json.decodeFromString<DictionaryVersesResponse>("""{"number":"H9999"}"""))
    }
}
