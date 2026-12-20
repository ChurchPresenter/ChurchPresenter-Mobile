package com.church.presenter.churchpresentermobile.present

import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.SlideDeckBuilder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The slideshow driven directly, for the calls that arrive in an order the screen would not normally send. */
class SlideshowTest {

    private val engine = StandaloneEngine(MutableStateFlow(AppMode.STANDALONE), SinkRegistry(), publish = {})
    private val urls = listOf("http://phone/a.jpg", "http://phone/b.jpg", "http://phone/c.jpg")

    private fun TestScope.pass(seconds: Int) {
        advanceTimeBy(seconds * 1000L)
        runCurrent()
    }

    @Test
    fun `pausing or resuming a show that is not running changes nothing`() = runTest {
        val show = Slideshow(engine, backgroundScope)

        show.pause()
        assertEquals(SlideshowState.STOPPED, show.state.value)
        show.resume()
        assertEquals(SlideshowState.STOPPED, show.state.value)
        show.stop()
        assertEquals(SlideshowState.STOPPED, show.state.value)
    }

    @Test
    fun `an empty set of pictures starts nothing`() = runTest {
        val show = Slideshow(engine, backgroundScope)

        show.start(emptyList(), secondsEach = 5)

        assertEquals(SlideshowState.STOPPED, show.state.value)
        assertEquals(0, engine.deck.value.slides.size)
    }

    @Test
    fun `starting again begins the new set from its first picture on the new time`() = runTest {
        val show = Slideshow(engine, backgroundScope)
        show.start(urls, secondsEach = 10)
        pass(10)
        assertEquals(1, engine.index.value)

        show.start(urls.take(2), secondsEach = 3)
        runCurrent()
        assertEquals(0, engine.index.value)
        assertEquals(2, engine.deck.value.slides.size)
        pass(3)

        assertEquals(1, engine.index.value)
        show.stop()
    }

    @Test
    fun `resuming a running show and pausing a paused one leave it as it is`() = runTest {
        val show = Slideshow(engine, backgroundScope)
        show.start(urls, secondsEach = 4)
        runCurrent()

        show.resume()
        assertEquals(SlideshowState.PLAYING, show.state.value)
        show.pause()
        show.pause()
        assertEquals(SlideshowState.PAUSED, show.state.value)

        show.setSeconds(1)
        pass(10)
        assertEquals(0, engine.index.value)
        assertEquals(SlideshowState.PAUSED, show.state.value)
        show.stop()
    }

    @Test
    fun `the pictures go round and begin again`() = runTest {
        val show = Slideshow(engine, backgroundScope)
        show.start(urls, secondsEach = 2)
        runCurrent()

        val seen = List(4) {
            engine.index.value.also { pass(2) }
        }

        assertEquals(listOf(0, 1, 2, 0), seen)
        show.stop()
    }

    @Test
    fun `a new time applies to the picture now showing`() = runTest {
        val show = Slideshow(engine, backgroundScope)
        show.start(urls, secondsEach = 60)
        runCurrent()

        show.setSeconds(2)
        pass(2)

        assertEquals(1, engine.index.value)
        show.stop()
    }

    @Test
    fun `opening something else ends the show and leaves it alone`() = runTest {
        val show = Slideshow(engine, backgroundScope)
        show.start(urls, secondsEach = 2)
        runCurrent()

        engine.setDeck(SlideDeckBuilder.fromPhotos(urls.take(2)))
        pass(10)

        assertEquals(SlideshowState.STOPPED, show.state.value)
        assertEquals(0, engine.index.value)
    }

    @Test
    fun `no show starts while the desktop is doing the presenting`() = runTest {
        val remote = StandaloneEngine(MutableStateFlow(AppMode.REMOTE), SinkRegistry(), publish = {})
        val show = Slideshow(remote, backgroundScope)

        show.start(urls, secondsEach = 2)
        pass(10)

        assertEquals(SlideshowState.STOPPED, show.state.value)
        assertEquals(0, remote.deck.value.slides.size)
    }
}
