package com.church.presenter.churchpresentermobile.viewmodel

import com.church.presenter.churchpresentermobile.library.LibraryRepository
import com.church.presenter.churchpresentermobile.library.LocalBibleRepository
import com.church.presenter.churchpresentermobile.library.ServiceOrder
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.BibleBook
import com.church.presenter.churchpresentermobile.model.BibleVerse
import com.church.presenter.churchpresentermobile.model.SetlistEntryType
import com.church.presenter.churchpresentermobile.model.SlideDeckBuilder
import com.church.presenter.churchpresentermobile.network.BibleCatalog
import com.church.presenter.churchpresentermobile.network.BibleReader
import com.church.presenter.churchpresentermobile.present.SinkRegistry
import com.church.presenter.churchpresentermobile.present.StandaloneEngine
import com.church.presenter.churchpresentermobile.testutil.FakeOutputSink
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemoryFileStorage
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.runVmTest
import com.church.presenter.churchpresentermobile.testutil.tearDown
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Standalone has no Bible: the text lives on a desktop and none is bundled on
 * the device. The tab must therefore say so quietly rather than firing a request
 * at a machine that isn't there and rendering the timeout as an error.
 */
class BibleViewModelStandaloneTest {

    private fun vm(mode: AppMode) = BibleViewModel(
        appSettings = AppSettings(InMemorySettingsStorage()),
        eventService = FakeWsSender(),
        isDemoMode = false,
        presenter = null,
        mode = MutableStateFlow(mode),
    )

    @Test
    fun standaloneLoadsNothingAndReportsNoError() = runVmTest {
        val vm = vm(AppMode.STANDALONE)
        advanceUntilIdle()

        assertTrue(vm.books.value.isEmpty())
        assertNull(vm.error.value, "an absent computer is not an error the operator can fix")
        assertFalse(vm.isLoading.value, "nothing is loading, so nothing may spin")
        assertTrue(vm.hasNoLocalBibles.value)
    }

    @Test
    fun refreshInStandaloneStaysQuiet() = runVmTest {
        val vm = vm(AppMode.STANDALONE)
        advanceUntilIdle()

        vm.refresh()
        advanceUntilIdle()

        assertNull(vm.error.value)
        assertTrue(vm.books.value.isEmpty())
    }

    @Test
    fun remoteModeStillReportsThatBiblesExist() = runVmTest {
        val vm = vm(AppMode.REMOTE)
        advanceUntilIdle()

        assertFalse(vm.hasNoLocalBibles.value)
    }

    // ── The tab that stayed empty ────────────────────────────────────────────

    @Test
    fun standaloneAddsVersesToTheRunningOrderOnThisDevice() = runVmTest {
        // There is no desktop to send them to: this used to go nowhere.
        val bibles = LocalBibleRepository(InMemoryFileStorage()) { 1_700_000_000_000 }
        bibles.install("en_KJV.spb", module("King James Version"))
        val mode = MutableStateFlow(AppMode.STANDALONE)
        val sender = FakeWsSender()
        val order = ServiceOrder(LibraryRepository(InMemoryFileStorage()) { 1_700_000_000_000 })
        val vm = BibleViewModel(
            appSettings = AppSettings(InMemorySettingsStorage()),
            eventService = sender,
            isDemoMode = false,
            presenter = null,
            mode = mode,
            catalog = BibleCatalog(mode, SlowlyTimingOutReader(), bibles, work = Dispatchers.Unconfined),
            service = order,
        )
        advanceUntilIdle()
        vm.selectBook(vm.books.value.first())
        advanceUntilIdle()
        vm.selectChapter(1)
        advanceUntilIdle()
        vm.toggleVerseSelection(0)

        vm.addToSchedule()
        advanceUntilIdle()

        val entry = order.current.single()
        assertEquals(SetlistEntryType.BIBLE, entry.type)
        assertEquals("Genesis 1:1", entry.title)
        assertEquals("Genesis:1:1", entry.reference)
    }

    @Test
    fun aVerseAfterALongOneIsStillTheOneProjected() = runVmTest {
        // The long verse takes two slides, so verse and slide numbers stop matching.
        val bibles = LocalBibleRepository(InMemoryFileStorage()) { 1_700_000_000_000 }
        bibles.install(
            "en_KJV.spb",
            module("King James Version").replace("In the beginning", "In the beginning, ".repeat(15)),
        )
        val mode = MutableStateFlow(AppMode.STANDALONE)
        val engine = StandaloneEngine(mode, SinkRegistry())
        val vm = BibleViewModel(
            appSettings = AppSettings(InMemorySettingsStorage()),
            eventService = FakeWsSender(),
            isDemoMode = false,
            presenter = engine,
            mode = mode,
            catalog = BibleCatalog(mode, SlowlyTimingOutReader(), bibles, work = Dispatchers.Unconfined),
        )
        try {
            advanceUntilIdle()
            vm.selectBook(vm.books.value.first())
            vm.selectChapter(1)
            advanceUntilIdle()

            vm.toggleVerseSelection(1)
            vm.toggleProjecting()
            advanceUntilIdle()
            assertEquals("Genesis 1:2", engine.currentSlide.value.reference)

            vm.toggleVerseSelection(0)
            advanceUntilIdle()
            assertEquals("Genesis 1:1 (1/2)", engine.currentSlide.value.reference)

            vm.toggleVerseSelection(1)
            advanceUntilIdle()
            assertEquals("Genesis 1:2", engine.currentSlide.value.reference)
        } finally {
            tearDown(vm)
        }
    }

    // ── Choosing a half of a long verse ──────────────────────────────────────

    /** Genesis 1 with verse 1 long enough to take two slides, on a live engine. */
    private suspend fun kotlinx.coroutines.test.TestScope.splitChapter(): Pair<BibleViewModel, StandaloneEngine> {
        val bibles = LocalBibleRepository(InMemoryFileStorage()) { 1_700_000_000_000 }
        bibles.install(
            "en_KJV.spb",
            module("King James Version").replace("In the beginning", "In the beginning, ".repeat(15)),
        )
        val mode = MutableStateFlow(AppMode.STANDALONE)
        val engine = StandaloneEngine(mode, SinkRegistry())
        val vm = BibleViewModel(
            appSettings = AppSettings(InMemorySettingsStorage()),
            eventService = FakeWsSender(),
            isDemoMode = false,
            presenter = engine,
            mode = mode,
            catalog = BibleCatalog(mode, SlowlyTimingOutReader(), bibles, work = Dispatchers.Unconfined),
        )
        advanceUntilIdle()
        vm.selectBook(vm.books.value.first())
        vm.selectChapter(1)
        advanceUntilIdle()
        return vm to engine
    }

    @Test
    fun theSecondHalfTappedIsTheOneThatGoesLive() = runVmTest {
        val (vm, engine) = splitChapter()
        try {
            vm.selectVerseHalf(0, 1)
            vm.toggleProjecting()
            advanceUntilIdle()

            assertEquals("Genesis 1:1 (2/2)", engine.currentSlide.value.reference)
            assertEquals(1, vm.projectedHalf.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun theOtherHalfOfALiveVerseMovesTheScreenWithoutDeselecting() = runVmTest {
        val (vm, engine) = splitChapter()
        try {
            vm.selectVerseHalf(0, 0)
            vm.toggleProjecting()
            advanceUntilIdle()
            assertEquals("Genesis 1:1 (1/2)", engine.currentSlide.value.reference)

            vm.selectVerseHalf(0, 1)
            advanceUntilIdle()

            assertEquals("Genesis 1:1 (2/2)", engine.currentSlide.value.reference)
            assertTrue(0 in vm.selectedVerseIndices.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun theOtherHalfOfASelectedVerseIsChosenBeforeGoingLive() = runVmTest {
        val (vm, engine) = splitChapter()
        try {
            vm.selectVerseHalf(0, 0)
            vm.selectVerseHalf(0, 1)
            assertTrue(0 in vm.selectedVerseIndices.value, "switching halves keeps the verse selected")

            vm.toggleProjecting()
            advanceUntilIdle()

            assertEquals("Genesis 1:1 (2/2)", engine.currentSlide.value.reference)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun tappingTheChosenHalfAgainDeselectsTheVerse() = runVmTest {
        val (vm, _) = splitChapter()
        try {
            vm.selectVerseHalf(0, 1)
            assertTrue(0 in vm.selectedVerseIndices.value)

            vm.selectVerseHalf(0, 1)

            assertFalse(0 in vm.selectedVerseIndices.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun aHalfTappedOnAnotherVerseDoesNotCarryOver() = runVmTest {
        val (vm, engine) = splitChapter()
        try {
            vm.selectVerseHalf(0, 1)
            vm.toggleVerseSelection(0)
            vm.toggleVerseSelection(1)
            vm.toggleProjecting()
            advanceUntilIdle()

            assertEquals("Genesis 1:2", engine.currentSlide.value.reference)
            assertEquals(0, vm.projectedHalf.value)
        } finally {
            tearDown(vm)
        }
    }

    // ── A screen changed from outside this tab ───────────────────────────────

    private fun liveOnVerseTwo(test: (BibleViewModel, StandaloneEngine, () -> Unit) -> Unit) = runVmTest {
        val (vm, engine) = splitChapter()
        try {
            vm.toggleVerseSelection(1)
            vm.toggleProjecting()
            advanceUntilIdle()
            test(vm, engine) { advanceUntilIdle() }
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun aVerseTappedAfterTheLiveViewClearedGoesUp() = liveOnVerseTwo { vm, engine, settle ->
        engine.clear()

        vm.selectVerseHalf(0, 1)
        settle()

        assertEquals("Genesis 1:1 (2/2)", engine.currentSlide.value.reference)
        assertFalse(engine.deck.value.isEmpty, "the live bar is drawn only while a deck is loaded")
    }

    @Test
    fun aVerseTappedAfterAnotherTabPresentedReplacesIt() = liveOnVerseTwo { vm, engine, settle ->
        engine.setDeck(SlideDeckBuilder.fromAnnouncement(text = "Welcome", title = null, id = "a"))
        engine.setLive(false)

        vm.toggleVerseSelection(1)
        settle()

        assertEquals("Genesis 1:2", engine.currentSlide.value.reference)
        assertFalse(engine.currentSlide.value.isHidden)
    }

    @Test
    fun goLiveShowsTheVerseOnAnOutputTakenOffAir() = liveOnVerseTwo { vm, engine, settle ->
        engine.setLive(false)

        vm.toggleProjecting()
        settle()

        assertFalse(engine.currentSlide.value.isHidden)
    }

    @Test
    fun aVerseTappedWhileHeldOffAirStaysHeld() = liveOnVerseTwo { vm, engine, settle ->
        engine.setLive(false)

        vm.selectVerseHalf(0, 0)
        settle()

        assertEquals("Genesis 1:1 (1/2)", engine.currentSlide.value.reference)
        assertTrue(engine.currentSlide.value.isHidden)
    }

    @Test
    fun pickingAVerseAfterClearingLoadsTheChapterWithoutShowingIt() = liveOnVerseTwo { vm, engine, settle ->
        vm.clearDisplay()
        engine.clear()
        settle()

        vm.selectVerseHalf(0, 0)
        settle()

        assertFalse(engine.deck.value.isEmpty)
        assertEquals("", engine.currentSlide.value.body)
    }

    @Test
    fun steppingWithTheLiveBarMovesTheMarkedVerse() = liveOnVerseTwo { vm, engine, settle ->
        engine.previous()
        settle()

        assertEquals(0, vm.projectedVerseIndex.value)
        assertEquals(1, vm.projectedHalf.value)
        assertEquals(setOf(0), vm.selectedVerseIndices.value)
        assertEquals(0 to 1, vm.chosenHalf.value)
    }

    @Test
    fun steppingWhilePickingSeveralKeepsWhatWasPicked() = liveOnVerseTwo { vm, engine, settle ->
        vm.toggleMultiSelectMode()
        val picked = vm.selectedVerseIndices.value

        engine.previous()
        settle()

        assertEquals(0, vm.projectedVerseIndex.value)
        assertEquals(picked, vm.selectedVerseIndices.value)
    }

    @Test
    fun steppingBetweenTheHalvesOfAVerseKeepsItMarked() = liveOnVerseTwo { vm, engine, settle ->
        engine.previous()
        settle()

        engine.previous()
        settle()

        assertEquals("Genesis 1:1 (1/2)", engine.currentSlide.value.reference)
        assertEquals(0, vm.projectedVerseIndex.value)
        assertEquals(0, vm.projectedHalf.value)
    }

    @Test
    fun anotherTabsSlidesDoNotMoveTheMark() = liveOnVerseTwo { vm, engine, settle ->
        engine.setDeck(SlideDeckBuilder.fromAnnouncement(text = "Welcome", title = null, id = "a"))
        settle()

        assertEquals(setOf(1), vm.selectedVerseIndices.value)
    }

    @Test
    fun steppingAChapterThatIsNotLiveMarksNothing() = runVmTest {
        val (vm, engine) = splitChapter()
        try {
            engine.showSlide(2)
            advanceUntilIdle()

            assertNull(vm.projectedVerseIndex.value)
            assertEquals(emptySet(), vm.selectedVerseIndices.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun whilePickingSeveralEitherHalfTakesTheVerseOut() = runVmTest {
        val (vm, _) = splitChapter()
        try {
            vm.toggleMultiSelectMode()
            vm.selectVerseHalf(0, 0)
            vm.selectVerseHalf(0, 1)

            assertEquals(emptySet(), vm.selectedVerseIndices.value)
        } finally {
            tearDown(vm)
        }
    }

    private fun module(title: String) = """
        ##Title: $title
        1 Genesis 50
        -----
        B001C001V001 1 1 1 In the beginning God created the heavens and the earth.
        B001C001V002 1 1 2 Now the earth was formless and void.
    """.trimIndent()

    /** Fails only after [delayMs], the way a real connect timeout does. */
    private class SlowlyTimingOutReader(private val delayMs: Long = 10_000) : BibleReader {
        override suspend fun getBooks(): Result<List<BibleBook>> {
            delay(delayMs)
            return Result.failure(Exception("Connect timeout has expired [url=http://192.168.1.100:8765]"))
        }

        override suspend fun getChapter(bookNumber: Int, chapter: Int): Result<List<BibleVerse>> {
            delay(delayMs)
            return Result.failure(Exception("Connect timeout has expired"))
        }
    }

    @Test
    fun installingATranslationFillsTheTabWithoutASwitchAway() = runVmTest {
        // Reported from a real phone: the download said "installed 1, failed 0",
        // and the tab still read "No Bible books available" until the operator
        // switched tabs and came back. Nothing re-ran the load.
        val bibles = LocalBibleRepository(InMemoryFileStorage()) { 1_700_000_000_000 }
        val mode = MutableStateFlow(AppMode.STANDALONE)
        val settings = AppSettings(InMemorySettingsStorage())
        val vm = BibleViewModel(
            appSettings = settings,
            eventService = FakeWsSender(),
            isDemoMode = false,
            presenter = null,
            mode = mode,
            catalog = BibleCatalog(mode, SlowlyTimingOutReader(), bibles, work = Dispatchers.Unconfined),
        )
        advanceUntilIdle()
        assertTrue(vm.books.value.isEmpty(), "nothing is installed yet")

        bibles.install("en_KJV.spb", module("King James Version"))
        advanceUntilIdle()

        assertEquals(listOf("Genesis"), vm.books.value.map { it.name })
        assertNull(vm.error.value)
    }

    @Test
    fun theStaleServerErrorGoesWhenATranslationArrives() = runVmTest {
        // The exact journey that was reported. On a first launch the tab is
        // built before the mode picker is answered, so it asks the default
        // desktop address; with nothing downloaded yet there is no local copy to
        // fall back on, and the timeout becomes a banner. Downloading a
        // translation is the moment that banner stops being true.
        val bibles = LocalBibleRepository(InMemoryFileStorage()) { 1_700_000_000_000 }
        val mode = MutableStateFlow(AppMode.REMOTE)
        val vm = BibleViewModel(
            appSettings = AppSettings(InMemorySettingsStorage()),
            eventService = FakeWsSender(),
            isDemoMode = false,
            presenter = null,
            mode = mode,
            catalog = BibleCatalog(mode, SlowlyTimingOutReader(), bibles, work = Dispatchers.Unconfined),
        )
        advanceUntilIdle()
        assertNotNull(vm.error.value, "nothing installed and no computer: the banner is honest here")

        mode.value = AppMode.STANDALONE
        bibles.install("en_KJV.spb", module("King James Version"))
        advanceUntilIdle()

        assertEquals(listOf("Genesis"), vm.books.value.map { it.name })
        assertNull(vm.error.value, "the banner outlived the thing it described")
        assertFalse(vm.isLoading.value)
    }

    // ── Projecting on the device's own screen ────────────────────────────
    //
    // Standalone: the phone drives the output, so casting means "put the selected
    // verses on the sink" rather than asking a desktop to. There is no toggle —
    // stopping is the Clear Display button.

    private class LocalFixture {
        val bibles = LocalBibleRepository(InMemoryFileStorage()) { 1_700_000_000_000 }
        val mode = MutableStateFlow(AppMode.STANDALONE)
        val registry = SinkRegistry()
        val sink = FakeOutputSink()
        val engine = StandaloneEngine(mode, registry) { }
        val viewModel: BibleViewModel

        init {
            registry.register(sink)
            viewModel = BibleViewModel(
                appSettings = AppSettings(InMemorySettingsStorage()),
                eventService = FakeWsSender(),
                isDemoMode = false,
                presenter = engine,
                mode = mode,
                catalog = BibleCatalog(mode, SlowlyTimingOutReader(), bibles, work = Dispatchers.Unconfined),
            )
        }
    }

    private fun localModule() = """
        ##Title: King James Version
        1 Genesis 50
        -----
        B001C001V001 1 1 1 In the beginning God created the heavens and the earth.
        B001C001V002 1 1 2 Now the earth was formless and void.
        B001C001V003 1 1 3 And God said, Let there be light.
    """.trimIndent()

    @Test
    fun projectingWithNoVerseSelectedAsksForOne() = runVmTest {
        val f = LocalFixture()
        try {
            f.bibles.install("en_KJV.spb", localModule())
            advanceUntilIdle()
            f.viewModel.selectBook(f.viewModel.books.value.first())
            f.viewModel.selectChapter(1)
            advanceUntilIdle()

            f.viewModel.toggleProjecting()
            advanceUntilIdle()

            assertFalse(f.viewModel.isProjecting.value)
            assertTrue(f.sink.rendered.isEmpty(), "nothing should reach the screen")
        } finally {
            tearDown(f.viewModel)
        }
    }

    @Test
    fun projectingSendsTheSelectedVerseToTheDeviceScreen() = runVmTest {
        val f = LocalFixture()
        try {
            f.bibles.install("en_KJV.spb", localModule())
            advanceUntilIdle()
            f.viewModel.selectBook(f.viewModel.books.value.first())
            f.viewModel.selectChapter(1)
            advanceUntilIdle()
            f.viewModel.toggleVerseSelection(1)

            f.viewModel.toggleProjecting()
            advanceUntilIdle()

            assertTrue(f.viewModel.isProjecting.value)
            assertEquals(1, f.viewModel.projectedVerseIndex.value)
            assertTrue(f.sink.rendered.isNotEmpty(), "the verse should have reached the sink")
        } finally {
            tearDown(f.viewModel)
        }
    }

    @Test
    fun theLowestSelectedVerseIsTheOneShownFirst() = runVmTest {
        // A multi-verse selection projects as a run starting at its first verse,
        // whatever order the user tapped them in.
        val f = LocalFixture()
        try {
            f.bibles.install("en_KJV.spb", localModule())
            advanceUntilIdle()
            f.viewModel.selectBook(f.viewModel.books.value.first())
            f.viewModel.selectChapter(1)
            advanceUntilIdle()
            f.viewModel.toggleMultiSelectMode()
            f.viewModel.toggleVerseSelection(2)
            f.viewModel.toggleVerseSelection(0)

            f.viewModel.toggleProjecting()
            advanceUntilIdle()

            assertEquals(0, f.viewModel.projectedVerseIndex.value)
        } finally {
            tearDown(f.viewModel)
        }
    }

    @Test
    fun castingAgainReprojectsRatherThanClearing() = runVmTest {
        // The bug this guards: cast used to flip a ViewModel-local flag the engine
        // knew nothing about, so returning to an open chapter and pressing cast
        // cleared the screen — and every press after that showed nothing.
        val f = LocalFixture()
        try {
            f.bibles.install("en_KJV.spb", localModule())
            advanceUntilIdle()
            f.viewModel.selectBook(f.viewModel.books.value.first())
            f.viewModel.selectChapter(1)
            advanceUntilIdle()
            f.viewModel.toggleVerseSelection(0)
            f.viewModel.toggleProjecting()
            advanceUntilIdle()

            f.viewModel.toggleProjecting()
            advanceUntilIdle()

            assertTrue(f.viewModel.isProjecting.value, "a second cast must still be projecting")
            assertEquals(0, f.viewModel.projectedVerseIndex.value)
        } finally {
            tearDown(f.viewModel)
        }
    }
}
