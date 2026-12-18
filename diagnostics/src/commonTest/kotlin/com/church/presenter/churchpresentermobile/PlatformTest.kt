package com.church.presenter.churchpresentermobile

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * The platform basics, as the shared code relies on them on every target.
 *
 * What matters is the contract, not the value: an id the desktop can tell apart from every other
 * phone's, an OS tag analytics can group by, a device name that may be blank but is never a crash.
 */
class PlatformTest {

    @Test
    fun `a generated id has the standard UUID shape`() {
        val uuid = generateUUID()

        assertTrue(UUID_SHAPE.matches(uuid), "not a UUID: $uuid")
    }

    @Test
    fun `two generated ids differ`() {
        // The id names a phone to the desktop: two the same would merge two clients.
        assertNotEquals(generateUUID(), generateUUID())
    }

    @Test
    fun `the OS tag is one analytics knows`() {
        assertTrue(getPlatform().os in setOf("android", "ios", "web", "jvm"), getPlatform().os)
    }

    @Test
    fun `the platform has a name`() {
        assertTrue(getPlatform().name.isNotBlank())
    }

    @Test
    fun `asking for the device name never throws`() {
        // Blank is a legitimate answer; the caller then sends no name.
        deviceName()
    }

    @Test
    fun `a store link, where there is one, is a web address`() {
        val url = storeReviewUrl ?: return
        assertEquals("https", url.substringBefore("://"))
    }

    private companion object {
        val UUID_SHAPE = Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")
    }
}
