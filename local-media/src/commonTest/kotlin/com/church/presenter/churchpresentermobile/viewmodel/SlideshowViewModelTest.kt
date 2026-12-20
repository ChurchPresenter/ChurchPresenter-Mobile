package com.church.presenter.churchpresentermobile.viewmodel

import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.SlideDeckBuilder
import com.church.presenter.churchpresentermobile.present.PhotoLibrary
import com.church.presenter.churchpresentermobile.present.SinkRegistry
import com.church.presenter.churchpresentermobile.present.SlideshowState
import com.church.presenter.churchpresentermobile.present.StandaloneEngine
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.runVmTest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The loop of photos before a service. */
class SlideshowViewModelTest {

    private val mode = MutableStateFlow(AppMode.STANDALONE)
    private val engine = StandaloneEngine(mode = mode, registry = SinkRegistry(), publish = {})

    private fun library(pictures: Int = 3): PhotoLibrary {
        var next = 0
        val library = PhotoLibrary(newId = { "p${next++}" }, downscale = { it })
        library.serveFrom("http://phone")
        repeat(pictures) { library.add("$it.jpg", byteArrayOf(1)) }
        return library
    }

    private fun TestScope.pass(seconds: Int) {
        advanceTimeBy(seconds * 1000L)
        runCurrent()
    }

    @Test
    fun picturesTurnOverAndComeRoundAgain() = runVmTest {
        val vm = LocalPhotosViewModel(library(), engine)
        vm.startSlideshow()
        runCurrent()
        assertEquals(SlideshowState.PLAYING, vm.slideshowState.value)
        assertEquals(0, engine.index.value)

        pass(10)
        assertEquals(1, engine.index.value)
        pass(20)
        assertEquals(0, engine.index.value)
        vm.stopSlideshow()
        // Let the loop finish cancelling while the test's main dispatcher is still there.
        runCurrent()
    }

    @Test
    fun steppingByHandGivesThatPictureItsFullTime() = runVmTest {
        val vm = LocalPhotosViewModel(library(), engine)
        vm.startSlideshow()
        pass(8)

        engine.next()
        pass(8)
        assertEquals(1, engine.index.value)
        pass(2)
        assertEquals(2, engine.index.value)
        vm.stopSlideshow()
        // Let the loop finish cancelling while the test's main dispatcher is still there.
        runCurrent()
    }

    @Test
    fun pauseHoldsAndResumeCarriesOn() = runVmTest {
        val vm = LocalPhotosViewModel(library(), engine)
        vm.startSlideshow()
        runCurrent()

        vm.toggleSlideshowPause()
        pass(60)
        assertEquals(SlideshowState.PAUSED, vm.slideshowState.value)
        assertEquals(0, engine.index.value)

        vm.toggleSlideshowPause()
        pass(10)
        assertEquals(1, engine.index.value)
        vm.stopSlideshow()
        // Let the loop finish cancelling while the test's main dispatcher is still there.
        runCurrent()
    }

    @Test
    fun puttingSomethingElseUpEndsTheShow() = runVmTest {
        val vm = LocalPhotosViewModel(library(), engine)
        vm.startSlideshow()
        runCurrent()

        val words = SlideDeckBuilder.fromAnnouncement("Welcome", null, "n1")
        engine.setDeck(words)
        pass(30)

        assertEquals(SlideshowState.STOPPED, vm.slideshowState.value)
        assertEquals(words, engine.deck.value)
        assertEquals(0, engine.index.value)
    }

    @Test
    fun theTimeAndOrderAreRemembered() = runVmTest {
        val storage = InMemorySettingsStorage()
        val vm = LocalPhotosViewModel(library(), engine, settings = AppSettings(storage))
        assertEquals(10, vm.seconds.value)
        vm.setSeconds(5)
        vm.setShuffle(true)

        val again = LocalPhotosViewModel(library(), engine, settings = AppSettings(storage))

        assertEquals(5, again.seconds.value)
        assertEquals(true, again.shuffle.value)
    }

    @Test
    fun aNewTimeTakesEffectOnThePictureShowing() = runVmTest {
        val vm = LocalPhotosViewModel(library(), engine)
        vm.startSlideshow()
        pass(8)

        vm.setSeconds(5)
        pass(5)

        assertEquals(1, engine.index.value)
        vm.stopSlideshow()
        runCurrent()
        assertEquals(SlideshowState.STOPPED, vm.slideshowState.value)
    }

    @Test
    fun nothingStartsWithoutPicturesOrAScreen() = runVmTest {
        val empty = LocalPhotosViewModel(library(pictures = 0), engine)
        empty.startSlideshow()
        assertEquals(SlideshowState.STOPPED, empty.slideshowState.value)

        mode.value = AppMode.REMOTE
        val remote = LocalPhotosViewModel(library(), engine)
        remote.startSlideshow()
        assertEquals(SlideshowState.STOPPED, remote.slideshowState.value)

        val none = LocalPhotosViewModel(library(), presenter = null)
        none.startSlideshow()
        none.toggleSlideshowPause()
        none.stopSlideshow()
        assertEquals(SlideshowState.STOPPED, none.slideshowState.value)
        assertNull(none.projectingId.value)
    }

    @Test
    fun shufflingStillShowsEveryPictureOnce() = runVmTest {
        val vm = LocalPhotosViewModel(library(), engine)
        vm.setShuffle(true)

        vm.startSlideshow()
        runCurrent()

        val shown = engine.deck.value.slides.map { it.backdropUrl }
        assertEquals(3, shown.toSet().size)
        vm.stopSlideshow()
        runCurrent()
    }
}
