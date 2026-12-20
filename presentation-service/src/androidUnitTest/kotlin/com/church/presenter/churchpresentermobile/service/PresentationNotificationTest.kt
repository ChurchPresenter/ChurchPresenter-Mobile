package com.church.presenter.churchpresentermobile.service

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.media.session.MediaSession
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.church.presenter.churchpresentermobile.model.Slide
import com.church.presenter.churchpresentermobile.model.SlideKind
import com.church.presenter.churchpresentermobile.model.SlideTextAlign
import com.church.presenter.churchpresentermobile.model.SlideTheme
import com.church.presenter.churchpresentermobile.model.SlideVerticalAlign
import com.church.presenter.churchpresentermobile.present.NowShowing
import com.church.presenter.churchpresentermobile.present.ScreenState
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import io.mockk.verify
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import com.church.presenter.churchpresentermobile.strings.R as StringsR

/**
 * The presenting notification: what it says with nothing loaded, the slide as its
 * picture once something is, its Close button, and the layout choices the picture
 * makes. The framework's builders are stood in for with MockK; the decisions are
 * plain functions.
 */
class PresentationNotificationTest {

    private val context = mockk<Context>(relaxed = true)
    private val media = mockk<PresentationMediaSession>(relaxed = true)
    private val token = mockk<MediaSession.Token>()
    private val notification = mockk<Notification>()
    private val closeAction = mockk<Notification.Action>()
    private val art = mockk<Bitmap>()

    @BeforeTest
    fun standInForTheFramework() {
        every { context.getString(StringsR.string.presentation_service_title) } returns IDLE_TITLE
        every { context.getString(StringsR.string.presentation_service_text) } returns IDLE_TEXT
        every { context.getString(StringsR.string.presentation_close_app) } returns CLOSE
        every { media.token } returns token

        mockkStatic(PendingIntent::class)
        every { PendingIntent.getActivity(any(), any(), any(), any()) } returns mockk()
        every { PendingIntent.getService(any(), any(), any(), any()) } returns mockk()

        mockkConstructor(Notification.Builder::class)
        every {
            anyConstructed<Notification.Builder>().setSmallIcon(any<Int>())
        } answers { self as Notification.Builder }
        every { anyConstructed<Notification.Builder>().setOngoing(any()) } answers { self as Notification.Builder }
        every {
            anyConstructed<Notification.Builder>().setOnlyAlertOnce(any())
        } answers { self as Notification.Builder }
        every { anyConstructed<Notification.Builder>().setShowWhen(any()) } answers { self as Notification.Builder }
        every {
            anyConstructed<Notification.Builder>().setContentIntent(any())
        } answers { self as Notification.Builder }
        every {
            anyConstructed<Notification.Builder>().addAction(any<Notification.Action>())
        } answers { self as Notification.Builder }
        every { anyConstructed<Notification.Builder>().setStyle(any()) } answers { self as Notification.Builder }
        every {
            anyConstructed<Notification.Builder>().setLargeIcon(any<Bitmap>())
        } answers { self as Notification.Builder }
        every { anyConstructed<Notification.Builder>().setContentTitle(any()) } answers { self as Notification.Builder }
        every { anyConstructed<Notification.Builder>().setContentText(any()) } answers { self as Notification.Builder }
        every { anyConstructed<Notification.Builder>().build() } returns notification

        mockkConstructor(Notification.Action.Builder::class)
        every { anyConstructed<Notification.Action.Builder>().build() } returns closeAction

        mockkConstructor(Notification.MediaStyle::class)
        every {
            anyConstructed<Notification.MediaStyle>().setShowActionsInCompactView(*anyIntVararg())
        } answers { self as Notification.MediaStyle }

        mockkStatic(Bitmap::class)
        every { Bitmap.createBitmap(any<Int>(), any<Int>(), any<Bitmap.Config>()) } returns art
        mockkStatic(StaticLayout.Builder::class)
        every { StaticLayout.Builder.obtain(any(), any(), any(), any(), any()) } returns mockk(relaxed = true)
    }

    @AfterTest
    fun restore() = unmockkAll()

    private fun showing(state: ScreenState = ScreenState.LIVE, slide: Slide = psalm) = NowShowing(
        title = "Psalm 23",
        words = slide.body,
        position = "1/3",
        state = state,
        backgroundTop = "#2A1D5E",
        backgroundBottom = "#05060D",
        textColor = "#FFFFFF",
        serif = true,
        slide = slide,
    )

    private val psalm = Slide(kind = SlideKind.BIBLE, body = "The Lord is my shepherd", reference = "Psalm 23:1")

    @Test
    fun `with nothing loaded it says the screens are presenting and gives the address to type`() {
        val built = buildPresentationNotification(context, "http://192.168.1.5:8765", null, media)

        assertSame(notification, built)
        verify { anyConstructed<Notification.Builder>().setContentTitle(IDLE_TITLE) }
        verify { anyConstructed<Notification.Builder>().setContentText("http://192.168.1.5:8765") }
        verify(exactly = 0) { anyConstructed<Notification.Builder>().setLargeIcon(any<Bitmap>()) }
        verify { media.show(null, IDLE_TITLE) }
    }

    @Test
    fun `with no address it says the screens stay connected`() {
        buildPresentationNotification(context, null, null, media)

        verify { anyConstructed<Notification.Builder>().setContentText(IDLE_TEXT) }
    }

    @Test
    fun `it stays put and offers one close button in the media player`() {
        buildPresentationNotification(context, null, null, media)

        verify { anyConstructed<Notification.Builder>().setOngoing(true) }
        verify { anyConstructed<Notification.Builder>().setOnlyAlertOnce(true) }
        verify { anyConstructed<Notification.Builder>().setShowWhen(false) }
        verify { anyConstructed<Notification.Builder>().addAction(closeAction) }
        verify { context.getString(StringsR.string.presentation_close_app) }
        verify { anyConstructed<Notification.MediaStyle>().setShowActionsInCompactView(0) }
        verify { anyConstructed<Notification.MediaStyle>().setMediaSession(token) }
    }

    @Test
    fun `without a media session it still posts`() {
        val built = buildPresentationNotification(context, null, null, null)

        assertSame(notification, built)
        verify(exactly = 0) { anyConstructed<Notification.MediaStyle>().setMediaSession(any()) }
    }

    @Test
    fun `a live slide becomes the picture with no words over it`() {
        buildPresentationNotification(context, "http://192.168.1.5:8765", showing(), media)

        verify { anyConstructed<Notification.Builder>().setLargeIcon(art) }
        verify { media.show(art, NO_TITLE) }
        verify(exactly = 0) { anyConstructed<Notification.Builder>().setContentTitle(any()) }
        verify { StaticLayout.Builder.obtain("The Lord is my shepherd", 0, 23, any(), any()) }
        verify { StaticLayout.Builder.obtain("PSALM 23:1", 0, 10, any(), any()) }
    }

    @Test
    fun `a blanked slide is drawn as its backdrop alone`() {
        buildPresentationNotification(context, null, showing(ScreenState.BLANK), media)

        verify { anyConstructed<Notification.Builder>().setLargeIcon(art) }
        verify(exactly = 0) { StaticLayout.Builder.obtain(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `a slide whose reference is hidden draws only its words`() {
        val hidden = psalm.copy(theme = SlideTheme(showBibleReference = false))

        buildPresentationNotification(context, null, showing(slide = hidden), media)

        verify(exactly = 1) { StaticLayout.Builder.obtain(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `words too tall for the picture are laid out smaller until they fit`() {
        val words = mockk<StaticLayout.Builder>()
        every { words.setAlignment(any()) } returns words
        every { words.setLineSpacing(any(), any()) } returns words
        every { words.setIncludePad(any()) } returns words
        every { words.build() } returns mockk(relaxed = true) { every { height } returnsMany listOf(5_000, 100) }
        every { StaticLayout.Builder.obtain(psalm.body, any(), any(), any(), any()) } returns words
        mockkConstructor(TextPaint::class)
        every { anyConstructed<TextPaint>().textSize } returns 1_000f

        buildPresentationNotification(context, null, showing().copy(serif = false), media)

        verify(exactly = 2) { StaticLayout.Builder.obtain(psalm.body, any(), any(), any(), any()) }
        verify { anyConstructed<TextPaint>().textSize = 900f }
    }

    @Test
    fun `tapping it opens the app as its icon does`() {
        val launch = mockk<Intent>()
        val openApp = mockk<PendingIntent>()
        every { context.packageName } returns "the.app"
        every { context.packageManager.getLaunchIntentForPackage("the.app") } returns launch
        every { PendingIntent.getActivity(context, any(), launch, any()) } returns openApp

        buildPresentationNotification(context, null, null, media)

        verify { anyConstructed<Notification.Builder>().setContentIntent(openApp) }
    }

    @Test
    fun `with no screen to open it still posts`() {
        every { context.packageManager.getLaunchIntentForPackage(any()) } returns null

        assertSame(notification, buildPresentationNotification(context, null, null, media))

        verify { anyConstructed<Notification.Builder>().setContentIntent(null) }
    }

    @Test
    fun `a picture that cannot be drawn leaves the words in its place`() {
        every { Bitmap.createBitmap(any<Int>(), any<Int>(), any<Bitmap.Config>()) } throws OutOfMemoryError()

        val built = buildPresentationNotification(context, null, showing(), media)

        assertSame(notification, built)
        verify { anyConstructed<Notification.Builder>().setContentTitle(IDLE_TITLE) }
        verify { media.show(null, IDLE_TITLE) }
    }

    @Test
    fun `words are shown only while live and only when there are some`() {
        assertTrue(showsWords(ScreenState.LIVE, "Amazing grace"))
        assertFalse(showsWords(ScreenState.LIVE, "  "))
        assertFalse(showsWords(ScreenState.BLANK, "Amazing grace"))
        assertFalse(showsWords(ScreenState.OFF, "Amazing grace"))
    }

    @Test
    fun `words sit at the top middle or bottom of their zone`() {
        assertEquals(0f, wordsTop(SlideVerticalAlign.TOP, zoneHeight = 300f, layoutHeight = 100))
        assertEquals(100f, wordsTop(SlideVerticalAlign.MIDDLE, zoneHeight = 300f, layoutHeight = 100))
        assertEquals(200f, wordsTop(SlideVerticalAlign.BOTTOM, zoneHeight = 300f, layoutHeight = 100))
    }

    @Test
    fun `the reference shows when the slide has one and its kind shows references`() {
        assertEquals("Psalm 23:1", shownReference(psalm))
        assertNull(shownReference(psalm.copy(reference = null)))
        assertNull(shownReference(psalm.copy(reference = " ")))
        assertNull(shownReference(psalm.copy(theme = SlideTheme(showBibleReference = false))))
        assertNull(shownReference(psalm.copy(kind = SlideKind.SONG, theme = SlideTheme(showSongReference = false))))
    }

    @Test
    fun `auto fit shrinks overflowing words down to its floor and no further`() {
        assertTrue(shrinksFurther(autoFit = true, layoutHeight = 400, zoneHeight = 300f, size = 50f, full = 50f))
        assertFalse(shrinksFurther(autoFit = false, layoutHeight = 400, zoneHeight = 300f, size = 50f, full = 50f))
        assertFalse(shrinksFurther(autoFit = true, layoutHeight = 200, zoneHeight = 300f, size = 50f, full = 50f))
        assertFalse(shrinksFurther(autoFit = true, layoutHeight = 400, zoneHeight = 300f, size = 20f, full = 50f))
    }

    @Test
    fun `the words are aligned as the slide says`() {
        assertEquals(Layout.Alignment.ALIGN_NORMAL, alignmentOf(SlideTextAlign.LEFT))
        assertEquals(Layout.Alignment.ALIGN_CENTER, alignmentOf(SlideTextAlign.CENTER))
        assertEquals(Layout.Alignment.ALIGN_OPPOSITE, alignmentOf(SlideTextAlign.RIGHT))
    }

    @Test
    fun `a colour that does not parse falls back`() {
        mockkStatic(Color::class)
        every { Color.parseColor("#123456") } returns 0x123456
        every { Color.parseColor("purple-ish") } throws IllegalArgumentException("Unknown color")

        assertEquals(0x123456, parseColor("#123456", fallback = 7))
        assertEquals(7, parseColor("purple-ish", fallback = 7))
    }

    private companion object {
        const val IDLE_TITLE = "Presenting to a screen"
        const val IDLE_TEXT = "Your screens stay connected while this is running."
        const val CLOSE = "Close app"
    }
}
