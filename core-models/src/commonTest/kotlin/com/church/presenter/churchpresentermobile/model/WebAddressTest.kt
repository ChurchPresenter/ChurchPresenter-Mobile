package com.church.presenter.churchpresentermobile.model

import kotlin.test.Test
import kotlin.test.assertEquals

/** Tests turning what the operator typed into an address, and an address into the name shown for it. */
class WebAddressTest {

    @Test
    fun normalizeAddsHttpsWhenSchemeMissing() {
        assertEquals("https://example.com", normalizeUrl("example.com"))
        assertEquals("https://example.com", normalizeUrl("  example.com  "))
    }

    @Test
    fun normalizeKeepsExistingScheme() {
        assertEquals("http://x.local", normalizeUrl("http://x.local"))
        assertEquals("https://x.local", normalizeUrl("https://x.local"))
    }

    @Test
    fun normalizeEmptyStaysEmpty() {
        assertEquals("", normalizeUrl(""))
        assertEquals("", normalizeUrl("   "))
    }

    @Test
    fun domainStripsSchemePathAndWww() {
        assertEquals("grace.org", domainOf("https://www.grace.org/notes/1"))
        assertEquals("grace.org", domainOf("grace.org"))
        assertEquals("grace.org", domainOf("http://grace.org"))
    }

    @Test
    fun domainRetainsPortSegment() {
        assertEquals("host:8080", domainOf("http://host:8080/a"))
    }
}
