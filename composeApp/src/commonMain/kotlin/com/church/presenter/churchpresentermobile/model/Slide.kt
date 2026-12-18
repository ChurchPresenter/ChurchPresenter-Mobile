package com.church.presenter.churchpresentermobile.model

import kotlinx.serialization.Serializable

/** Protocol version of [SlideEnvelope]. Bump only on a breaking wire change. */
const val SLIDE_PROTOCOL_VERSION: Int = 1

/** What kind of content a [Slide] carries. Drives font and layout choices. */
@Serializable
enum class SlideKind {
    SONG,
    BIBLE,
    ANNOUNCEMENT,
    IMAGE,

    /** A web page, shown live on the output rather than captured. */
    WEB,

    /** A video played on the output. */
    VIDEO,

    /**
     * A canvas page, sent as a picture of itself in [Slide.mediaUrl]. A picture
     * rather than a photo slide: a drawing must not be dimmed by the scrim that
     * keeps text legible over a photo, and each new frame must replace the last
     * without the screen going dark while it loads.
     */
    CANVAS,
    LOGO,
    BLANK,
}

/** Discrete text-size ladder. Chosen by the operator, applied by the renderer. */
@Serializable
enum class SlideTextSize {
    SMALL,
    MEDIUM,
    LARGE,
}

/**
 * How large the reference line ("John 3:16") is drawn, relative to the body text.
 * [scale] multiplies the renderer's default, so [MEDIUM] is what shipped before
 * the operator could choose and older saved themes look unchanged.
 */
@Serializable
enum class SlideReferenceSize(val scale: Float) {
    SMALL(0.75f),
    MEDIUM(1f),
    LARGE(1.6f),
}

/**
 * How one slide gives way to the next. [FADE] is the default; [NONE] is the hard cut every
 * output made before this was a setting, for a church that wants words to change at once.
 */
@Serializable
enum class SlideTransition {
    NONE,
    FADE,
    SLIDE,
}

/** How long the words take to change over, shared by the phone's renderer and the browser page. */
const val SLIDE_TRANSITION_MS = 350

/**
 * How much a photo backdrop is darkened so the words stay legible over it. [alpha] is the
 * black laid over the picture; [MEDIUM] is what every output used before this was a setting.
 */
@Serializable
enum class SlideBackdropDim(val alpha: Float) {
    NONE(0f),
    LIGHT(0.3f),
    MEDIUM(0.6f),
    HEAVY(0.8f),
}

/** How a photo backdrop is placed: [FILL] crops it to cover the screen, [FIT] shows all of it. */
@Serializable
enum class SlideBackdropFit {
    FILL,
    FIT,
}

/** What sits behind the slide text. */
@Serializable
enum class SlideBackdrop {
    GRADIENT,
    IMAGE,
    BLACK,

    /** A video from the device playing on a loop, muted, behind the words. [Slide.backdropUrl] is its address. */
    VIDEO,

    /**
     * This phone's camera, live behind the words. Only the phone's own outputs can draw it; the
     * browser page and the TV receiver show the gradient instead.
     */
    CAMERA,
}

/** Typeface family for the slide body. */
@Serializable
enum class SlideFont {
    SERIF,
    SANS,
}

/** Where the words sit across the screen. Mirrors the desktop's horizontalAlignment. */
@Serializable
enum class SlideTextAlign {
    LEFT,
    CENTER,
    RIGHT,
}

/**
 * How much room is left around the words.
 *
 * One set of fractions for every renderer. The phone's preview, a screen plugged
 * into it and a browser watching the hosted page all read these same numbers, so
 * the preview predicts the screen instead of merely resembling it.
 *
 * [horizontal] is a fraction of the output's width and [vertical] of its height.
 * MEDIUM is what every output used before this was a setting, so nothing moves
 * for anyone who does not go looking for it.
 */
@Serializable
enum class SlideMargin(val horizontal: Float, val vertical: Float) {
    THIN(0.04f, 0.03f),
    MEDIUM(0.08f, 0.06f),
    THICK(0.14f, 0.10f),
}

/** Where the words sit down the screen. Mirrors the desktop's verticalAlignment. */
@Serializable
enum class SlideVerticalAlign {
    TOP,
    MIDDLE,
    BOTTOM,
}

/**
 * Presentation styling shared by every slide in a service.
 *
 * @property font Typeface family for the body text.
 * @property textColor Body text color as `#RRGGBB`.
 * @property accentColor Color used for the reference/footer line.
 * @property brandLine Optional church name rendered in the top-left corner.
 * @property showClock Whether the output shows a wall clock in the top-right corner.
 * @property showSongReference Whether a song's title and section line is shown.
 * @property showBibleReference Whether a Bible reference is shown. Kept separate
 *   from the song one because most churches always want "John 3:16" on screen
 *   while wanting nothing above a hymn's words.
 * @property showOtherReference Whether anything else — a notice, a photo — shows
 *   its line.
 * @property showChords Whether chords are drawn with the words, on every output
 *   as well as the phone.
 * @property margin How much room is left around the words.
 * @property backdropDim How much a photo backdrop is darkened.
 * @property backdropFit Whether a photo backdrop fills the screen or is shown whole.
 * @property transition How the words change from one slide to the next.
 * @property referenceSize How large the reference line is drawn.
 * @property autoFitText Shrink the words until the whole slide fits, rather than
 *   letting a long verse run off the bottom of the screen. On by default: a verse
 *   that is cut off with no way to see the rest is worse than a smaller one.
 * @property ignoreLineBreaks Treat the line breaks in a verse as spaces and let
 *   the words wrap to the screen instead. A hymnbook's lines are set for a narrow
 *   page and are often far too long for a projector.
 * @property cameraSongs Whether song words are drawn over the camera feed.
 * @property cameraBible Whether Bible verses are drawn over the camera feed.
 * @property cameraLowerThird Whether words over the camera sit in a band at the bottom
 *   rather than covering the picture.
 * @property textAlign Where the words sit across the screen.
 * @property verticalAlign Where the words sit down the screen.
 *
 * New properties must carry a default: the theme travels inside every slide and
 * is persisted as JSON, so a defaulted field keeps an older payload — and an
 * older saved theme — readable without touching [SLIDE_PROTOCOL_VERSION].
 */
@Serializable
data class SlideTheme(
    val font: SlideFont = SlideFont.SERIF,
    val textColor: String = "#FFFFFF",
    val accentColor: String = "#7C5CFF",
    val brandLine: String? = null,
    val showClock: Boolean = true,
    val showSongReference: Boolean = true,
    val showBibleReference: Boolean = true,
    val showOtherReference: Boolean = true,
    val showChords: Boolean = false,
    val gradientTop: String = DEFAULT_GRADIENT_TOP,
    val gradientBottom: String = DEFAULT_GRADIENT_BOTTOM,
    val textAlign: SlideTextAlign = SlideTextAlign.CENTER,
    val verticalAlign: SlideVerticalAlign = SlideVerticalAlign.TOP,
    val margin: SlideMargin = SlideMargin.MEDIUM,
    val referenceSize: SlideReferenceSize = SlideReferenceSize.MEDIUM,
    val backdropDim: SlideBackdropDim = SlideBackdropDim.MEDIUM,
    val backdropFit: SlideBackdropFit = SlideBackdropFit.FILL,
    val transition: SlideTransition = SlideTransition.FADE,
    val autoFitText: Boolean = true,
    val ignoreLineBreaks: Boolean = false,
    val cameraSongs: Boolean = true,
    val cameraBible: Boolean = true,
    val cameraLowerThird: Boolean = true,
)

/**
 * Whether this slide's reference line should be drawn, by what kind of thing it is.
 *
 * Songs, Bible and everything else are asked separately: a church that wants no
 * heading over a hymn usually still wants the chapter and verse over scripture.
 */
fun Slide.showsReference(): Boolean = when (kind) {
    SlideKind.SONG -> theme.showSongReference
    SlideKind.BIBLE -> theme.showBibleReference
    else -> theme.showOtherReference
}

/** The wash every renderer falls back to, and what the pickers start on. */
const val DEFAULT_GRADIENT_TOP: String = "#2A1D5E"
const val DEFAULT_GRADIENT_BOTTOM: String = "#05060D"

/**
 * One projected screen of content — everything a renderer needs, with no
 * lookups back into a library or a server.
 *
 * This is deliberately self-contained: the phone-hosted web page and the
 * external-display window both receive a [Slide] and render it directly, so a
 * display that connects mid-service can be brought fully up to date by
 * replaying a single value.
 *
 * @property body The slide text. Line breaks are significant and preserved.
 * @property reference Attribution line, e.g. `JOHN 3:16` or `AMAZING GRACE · VERSE 2`.
 * @property footer Optional secondary line, e.g. a copyright or CCLI number.
 * @property backdropUrl Image or video URL — only meaningful when [backdrop] is
 *   [SlideBackdrop.IMAGE] or [SlideBackdrop.VIDEO].
 * @property mediaUrl The page or video this slide *is*, for [SlideKind.WEB] and
 *   [SlideKind.VIDEO]. Separate from [backdropUrl] because a backdrop sits
 *   behind text, while this replaces it: the renderer hands the URL to a browser
 *   view or a player instead of drawing a slide.
 * @property isBlank True while the operator has blacked the screen out.
 * @property isLive False while output is held back from the audience screen.
 * @property sourceId Identifier of the originating item (song number, `John:3:16`, announcement id).
 * @property index Zero-based position within the owning [SlideDeck].
 * @property showReference Whether the line naming the song section or Bible verse is shown.
 * @property gradientTop Top color of the gradient backdrop as `#RRGGBB`.
 * @property gradientBottom Bottom color of the gradient backdrop as `#RRGGBB`.
 * @property total Number of slides in the owning [SlideDeck].
 * @property paper The color round a [SlideKind.CANVAS] frame where its shape and the
 *   screen's differ, as `#RRGGBB` — the canvas's own board color, so the page reads
 *   as filling the screen rather than floating in black bars.
 * @property songCredit The song this slide belongs to, for the CCLI report. Only on song slides.
 * @property verseCredit The verse this slide is, for the CCLI report. Only on Bible slides.
 */
@Serializable
data class Slide(
    val kind: SlideKind = SlideKind.BLANK,
    val body: String = "",
    /**
     * The same words with their chord markup still in them, when the source had
     * any. [body] is always the clean words, so anything that has no chord
     * rendering keeps working untouched.
     */
    val chordBody: String? = null,
    val reference: String? = null,
    val footer: String? = null,
    val textSize: SlideTextSize = SlideTextSize.MEDIUM,
    val backdrop: SlideBackdrop = SlideBackdrop.GRADIENT,
    val backdropUrl: String? = null,
    val mediaUrl: String? = null,
    val isBlank: Boolean = false,
    val isLive: Boolean = true,
    val theme: SlideTheme = SlideTheme(),
    val sourceId: String? = null,
    val index: Int = 0,
    val total: Int = 0,
    val songCredit: SongCredit? = null,
    val verseCredit: VerseCredit? = null,
    val paper: String? = null,
    /** How a [SlideKind.VIDEO] slide should be playing. Null for every other kind. */
    val video: VideoCue? = null,
) {
    /** True when the renderer should show nothing but the backdrop. */
    val isHidden: Boolean get() = isBlank || !isLive

    companion object {
        /** The slide shown before anything has been projected. */
        val BLANK: Slide = Slide(kind = SlideKind.BLANK, isBlank = true)
    }
}

/**
 * An ordered set of slides the operator steps through — a song's sections, a
 * chapter's verses, or a list of announcements.
 *
 * @property title Header shown above the section list on the controller,
 *   e.g. `Sections — 42 Amazing Grace`.
 */
@Serializable
data class SlideDeck(
    val kind: SlideKind = SlideKind.BLANK,
    val title: String = "",
    val slides: List<Slide> = emptyList(),
) {
    val isEmpty: Boolean get() = slides.isEmpty()

    /** Returns the slide at [index], or `null` when the deck is empty or the index is out of range. */
    fun slideAt(index: Int): Slide? = slides.getOrNull(index)

    /** Clamps [index] into the deck's valid range. Returns 0 for an empty deck. */
    fun clampIndex(index: Int): Int =
        if (slides.isEmpty()) 0 else index.coerceIn(0, slides.size - 1)

    companion object {
        val EMPTY: SlideDeck = SlideDeck()
    }
}

/** What a [SlideEnvelope] is asking the renderer to do. */
@Serializable
enum class SlideMessageType {
    SLIDE,
    BLANK,
    CLEAR,
    THEME,
    PING,
    BYE,
}

/**
 * The wire format broadcast to every output sink, and the exact JSON pushed
 * over the phone-hosted WebSocket.
 *
 * @property v Protocol version, so a stale display page can refuse politely.
 * @property rev Monotonically increasing revision. Receivers drop any frame
 *   whose [rev] is not greater than the last one applied, which makes the
 *   protocol safe to replay and immune to out-of-order delivery.
 */
@Serializable
data class SlideEnvelope(
    val v: Int = SLIDE_PROTOCOL_VERSION,
    val type: SlideMessageType = SlideMessageType.SLIDE,
    val rev: Long = 0L,
    val slide: Slide? = null,
) {
    companion object {
        val INITIAL: SlideEnvelope = SlideEnvelope(
            type = SlideMessageType.CLEAR,
            rev = 0L,
            slide = Slide.BLANK,
        )
    }
}
