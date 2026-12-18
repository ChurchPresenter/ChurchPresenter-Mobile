package com.church.presenter.churchpresentermobile.library

import com.church.presenter.churchpresentermobile.testutil.InMemoryFileStorage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The library of translations when storage is blank, refuses a write, or cannot be listed. */
class LocalBibleRepositoryBranchesTest {

    private fun module(title: String) = """
        ##Title: $title
        1 Genesis 50
        -----
        B001C001V001 1 1 1 In the beginning God created the heavens and the earth.
    """.trimIndent()

    @Test
    fun `a blank index file loads as an empty library`() {
        val repository = LocalBibleRepository(InMemoryFileStorage(mapOf(BIBLE_INDEX_FILE to "  ")))

        assertTrue(repository.load().isEmpty)
    }

    @Test
    fun `a file name is reduced to letters digits dashes and underscores for its id`() {
        val repository = LocalBibleRepository(InMemoryFileStorage())

        val installed = assertNotNull(repository.install("en KJV-1611 (rev).spb", module("King James Version")))

        assertEquals("en_KJV-1611__rev_", installed.id)
        assertEquals("en KJV-1611 (rev).spb", installed.fileName)
    }

    @Test
    fun `removing a translation that is not active keeps the active one`() {
        val repository = LocalBibleRepository(InMemoryFileStorage())
        val first = assertNotNull(repository.install("en_KJV.spb", module("King James Version")))
        val second = assertNotNull(repository.install("en_WEB.spb", module("World English Bible")))

        repository.remove(second.id)

        assertEquals(first.id, repository.index.value.active?.id)
        assertEquals(listOf(first.id), repository.index.value.bibles.map { it.id })
    }

    @Test
    fun `choosing a translation that is not installed changes nothing`() {
        val repository = LocalBibleRepository(InMemoryFileStorage())
        val kjv = assertNotNull(repository.install("en_KJV.spb", module("King James Version")))

        repository.setActive("missing")

        assertEquals(kjv.id, repository.index.value.active?.id)
    }

    @Test
    fun `clearing a store that cannot be listed still deletes every indexed module`() {
        val inner = InMemoryFileStorage()
        val unlistable = object : FileStore by inner {
            override fun list(): List<String> = error("listing denied")
        }
        val repository = LocalBibleRepository(unlistable)
        val kjv = assertNotNull(repository.install("en_KJV.spb", module("King James Version")))

        repository.clearAll()

        assertNull(inner.read("${BIBLE_FILE_PREFIX}${kjv.id}.spb"))
        assertTrue(repository.index.value.isEmpty)
    }

    @Test
    fun `clearing sweeps a module the index lost track of`() {
        val storage = InMemoryFileStorage(mapOf("${BIBLE_FILE_PREFIX}orphan.spb" to module("Orphan")))
        val repository = LocalBibleRepository(storage)

        repository.clearAll()

        assertNull(storage.read("${BIBLE_FILE_PREFIX}orphan.spb"))
        assertEquals(listOf(BIBLE_INDEX_FILE), storage.list(), "only the emptied index is left")
    }

    @Test
    fun `an index that cannot be written still updates the library in memory`() {
        val inner = InMemoryFileStorage()
        val indexReadOnly = object : FileStore by inner {
            override fun write(name: String, text: String) {
                if (name == BIBLE_INDEX_FILE) error("disk full")
                inner.write(name, text)
            }
        }
        val repository = LocalBibleRepository(indexReadOnly)

        val kjv = assertNotNull(repository.install("en_KJV.spb", module("King James Version")))

        assertEquals(kjv.id, repository.index.value.active?.id)
        assertNull(inner.read(BIBLE_INDEX_FILE))
        val verse = repository.openActive()?.chapter(1, 1)?.single()
        assertEquals("In the beginning God created the heavens and the earth.", verse?.text)
    }
}
