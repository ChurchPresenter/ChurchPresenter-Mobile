package com.church.presenter.churchpresentermobile.present

import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.Slide
import com.church.presenter.churchpresentermobile.model.SlideBackdrop
import com.church.presenter.churchpresentermobile.model.SlideDeck
import com.church.presenter.churchpresentermobile.model.SlideDeckBuilder
import com.church.presenter.churchpresentermobile.model.SlideEnvelope
import com.church.presenter.churchpresentermobile.model.SlideKind
import com.church.presenter.churchpresentermobile.model.SlideTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The engine's quieter corners: remote mode, empty decks, and photo slides without a picture. */
class StandaloneEngineEdgesTest {

    private val mode = MutableStateFlow(AppMode.STANDALONE)
    private val published = mutableListOf<SlideEnvelope>()
    private val engine = StandaloneEngine(mode, SinkRegistry()) { published += it }

    @Test
    fun `in remote mode go live and a new theme send nothing on the screen`() {
        mode.value = AppMode.REMOTE

        engine.goLive()
        engine.setTheme(SlideTheme(showClock = false))
        engine.refreshVideo()

        assertTrue(published.isEmpty())
        assertEquals(SlideTheme(), engine.theme.value)
    }

    @Test
    fun `refreshing the video with nothing loaded sends nothing`() {
        engine.refreshVideo()

        assertTrue(published.isEmpty())
    }

    @Test
    fun `a video slide with no transport attached carries no cue`() {
        engine.setDeck(SlideDeckBuilder.fromVideo("http://host/clip.mp4", "Clip"))

        assertEquals(SlideKind.VIDEO, engine.currentSlide.value.kind)
        assertNull(engine.currentSlide.value.video)
    }

    @Test
    fun `an image slide with a blank picture takes the operators backdrop`() {
        engine.setBackdrop(SlideBackdrop.BLACK, url = "http://host/bg.png")
        val photo = Slide(kind = SlideKind.IMAGE, backdrop = SlideBackdrop.IMAGE, backdropUrl = " ")

        engine.setDeck(SlideDeck(kind = SlideKind.IMAGE, slides = listOf(photo)))

        assertEquals(SlideBackdrop.BLACK, engine.currentSlide.value.backdrop)
        assertEquals("http://host/bg.png", engine.currentSlide.value.backdropUrl)
    }
}
