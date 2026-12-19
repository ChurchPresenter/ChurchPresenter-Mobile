package com.church.presenter.churchpresentermobile.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/** A picked file is its name and its bytes: the same file picked twice must not look like a new one. */
class PickedFileTest {

    private val deck = PickedFile(byteArrayOf(1, 2, 3), "Sunday.pptx")

    @Test
    fun theSameFilePickedAgainIsEqual() {
        val again = PickedFile(byteArrayOf(1, 2, 3), "Sunday.pptx")

        assertEquals(deck, again)
        assertEquals(deck.hashCode(), again.hashCode())
    }

    @Test
    fun anEditedOrRenamedFileIsAnotherFile() {
        assertNotEquals(deck, PickedFile(byteArrayOf(1, 2, 4), "Sunday.pptx"))
        assertNotEquals(deck, PickedFile(byteArrayOf(1, 2, 3), "Monday.pptx"))
        assertNotEquals<Any>(deck, "Sunday.pptx")
    }

    @Test
    fun aFileIsEqualToItself() {
        assertEquals(deck, deck)
    }
}
