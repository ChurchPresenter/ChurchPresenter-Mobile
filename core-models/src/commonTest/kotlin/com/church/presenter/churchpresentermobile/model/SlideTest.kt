package com.church.presenter.churchpresentermobile.model

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SlideTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    // ── Slide ────────────────────────────────────────────────────────────

    @Test
    fun `default slide is blank and hidden`() {
        val slide = Slide()
        assertEquals(SlideKind.BLANK, slide.kind)
        assertEquals("", slide.body)
        assertNull(slide.reference)
        assertEquals(SlideTextSize.MEDIUM, slide.textSize)
        assertEquals(SlideBackdrop.GRADIENT, slide.backdrop)
        assertTrue(slide.isLive)
        assertFalse(slide.isBlank)
    }

    @Test
    fun `isHidden is true when blanked`() {
        assertTrue(Slide(body = "text", isBlank = true).isHidden)
    }

    @Test
    fun `isHidden is true when not live`() {
        assertTrue(Slide(body = "text", isLive = false).isHidden)
    }

    @Test
    fun `isHidden is false when live and not blanked`() {
        assertFalse(Slide(body = "text").isHidden)
    }

    @Test
    fun `Slide BLANK constant is blanked`() {
        assertTrue(Slide.BLANK.isBlank)
        assertTrue(Slide.BLANK.isHidden)
        assertEquals(SlideKind.BLANK, Slide.BLANK.kind)
    }

    @Test
    fun `slide survives a JSON round trip`() {
        val original = Slide(
            kind = SlideKind.BIBLE,
            body = "For God so loved the world,\nthat he gave his only begotten Son",
            reference = "JOHN 3:16",
            footer = "KJV",
            textSize = SlideTextSize.LARGE,
            backdrop = SlideBackdrop.IMAGE,
            backdropUrl = "http://192.168.1.44:8766/assets/bg.jpg",
            isBlank = true,
            isLive = false,
            theme = SlideTheme(font = SlideFont.SANS, brandLine = "Grace Community Church"),
            sourceId = "John:3:16",
            index = 2,
            total = 4,
        )
        assertEquals(original, json.decodeFromString<Slide>(json.encodeToString(original)))
    }

    @Test
    fun `newlines in the body are preserved across serialization`() {
        val slide = Slide(body = "line one\nline two\n\nline four")
        val decoded = json.decodeFromString<Slide>(json.encodeToString(slide))
        assertEquals(4, decoded.body.split("\n").size)
        assertEquals(slide.body, decoded.body)
    }

    @Test
    fun `unknown fields from a newer sender are ignored`() {
        val decoded = json.decodeFromString<Slide>(
            """{"kind":"SONG","body":"Amazing grace","transition":"crossfade","opacity":0.5}""",
        )
        assertEquals(SlideKind.SONG, decoded.kind)
        assertEquals("Amazing grace", decoded.body)
    }

    @Test
    fun `missing fields fall back to defaults`() {
        val decoded = json.decodeFromString<Slide>("""{"body":"just a body"}""")
        assertEquals("just a body", decoded.body)
        assertEquals(SlideKind.BLANK, decoded.kind)
        assertEquals(SlideTheme(), decoded.theme)
    }

    // ── SlideDeck ────────────────────────────────────────────────────────

    @Test
    fun `empty deck reports empty and yields no slide`() {
        assertTrue(SlideDeck.EMPTY.isEmpty)
        assertNull(SlideDeck.EMPTY.slideAt(0))
    }

    @Test
    fun `clampIndex on an empty deck is zero`() {
        assertEquals(0, SlideDeck.EMPTY.clampIndex(7))
        assertEquals(0, SlideDeck.EMPTY.clampIndex(-3))
    }

    @Test
    fun `clampIndex holds the index inside the deck`() {
        val deck = deckOf(3)
        assertEquals(0, deck.clampIndex(-1))
        assertEquals(0, deck.clampIndex(0))
        assertEquals(2, deck.clampIndex(2))
        assertEquals(2, deck.clampIndex(99))
    }

    @Test
    fun `slideAt returns null outside the deck`() {
        val deck = deckOf(2)
        assertEquals("s0", deck.slideAt(0)?.body)
        assertNull(deck.slideAt(2))
        assertNull(deck.slideAt(-1))
    }

    @Test
    fun `deck survives a JSON round trip`() {
        val deck = deckOf(3).copy(kind = SlideKind.SONG, title = "Sections — 42 Amazing Grace")
        assertEquals(deck, json.decodeFromString<SlideDeck>(json.encodeToString(deck)))
    }

    // ── SlideEnvelope ────────────────────────────────────────────────────

    @Test
    fun `envelope defaults to the current protocol version`() {
        assertEquals(SLIDE_PROTOCOL_VERSION, SlideEnvelope().v)
        assertEquals(SlideMessageType.SLIDE, SlideEnvelope().type)
    }

    @Test
    fun `INITIAL envelope clears to a blank slide at revision zero`() {
        assertEquals(SlideMessageType.CLEAR, SlideEnvelope.INITIAL.type)
        assertEquals(0L, SlideEnvelope.INITIAL.rev)
        assertTrue(SlideEnvelope.INITIAL.slide?.isBlank == true)
    }

    @Test
    fun `envelope survives a JSON round trip`() {
        val envelope = SlideEnvelope(
            type = SlideMessageType.SLIDE,
            rev = 42L,
            slide = Slide(kind = SlideKind.SONG, body = "verse", index = 1, total = 4),
        )
        assertEquals(envelope, json.decodeFromString<SlideEnvelope>(json.encodeToString(envelope)))
    }

    @Test
    fun `an envelope with no slide decodes cleanly`() {
        val decoded = json.decodeFromString<SlideEnvelope>("""{"type":"PING","rev":9}""")
        assertEquals(SlideMessageType.PING, decoded.type)
        assertEquals(9L, decoded.rev)
        assertNull(decoded.slide)
    }

    private fun deckOf(count: Int) = SlideDeck(
        kind = SlideKind.SONG,
        title = "deck",
        slides = List(count) { Slide(kind = SlideKind.SONG, body = "s$it", index = it, total = count) },
    )

    // ── Line breaks ──────────────────────────────────────────────────────────

    @Test
    fun aVerseKeepsThePoetsLineBreaksByDefault() {
        val slide = Slide(body = "Amazing grace\nhow sweet the sound")

        assertEquals("Amazing grace\nhow sweet the sound", slide.displayBody())
    }

    @Test
    fun ignoringBreaksLetsTheWordsWrapToTheScreen() {
        // A hymnbook line is set for a narrow page; on a wide screen it either
        // runs off the edge or wraps into a stub.
        val slide = Slide(
            body = "Amazing grace\nhow sweet the sound",
            theme = SlideTheme(ignoreLineBreaks = true),
        )

        assertEquals("Amazing grace how sweet the sound", slide.displayBody())
    }

    @Test
    fun joiningLinesDoesNotLeaveDoubleSpacesOrRaggedEnds() {
        val slide = Slide(
            body = "  Amazing grace \n   how sweet  \n",
            theme = SlideTheme(ignoreLineBreaks = true),
        )

        assertEquals("Amazing grace how sweet", slide.displayBody())
    }

    @Test
    fun blankLinesBetweenStanzasDoNotBecomeGaps() {
        val slide = Slide(
            body = "First line\n\nSecond line",
            theme = SlideTheme(ignoreLineBreaks = true),
        )

        assertEquals("First line Second line", slide.displayBody())
    }

    @Test
    fun autoFitStartsOnAndLineBreakIgnoringStartsOff() {
        // A verse cut off the bottom of the screen cannot be read (issues #86,
        // #89), so shrinking to fit is the default. Ignoring line breaks rewrites
        // the layout of a hymn, so that one stays opt-in.
        val theme = SlideTheme()

        assertEquals(true, theme.autoFitText)
        assertEquals(false, theme.ignoreLineBreaks)
    }

    @Test
    fun referenceSizeDefaultsToTheScaleThatShippedBefore() {
        assertEquals(SlideReferenceSize.MEDIUM, SlideTheme().referenceSize)
        assertEquals(1f, SlideReferenceSize.MEDIUM.scale)
    }

    /** The browser page's `BACKDROP_DIMS` in `present/app.js` repeats these numbers. */
    @Test
    fun photoDefaultsKeepTheScrimEveryOutputHadBefore() {
        val theme = SlideTheme()

        assertEquals(SlideBackdropDim.MEDIUM, theme.backdropDim)
        assertEquals(0.6f, theme.backdropDim.alpha)
        assertEquals(0.8f, SlideBackdropDim.HEAVY.alpha)
        assertEquals(SlideBackdropFit.FILL, theme.backdropFit)
    }

    /** The browser page's `REFERENCE_SCALES` in `present/app.js` repeats these numbers. */
    @Test
    fun referenceScalesMatchTheBrowserPage() {
        assertEquals(0.75f, SlideReferenceSize.SMALL.scale)
        assertEquals(1.6f, SlideReferenceSize.LARGE.scale)
        assertEquals(
            0.017f * 1.6f,
            SlideTheme(referenceSize = SlideReferenceSize.LARGE).referenceWidthFraction(),
        )
    }

    /** The browser page's `TRANSITION_MS` in `present/app.js` repeats this number. */
    @Test
    fun slidesFadeByDefaultAndTheDurationMatchesTheBrowserPage() {
        assertEquals(SlideTransition.FADE, SlideTheme().transition)
        assertEquals(350, SLIDE_TRANSITION_MS)
    }

    @Test
    fun aThemeSavedBeforeTransitionsExistedStillLoadsWithTheDefault() {
        val old = Json { ignoreUnknownKeys = true }.decodeFromString<SlideTheme>("""{"textColor":"#FFFFFF"}""")

        assertEquals(SlideTransition.FADE, old.transition)
    }

    @Test
    fun `each kind of slide asks its own reference switch`() {
        val noSongHeading = SlideTheme(showSongReference = false)
        val noBibleHeading = SlideTheme(showBibleReference = false)
        val noOtherHeading = SlideTheme(showOtherReference = false)

        assertFalse(Slide(kind = SlideKind.SONG, theme = noSongHeading).showsReference())
        assertTrue(Slide(kind = SlideKind.BIBLE, theme = noSongHeading).showsReference())
        assertFalse(Slide(kind = SlideKind.BIBLE, theme = noBibleHeading).showsReference())
        assertTrue(Slide(kind = SlideKind.SONG, theme = noBibleHeading).showsReference())
        assertFalse(Slide(kind = SlideKind.ANNOUNCEMENT, theme = noOtherHeading).showsReference())
        assertFalse(Slide(kind = SlideKind.IMAGE, theme = noOtherHeading).showsReference())
        assertTrue(Slide(kind = SlideKind.SONG, theme = noOtherHeading).showsReference())
    }

    @Test
    fun `a theme sent with every setting reads each one back`() {
        val body = """
            {"brandLine":"Grace Church","showClock":false,"showSongReference":false,"showBibleReference":true,
             "showOtherReference":false,"showChords":true,"textAlign":"LEFT","verticalAlign":"BOTTOM",
             "margin":"THICK","cameraSongs":false,"cameraBible":false,"cameraLowerThird":false}
        """.trimIndent()

        val theme = json.decodeFromString<SlideTheme>(body)

        assertEquals("Grace Church", theme.brandLine)
        assertFalse(theme.showClock)
        assertFalse(theme.showSongReference)
        assertTrue(theme.showBibleReference)
        assertFalse(theme.showOtherReference)
        assertTrue(theme.showChords)
        assertEquals(SlideTextAlign.LEFT, theme.textAlign)
        assertEquals(SlideVerticalAlign.BOTTOM, theme.verticalAlign)
        assertEquals(SlideMargin.THICK, theme.margin)
        assertFalse(theme.cameraSongs)
        assertFalse(theme.cameraBible)
        assertFalse(theme.cameraLowerThird)
    }

    @Test
    fun `a theme from before these settings shows every heading — the clock and no chords`() {
        val theme = json.decodeFromString<SlideTheme>("{}")

        assertNull(theme.brandLine)
        assertTrue(theme.showClock)
        assertFalse(theme.showChords)
        assertEquals(SlideTextAlign.CENTER, theme.textAlign)
        assertEquals(SlideVerticalAlign.TOP, theme.verticalAlign)
        assertEquals(SlideMargin.MEDIUM, theme.margin)
        assertTrue(theme.cameraSongs && theme.cameraBible && theme.cameraLowerThird)
    }

    @Test
    fun `margins grow from thin to thick and medium is what every output used before`() {
        assertEquals(0.08f, SlideMargin.MEDIUM.horizontal)
        assertEquals(0.06f, SlideMargin.MEDIUM.vertical)
        val order = listOf(SlideMargin.THIN, SlideMargin.MEDIUM, SlideMargin.THICK)
        assertTrue(order.zipWithNext().all { (a, b) -> a.horizontal < b.horizontal && a.vertical < b.vertical })
    }

    @Test
    fun `a slide carries its chord chart — canvas paper and video cue across the wire`() {
        val slide = Slide(
            kind = SlideKind.VIDEO,
            chordBody = "[G]Amazing grace",
            paper = "#FAF7F0",
            video = VideoCue(playing = true, positionMs = 2_000L, seq = 3L),
        )

        val read = json.decodeFromString<Slide>(json.encodeToString(slide))

        assertEquals("[G]Amazing grace", read.chordBody)
        assertEquals("#FAF7F0", read.paper)
        assertEquals(3L, read.video?.seq)
        assertEquals(2_000L, read.video?.positionMs)
    }
}
