package com.church.presenter.churchpresentermobile.bibleimport

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The known broken verses corrected at conversion, and only those. */
class VersePatchesTest {

    private val truncated = "Сына [одной] женщины из дочерей Дановых, — а отец его Тирянин, — умеющего госпо"

    @Test
    fun `a verse with no patch is left alone`() {
        assertEquals("In the beginning", VersePatches.apply("In the beginning", "ENG", 1, 1, 1))
    }

    @Test
    fun `the truncated Russian verse is completed`() {
        val fixed = VersePatches.apply(truncated, "rus", 14, 2, 14)
        assertTrue(fixed.endsWith("отца твоего."), fixed)
    }

    @Test
    fun `the Russian patch does not touch another language`() {
        assertEquals(truncated, VersePatches.apply(truncated, "UKR", 14, 2, 14))
        assertEquals(truncated, VersePatches.apply(truncated, null, 14, 2, 14))
    }

    @Test
    fun `a verse too short to be the truncated one is left alone`() {
        assertEquals("Сына", VersePatches.apply("Сына", "RUS", 14, 2, 14))
    }

    @Test
    fun `the psalm is corrected only when it reads exactly the known mistake`() {
        val wrong = "Смиренных возвышает Господь, а нечестивых унижает до землю."
        assertEquals(
            "Смиренных возвышает Господь, а нечестивых унижает до земли.",
            VersePatches.apply(wrong, "RUS", 19, 146, 6),
        )
        assertEquals("Другой текст", VersePatches.apply("Другой текст", "RUS", 19, 146, 6))
    }
}
