package com.church.presenter.churchpresentermobile.library

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The JVM's [createFileStore]: the in-memory store the test host uses, held to the [FileStore]
 * contract. Android's real files are covered by `AndroidFileStoreTest`. Each test makes its own
 * store, so nothing carries between them.
 */
class InMemoryFileStoreTest {

    @Test
    fun `what is written is what is read back`() {
        val store = createFileStore()
        store.write("songs.json", "[1,2,3]")
        assertEquals("[1,2,3]", store.read("songs.json"))
    }

    @Test
    fun `a file never written reads as null and has no size`() {
        val store = createFileStore()
        assertNull(store.read("missing.json"))
        assertEquals(0L, store.sizeBytes("missing.json"))
    }

    @Test
    fun `a second write replaces the first`() {
        val store = createFileStore()
        store.write("a.json", "old")
        store.write("a.json", "new")
        assertEquals("new", store.read("a.json"))
    }

    @Test
    fun `list names every file written and nothing deleted`() {
        val store = createFileStore()
        store.write("a.json", "1")
        store.write("b.json", "2")
        store.delete("a.json")
        assertEquals(listOf("b.json"), store.list())
        assertNull(store.read("a.json"))
    }

    @Test
    fun `size is the length of what was written`() {
        val store = createFileStore()
        store.write("a.json", "12345")
        assertEquals(5L, store.sizeBytes("a.json"))
    }
}
