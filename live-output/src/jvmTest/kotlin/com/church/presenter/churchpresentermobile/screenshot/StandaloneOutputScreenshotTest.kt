package com.church.presenter.churchpresentermobile.screenshot

import com.church.presenter.churchpresentermobile.model.Slide
import com.church.presenter.churchpresentermobile.model.SlideDeckBuilder
import com.church.presenter.churchpresentermobile.model.SlideKind
import com.church.presenter.churchpresentermobile.model.SlideTextSize
import com.church.presenter.churchpresentermobile.model.SlideTheme
import com.church.presenter.churchpresentermobile.model.Song
import com.church.presenter.churchpresentermobile.model.SongDetail
import com.church.presenter.churchpresentermobile.model.SongVerse
import com.church.presenter.churchpresentermobile.model.VideoCue
import com.church.presenter.churchpresentermobile.ui.standalone.StandaloneOutputScreen
import kotlin.test.Test

/**
 * What standalone mode puts on the screen in the room.
 *
 * [StandaloneOutputScreen] is the only composable in the app whose audience is
 * the congregation rather than the operator, so its states are the slide kinds:
 * words, a reading, a notice, a logo, and the blank a service starts and ends
 * on. Captured at a projector's shape rather than a phone's.
 */
class StandaloneOutputScreenshotTest {

    private val theme = SlideTheme()

    private fun slide(
        kind: SlideKind,
        body: String,
        reference: String? = null,
        footer: String? = null,
        textSize: SlideTextSize = SlideTextSize.MEDIUM,
    ) = Slide(
        kind = kind,
        body = body,
        reference = reference,
        footer = footer,
        textSize = textSize,
        theme = theme,
    )

    // ── What the room sees ───────────────────────────────────────────────

    @Test
    fun videoBlanked() = screenshot(
        // A video slide blanked: black, not the lyric gradient the theme would paint.
        "output__video-blanked",
        content = {
            StandaloneOutputScreen(
                slide = Slide(
                    kind = SlideKind.VIDEO,
                    mediaUrl = "http://192.168.1.20:8766/video/v1.mp4",
                    isBlank = true,
                    theme = theme,
                    video = VideoCue(playing = true, positionMs = 42_000L, durationMs = 180_000L),
                ),
            )
        },
    )

    @Test
    fun songSlide() = screenshot(
        "output__song",
        content = {
            StandaloneOutputScreen(
                slide = slide(
                    SlideKind.SONG,
                    "Amazing grace! how sweet the sound\nThat saved a wretch like me!",
                    reference = "Amazing Grace",
                ),
            )
        },
    )

    @Test
    fun songSlideSplitVerse() = screenshot(
        "output__song-split-verse",
        content = {
            // Built the way standalone builds it, so the golden shows the real split:
            // the second half of a verse written with a manual break ([---]).
            val deck = SlideDeckBuilder.fromSong(
                Song(number = "1", title = "Amazing Grace", bookName = "Hymns"),
                SongDetail(
                    title = "Amazing Grace",
                    verses = listOf(
                        SongVerse(
                            label = "Verse 1",
                            lines = listOf(
                                "Amazing grace! how sweet the sound",
                                "That saved a wretch like me!",
                                "[---]",
                                "I once was lost, but now am found,",
                                "Was blind, but now I see.",
                            ),
                        ),
                    ),
                ),
            )
            StandaloneOutputScreen(slide = deck.slides[1].copy(theme = theme))
        },
    )

    @Test
    fun bibleSlide() = screenshot(
        "output__bible",
        content = {
            StandaloneOutputScreen(
                slide = slide(
                    SlideKind.BIBLE,
                    "For God so loved the world, that he gave his only begotten Son",
                    reference = "John 3:16",
                ),
            )
        },
    )

    @Test
    fun longBibleSlide() = screenshot(
        // Shrunk to fit above its reference; the web page has to look the same.
        "output__bible-long",
        content = {
            StandaloneOutputScreen(
                slide = slide(
                    SlideKind.BIBLE,
                    "For God so loved the world, that he gave his only begotten Son, that whosoever believeth in " +
                        "him should not perish, but have everlasting life. For God sent not his Son into the world " +
                        "to condemn the world; but that the world through him might be saved.",
                    reference = "John 3:16-17",
                    textSize = SlideTextSize.LARGE,
                ).copy(theme = theme.copy(autoFitText = true)),
            )
        },
    )

    @Test
    fun announcementSlide() = screenshot(
        "output__announcement",
        content = {
            StandaloneOutputScreen(
                slide = slide(SlideKind.ANNOUNCEMENT, "Tea and coffee after the service", footer = "Welcome"),
            )
        },
    )

    @Test
    fun blankSlide() = screenshot(
        // How a service starts, ends, and pauses. Blank has to be genuinely
        // blank — a stray footer or clock here is on the wall for everyone.
        "output__blank",
        content = { StandaloneOutputScreen(slide = slide(SlideKind.BLANK, "")) },
    )

    @Test
    fun logoSlide() = screenshot(
        "output__logo",
        content = { StandaloneOutputScreen(slide = slide(SlideKind.LOGO, "")) },
    )

    @Test
    fun largeText() = screenshot(
        "output__large-text",
        content = {
            StandaloneOutputScreen(
                slide = slide(
                    SlideKind.SONG,
                    "Amazing grace! how sweet the sound",
                    textSize = SlideTextSize.LARGE,
                ),
            )
        },
    )
}
