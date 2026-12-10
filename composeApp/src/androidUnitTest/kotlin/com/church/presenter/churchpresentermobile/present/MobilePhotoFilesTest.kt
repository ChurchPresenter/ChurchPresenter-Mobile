package com.church.presenter.churchpresentermobile.present

import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertNull

/** Photos as real files, in a folder that does not exist until the first is saved. */
class MobilePhotoFilesTest {

    private val root: File = Files.createTempDirectory("photos").toFile()
    private val photos = MobilePhotoFiles(File(root, "slideshow").absolutePath)

    @AfterTest
    fun remove() {
        root.deleteRecursively()
    }

    @Test
    fun aSavedPhotoIsReadBackUntilDeleted() {
        assertNull(photos.read("a"))

        photos.write("a", byteArrayOf(1, 2, 3))
        assertContentEquals(byteArrayOf(1, 2, 3), photos.read("a"))

        photos.delete("a")
        photos.delete("a")
        assertNull(photos.read("a"))
    }

    @Test
    fun aFolderThatCannotBeWrittenIsReportedNotThrown() {
        val blocked = File(root, "file").apply { writeText("x") }
        val stuck = MobilePhotoFiles(blocked.absolutePath)

        stuck.write("a", byteArrayOf(1))
        stuck.delete("a")

        assertNull(stuck.read("a"))
        assertNull(MobilePhotoFiles(root.absolutePath).read(""))
    }
}
