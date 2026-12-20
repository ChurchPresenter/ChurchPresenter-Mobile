package com.church.presenter.churchpresentermobile.service

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.slot
import io.mockk.unmockkAll
import io.mockk.verify
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import com.church.presenter.churchpresentermobile.strings.R as StringsR

/** The system's media player while presenting: the slide behind it, and Close as its one control. */
class PresentationMediaSessionTest {

    private val context = mockk<Context>(relaxed = true) {
        every { getString(StringsR.string.presentation_close_app) } returns CLOSE
    }
    private val callback = slot<MediaSession.Callback>()
    private val metadata = mockk<MediaMetadata>()
    private var closed = 0

    @BeforeTest
    fun standInForTheFramework() {
        standInForThePlayer()
        mockkConstructor(MediaMetadata.Builder::class)
        every { anyConstructed<MediaSession>().setCallback(capture(callback)) } returns Unit
        every {
            anyConstructed<MediaMetadata.Builder>().putString(any(), any())
        } answers { self as MediaMetadata.Builder }
        every {
            anyConstructed<MediaMetadata.Builder>().putBitmap(any(), any())
        } answers { self as MediaMetadata.Builder }
        every { anyConstructed<MediaMetadata.Builder>().build() } returns metadata
    }

    @AfterTest
    fun restore() = unmockkAll()

    private fun session() = PresentationMediaSession(context) { closed++ }

    @Test
    fun `it counts as playing so the system does not put the player away`() {
        session()

        verify { anyConstructed<PlaybackState.Builder>().setState(PlaybackState.STATE_PLAYING, any(), any()) }
        verify { anyConstructed<PlaybackState.Builder>().addCustomAction(any<String>(), CLOSE, any()) }
        verify { anyConstructed<MediaSession>().isActive = true }
    }

    @Test
    fun `only its own close button closes the app`() {
        session()
        val action = slot<String>()
        verify { anyConstructed<PlaybackState.Builder>().addCustomAction(capture(action), any(), any()) }

        callback.captured.onCustomAction("something else", null)
        assertEquals(0, closed)

        callback.captured.onCustomAction(action.captured, null)
        assertEquals(1, closed)
    }

    @Test
    fun `the slide goes behind the player with its title`() {
        val art = mockk<Bitmap>()

        session().show(art, "Psalm 23")

        verify { anyConstructed<MediaMetadata.Builder>().putBitmap(MediaMetadata.METADATA_KEY_ART, art) }
        verify { anyConstructed<MediaMetadata.Builder>().putString(MediaMetadata.METADATA_KEY_TITLE, "Psalm 23") }
        verify { anyConstructed<MediaSession>().setMetadata(metadata) }
    }

    @Test
    fun `the notification is given the session and it is released after`() {
        val token = mockk<MediaSession.Token>()
        every { anyConstructed<MediaSession>().sessionToken } returns token
        val session = session()

        assertSame(token, session.token)
        session.release()

        verify(exactly = 1) { anyConstructed<MediaSession>().release() }
    }

    private companion object {
        const val CLOSE = "Close app"
    }
}
