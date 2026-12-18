package com.church.presenter.churchpresentermobile.bibleimport

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Which languages a Bible is laid out right to left in. */
class RightToLeftTest {

    @Test
    fun `Hebrew Arabic and Farsi read right to left whatever the case or spacing`() {
        assertTrue(BookNames.isRightToLeft("HEB"))
        assertTrue(BookNames.isRightToLeft(" ara "))
        assertTrue(BookNames.isRightToLeft("fas"))
    }

    @Test
    fun `English and an unknown language read left to right`() {
        assertFalse(BookNames.isRightToLeft("ENG"))
        assertFalse(BookNames.isRightToLeft(null))
        assertFalse(BookNames.isRightToLeft(""))
    }
}
