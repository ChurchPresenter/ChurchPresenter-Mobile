package com.church.presenter.churchpresentermobile.model

import com.church.presenter.churchpresentermobile.present.DEFAULT_SLIDESHOW_SECONDS
import com.church.presenter.churchpresentermobile.present.SLIDESHOW_SECONDS
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.tv.SourceKind
import com.church.presenter.churchpresentermobile.tv.TvSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The operator's smaller choices: what a fresh install starts with, and that each one is still
 * there after the app is closed and opened again — modelled as a second [AppSettings] over the
 * same storage, which is all a restart is to these properties.
 */
class AppSettingsPreferencesTest {

    private val storage = InMemorySettingsStorage()
    private val settings = AppSettings(storage)

    /** The same device after a restart. */
    private fun reopened() = AppSettings(storage)

    // ── A fresh install ──────────────────────────────────────────────────

    @Test
    fun `a fresh install starts with empty documents and nothing seen`() {
        assertEquals("{}", settings.slideThemeJson)
        assertEquals("{}", settings.calendarSyncJson)
        assertEquals("[]", settings.savedThemesJson)
        assertEquals(emptySet(), settings.seenNewBadges)
        assertEquals("", settings.relayClientKey)
        assertEquals(0L, settings.relayClientKeyFetchedAt)
        assertEquals("", settings.displayName)
        assertEquals("", settings.customDeviceName)
    }

    @Test
    fun `a fresh install has asked for no review and counted no projections`() {
        assertEquals(0, settings.reviewProjectionCount)
        assertEquals(0, settings.reviewPromptsShown)
    }

    @Test
    fun `a fresh install plays slideshows at the default pace at full volume in order`() {
        assertEquals(DEFAULT_SLIDESHOW_SECONDS, settings.slideshowSeconds)
        assertFalse(settings.slideshowShuffle)
        assertEquals(100, settings.musicVolume)
    }

    @Test
    fun `the default slideshow pace is one of those on offer`() {
        assertTrue(DEFAULT_SLIDESHOW_SECONDS in SLIDESHOW_SECONDS)
    }

    @Test
    fun `a fresh install shows the live bar open and the TV neither on signage nor starting on boot`() {
        assertFalse(settings.liveBarCollapsed)
        assertFalse(settings.tvSignageOn)
        assertFalse(settings.tvStartOnBoot)
        assertNull(settings.tvLastSource)
    }

    // ── What survives a restart ──────────────────────────────────────────

    @Test
    fun `documents the app saves are read back as written`() {
        settings.slideThemeJson = """{"font":"serif"}"""
        settings.calendarSyncJson = """{"enrolled":true}"""
        settings.savedThemesJson = """[{"name":"Easter"}]"""

        val after = reopened()

        assertEquals("""{"font":"serif"}""", after.slideThemeJson)
        assertEquals("""{"enrolled":true}""", after.calendarSyncJson)
        assertEquals("""[{"name":"Easter"}]""", after.savedThemesJson)
    }

    @Test
    fun `the relay key and when it was fetched survive a restart`() {
        settings.relayClientKey = "k-123"
        settings.relayClientKeyFetchedAt = 1_766_000_000_000L

        val after = reopened()

        assertEquals("k-123", after.relayClientKey)
        assertEquals(1_766_000_000_000L, after.relayClientKeyFetchedAt)
    }

    @Test
    fun `an unreadable fetch time reads as never fetched`() {
        // The time is kept as text; anything that is not a number means fetch again.
        val garbled = AppSettings(InMemorySettingsStorage(initialStrings = mapOf("relay_client_key_at" to "soon")))

        assertEquals(0L, garbled.relayClientKeyFetchedAt)
    }

    @Test
    fun `names typed by the operator survive a restart`() {
        settings.displayName = "Pastor Sam"
        settings.customDeviceName = "Front row iPad"

        val after = reopened()

        assertEquals("Pastor Sam", after.displayName)
        assertEquals("Front row iPad", after.customDeviceName)
    }

    @Test
    fun `review counters keep counting across restarts`() {
        settings.reviewProjectionCount = 12
        settings.reviewPromptsShown = 1

        val after = reopened()

        assertEquals(12, after.reviewProjectionCount)
        assertEquals(1, after.reviewPromptsShown)
    }

    @Test
    fun `slideshow and music choices survive a restart`() {
        settings.slideshowSeconds = 30
        settings.slideshowShuffle = true
        settings.musicVolume = 40

        val after = reopened()

        assertEquals(30, after.slideshowSeconds)
        assertTrue(after.slideshowShuffle)
        assertEquals(40, after.musicVolume)
    }

    @Test
    fun `switches turned on can be turned off again`() {
        settings.liveBarCollapsed = true
        settings.tvSignageOn = true
        settings.tvStartOnBoot = true
        assertTrue(reopened().liveBarCollapsed)
        assertTrue(reopened().tvSignageOn)
        assertTrue(reopened().tvStartOnBoot)

        settings.liveBarCollapsed = false
        settings.tvSignageOn = false
        settings.tvStartOnBoot = false

        val after = reopened()
        assertFalse(after.liveBarCollapsed)
        assertFalse(after.tvSignageOn)
        assertFalse(after.tvStartOnBoot)
    }

    // ── New-feature badges ───────────────────────────────────────────────

    @Test
    fun `seen badges are remembered as a set`() {
        settings.seenNewBadges = setOf("canvas", "calendar")

        assertEquals(setOf("calendar", "canvas"), reopened().seenNewBadges)
    }

    @Test
    fun `stray separators in the stored badges are not read as a badge`() {
        val stored = AppSettings(InMemorySettingsStorage(initialStrings = mapOf("seen_new_badges" to ",canvas,, ,")))

        assertEquals(setOf("canvas"), stored.seenNewBadges)
    }

    @Test
    fun `forgetting every badge leaves none`() {
        settings.seenNewBadges = setOf("canvas")
        settings.seenNewBadges = emptySet()

        assertEquals(emptySet(), reopened().seenNewBadges)
    }

    // ── The TV after a power cut ─────────────────────────────────────────

    private val phone = TvSource(name = "Sam's phone", host = "10.0.0.5", port = 8766)
    private val desktop = TvSource(
        name = "Sanctuary",
        host = "10.0.0.2",
        port = 8765,
        kind = SourceKind.DESKTOP,
        output = 2,
        apiKey = "secret",
    )

    @Test
    fun `the last source a TV showed survives a restart with every field`() {
        settings.tvLastSource = desktop

        assertEquals(desktop, reopened().tvLastSource)
    }

    @Test
    fun `clearing the last source forgets it`() {
        settings.tvLastSource = phone
        settings.tvLastSource = null

        assertNull(reopened().tvLastSource)
    }

    @Test
    fun `a stored source that does not read back is no source rather than a crash`() {
        val corrupt = AppSettings(InMemorySettingsStorage(initialStrings = mapOf("tv_last_source" to "{not json")))

        assertNull(corrupt.tvLastSource)
    }

    @Test
    fun `a TV not set to start on boot never resumes`() {
        settings.tvSignageOn = true
        settings.tvLastSource = phone

        assertFalse(settings.tvResumesOnBoot)
    }

    @Test
    fun `a TV set to start on boot with nothing to show does not resume`() {
        settings.tvStartOnBoot = true

        assertFalse(settings.tvResumesOnBoot)
    }

    @Test
    fun `a TV set to start on boot resumes signage`() {
        settings.tvStartOnBoot = true
        settings.tvSignageOn = true

        assertTrue(settings.tvResumesOnBoot)
    }

    @Test
    fun `a TV set to start on boot resumes the source it last showed`() {
        settings.tvStartOnBoot = true
        settings.tvLastSource = desktop

        assertTrue(settings.tvResumesOnBoot)
    }
}
