package com.church.presenter.churchpresentermobile.ui

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

/** What a picker hands back: a photo read on demand, and a picked document. */
class PickedFilesTest {

    @Test
    fun `a photo is not read until asked — and is read again each time`() = runTest {
        var reads = 0
        val photo = PickedPhoto("IMG_0042.jpg") {
            reads++
            byteArrayOf(7)
        }

        assertEquals(0, reads, "picking alone must not load the bytes")
        assertContentEquals(byteArrayOf(7), photo.readBytes())
        assertContentEquals(byteArrayOf(7), photo.readBytes())
        assertEquals(2, reads, "nothing is held on to between reads")
        assertEquals("IMG_0042.jpg", photo.fileName)
    }

    @Test
    fun `a photo that can no longer be read answers null`() = runTest {
        assertNull(PickedPhoto("gone.jpg") { null }.readBytes())
    }

    @Test
    fun `a photo already in memory hands back its bytes`() = runTest {
        val bytes = byteArrayOf(1, 2, 3)
        val photo = PickedPhoto(bytes, "inline.png")

        assertContentEquals(bytes, photo.readBytes())
        assertEquals("inline.png", photo.fileName)
    }

    @Test
    fun `two text files are equal when their text and name are`() {
        val file = PickedTextFile(text = "{}", fileName = "Sunday.cpset")

        assertEquals(PickedTextFile("{}", "Sunday.cpset"), file)
        assertEquals(PickedTextFile("{}", "Sunday.cpset").hashCode(), file.hashCode())
        assertNotEquals(file, file.copy(fileName = "Monday.cpset"))
        assertEquals("{}", file.text)
        assertEquals("Sunday.cpset", file.fileName)
        assertEquals("Sunday.cpset", file.component2())
        assertEquals("{}", file.component1())
        assertEquals("PickedTextFile(text={}, fileName=Sunday.cpset)", file.toString())
    }

    @Test
    fun `a binary file keeps the bytes and name it was given`() {
        val bytes = byteArrayOf(0x3C, 0x3F)
        val file = PickedBinaryFile(bytes, "bible.xml")

        assertContentEquals(bytes, file.bytes)
        assertEquals("bible.xml", file.fileName)
    }
}
