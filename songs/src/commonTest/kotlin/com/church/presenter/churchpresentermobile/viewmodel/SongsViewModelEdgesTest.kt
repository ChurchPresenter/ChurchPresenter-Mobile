package com.church.presenter.churchpresentermobile.viewmodel

import androidx.lifecycle.ViewModelStore
import com.church.presenter.churchpresentermobile.library.LibraryRepository
import com.church.presenter.churchpresentermobile.library.ServiceOrder
import com.church.presenter.churchpresentermobile.model.ApiException
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.LocalSong
import com.church.presenter.churchpresentermobile.model.LocalSongSection
import com.church.presenter.churchpresentermobile.model.SectionType
import com.church.presenter.churchpresentermobile.model.SlideEnvelope
import com.church.presenter.churchpresentermobile.model.Song
import com.church.presenter.churchpresentermobile.model.SongDetail
import com.church.presenter.churchpresentermobile.model.SongVerse
import com.church.presenter.churchpresentermobile.model.ToastEvent
import com.church.presenter.churchpresentermobile.network.ServerEventService
import com.church.presenter.churchpresentermobile.network.SongCatalog
import com.church.presenter.churchpresentermobile.network.SongReader
import com.church.presenter.churchpresentermobile.network.SongService
import com.church.presenter.churchpresentermobile.network.WsMessageType
import com.church.presenter.churchpresentermobile.network.WsSender
import com.church.presenter.churchpresentermobile.present.ProjectionRouter
import com.church.presenter.churchpresentermobile.present.SinkRegistry
import com.church.presenter.churchpresentermobile.present.StandaloneEngine
import com.church.presenter.churchpresentermobile.testutil.FakeOutputSink
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemoryFileStorage
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.mockClient
import com.church.presenter.churchpresentermobile.testutil.runVmTest
import com.church.presenter.churchpresentermobile.testutil.tearDown
import io.ktor.client.engine.mock.respond
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * [SongsViewModel] where the happy path does not go: a desktop slow to answer or
 * refusing, loads that overlap, a song asked for before the list arrives, and casting
 * standalone before anything is loaded. Driven by an in-memory [SongReader] and a
 * recording sender on virtual time, so each step lands exactly when the test says.
 */
class SongsViewModelEdgesTest {

    private val grace = Song(id = 1, number = "42", title = "Amazing Grace", bookName = "Hymns")
    private val graceDetail = SongDetail(
        number = "42",
        title = "Amazing Grace",
        verses = listOf(SongVerse(label = "Verse 1", lines = listOf("Amazing grace"))),
    )

    /** A desktop whose song list is whatever [answers] hands out, one per request, in order. */
    private class Desktop(vararg songs: List<Song>) : SongReader {
        val answers = ArrayDeque(songs.map { CompletableDeferred(Result.success(it)) })
        var asked = 0
        var detail: Result<SongDetail> = Result.failure(IllegalStateException("no detail"))

        override suspend fun getSongs(): Result<List<Song>> {
            asked++
            return (answers.removeFirstOrNull() ?: CompletableDeferred(Result.success(emptyList()))).await()
        }

        override suspend fun getSongDetail(number: String, bookName: String?, songId: Int, title: String?) = detail
    }

    /** A sender whose `project` waits on [answer], as a desktop with its approval prompt up does. */
    private class Prompting : WsSender {
        val answer = CompletableDeferred<Result<Unit>>()
        val sent = mutableListOf<String>()

        override suspend fun sendAction(type: String, payloadJson: String, fireAndForget: Boolean): Result<Unit> {
            sent += type
            return if (type == WsMessageType.PROJECT) answer.await() else Result.success(Unit)
        }
    }

    private fun remoteVm(
        desktop: Desktop,
        sender: WsSender = FakeWsSender(),
        mode: MutableStateFlow<AppMode> = MutableStateFlow(AppMode.REMOTE),
        library: LibraryRepository? = null,
    ): SongsViewModel {
        val settings = AppSettings(InMemorySettingsStorage())
        return SongsViewModel(
            appSettings = settings,
            eventService = ServerEventService(settings),
            isDemoMode = false,
            sender = sender,
            catalog = SongCatalog(mode, desktop, library, work = Dispatchers.Main),
            serviceFactory = { SongService(it, sender, mockClient { respond("{}") }) },
        )
    }

    private fun desktopWithGrace() = Desktop(listOf(grace)).apply { detail = Result.success(graceDetail) }

    private fun TestScope.openGrace(vm: SongsViewModel) {
        advanceUntilIdle()
        vm.openSongDetail(vm.songs.value.single())
        advanceUntilIdle()
    }

    // ── Go live ──────────────────────────────────────────────────────────

    @Test
    fun `a go live the desktop is slow to answer says it is waiting`() = runVmTest {
        val sender = Prompting()
        val vm = remoteVm(desktopWithGrace(), sender)
        try {
            openGrace(vm)

            vm.toggleProjecting()
            runCurrent()
            assertNull(vm.toastEvent.value, "an answer that comes at once needs no waiting message")
            advanceTimeBy(SLOW_REQUEST_MS + 1)

            assertEquals(ToastEvent.WaitingForDesktop, vm.toastEvent.value)

            sender.answer.complete(Result.success(Unit))
            advanceUntilIdle()
            assertEquals(ToastEvent.SongLive, vm.toastEvent.value)
            assertTrue(vm.isProjecting.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a go live the operator denies drops back and says so`() = runVmTest {
        val sender = FakeWsSender()
        val vm = remoteVm(desktopWithGrace(), sender)
        try {
            openGrace(vm)
            sender.failWith(ApiException(403, "denied"))

            vm.toggleProjecting()
            advanceUntilIdle()

            assertEquals(ToastEvent.RequestDenied, vm.toastEvent.value)
            assertFalse(vm.isProjecting.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a go live that never reached the desktop says it failed`() = runVmTest {
        val sender = FakeWsSender()
        val vm = remoteVm(desktopWithGrace(), sender)
        try {
            openGrace(vm)
            sender.failWith(IllegalStateException("socket closed"))

            vm.toggleProjecting()
            advanceUntilIdle()

            assertIs<ToastEvent.FailedToProject>(vm.toastEvent.value)
            assertFalse(vm.isProjecting.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `the desktop not hearing which song is open is reported but the lyrics stay`() = runVmTest {
        val sender = FakeWsSender()
        sender.failWith(IllegalStateException("socket closed"))
        val vm = remoteVm(desktopWithGrace(), sender)
        try {
            openGrace(vm)

            assertEquals(WsMessageType.SELECT_SONG, sender.lastType)
            assertNotNull(vm.error.value)
            assertNotNull(vm.songDetail.value, "the lyrics loaded; only the notification failed")
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `after the settings are saved a verse tap sends nothing for a song no longer open`() = runVmTest {
        val sender = FakeWsSender()
        val vm = remoteVm(desktopWithGrace(), sender)
        try {
            openGrace(vm)
            vm.toggleProjecting()
            advanceUntilIdle()

            vm.onSettingsSaved(settingsSaveToken = 1)
            advanceUntilIdle()
            val before = sender.calls.size
            vm.selectVerse(1)
            advanceUntilIdle()

            assertEquals(before, sender.calls.size, "no section is sent without a song to send it for")
        } finally {
            tearDown(vm)
        }
    }

    // ── Loading ──────────────────────────────────────────────────────────

    @Test
    fun `a song asked for before the list arrives opens once it does`() = runVmTest {
        val desktop = desktopWithGrace()
        val answer = CompletableDeferred<Result<List<Song>>>()
        desktop.answers.clear()
        desktop.answers.addLast(answer)
        val vm = remoteVm(desktop)
        try {
            runCurrent()
            vm.openSongByTitle("amazing grace", "Hymns")
            assertNull(vm.selectedSong.value, "nothing to match against yet")

            answer.complete(Result.success(listOf(grace)))
            advanceUntilIdle()

            assertEquals(grace, vm.selectedSong.value)
            assertNotNull(vm.songDetail.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `when two loads overlap only the newer answer is shown`() = runVmTest {
        val older = Song(number = "1", title = "Older")
        val newer = Song(number = "2", title = "Newer")
        val desktop = Desktop(listOf(grace))
        val vm = remoteVm(desktop)
        try {
            advanceUntilIdle()
            val slow = CompletableDeferred<Result<List<Song>>>()
            desktop.answers.addLast(slow)
            desktop.answers.addLast(CompletableDeferred(Result.success(listOf(newer))))

            vm.refresh()
            runCurrent()
            // Asked again while the refresh is out: the list on screen is not
            // trusted as loaded, so this goes back to the desktop too.
            vm.loadSongs()
            advanceUntilIdle()
            assertEquals(listOf("Newer"), vm.songs.value.map { it.title })

            slow.complete(Result.success(listOf(older)))
            advanceUntilIdle()

            assertEquals(3, desktop.asked)
            assertEquals(listOf("Newer"), vm.songs.value.map { it.title }, "the late answer is discarded")
            assertFalse(vm.isLoading.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `leaving standalone asks the desktop for its songs again`() = runVmTest {
        val mode = MutableStateFlow(AppMode.STANDALONE)
        val desktop = Desktop(listOf(grace))
        val vm = remoteVm(desktop, mode = mode, library = library())
        try {
            advanceUntilIdle()
            assertEquals(0, desktop.asked, "standalone reads the library")

            mode.value = AppMode.REMOTE
            advanceUntilIdle()

            assertEquals(1, desktop.asked)
            assertEquals(listOf("Amazing Grace"), vm.songs.value.map { it.title })
        } finally {
            tearDown(vm)
        }
    }

    // ── Search ───────────────────────────────────────────────────────────

    @Test
    fun `a number search matches by number and falls back to the title`() = runVmTest {
        val desktop = Desktop(
            listOf(
                Song(number = "120", title = "Grace"),
                Song(number = "A12", title = "Psalm"),
                Song(number = "7", title = "Song 12 of joy"),
            ),
        )
        val vm = remoteVm(desktop)
        try {
            advanceUntilIdle()

            vm.setSearchQuery("12")
            advanceUntilIdle()
            assertEquals(listOf("120", "7"), vm.songs.value.map { it.number })

            vm.setSearchQuery("a1")
            advanceUntilIdle()
            assertEquals(listOf("A12"), vm.songs.value.map { it.number }, "a lettered number matches as typed")
        } finally {
            tearDown(vm)
        }
    }

    // ── Standalone ───────────────────────────────────────────────────────

    private fun localSong() = LocalSong(
        id = "a",
        number = "42",
        title = "Amazing Grace",
        sections = listOf(
            LocalSongSection(SectionType.VERSE, "first"),
            LocalSongSection(SectionType.VERSE, "second"),
        ),
    )

    private fun library() = LibraryRepository(InMemoryFileStorage()) { 0L }.apply { upsertSong(localSong()) }

    /** Standalone, with this device as the screen. */
    private class OnDevice(library: LibraryRepository) {
        val published = mutableListOf<SlideEnvelope>()
        val engine: StandaloneEngine
        val vm: SongsViewModel

        init {
            val registry = SinkRegistry()
            registry.register(FakeOutputSink())
            val mode = MutableStateFlow(AppMode.STANDALONE)
            engine = StandaloneEngine(mode, registry) { published += it }
            val settings = AppSettings(InMemorySettingsStorage())
            vm = SongsViewModel(
                appSettings = settings,
                eventService = ServerEventService(settings, mode),
                isDemoMode = false,
                sender = ProjectionRouter(mode, FakeWsSender(), engine),
                presenter = engine,
                service = ServiceOrder(library),
                catalog = SongCatalog(mode, Desktop(), library, work = Dispatchers.Main),
            )
        }

        val lastBody: String? get() = published.lastOrNull()?.slide?.body
    }

    @Test
    fun `casting before the song has loaded puts nothing up`() = runVmTest {
        val d = OnDevice(library())
        try {
            advanceUntilIdle()

            d.vm.toggleProjecting()
            advanceUntilIdle()

            assertTrue(d.published.isEmpty())
            assertFalse(d.vm.isProjecting.value)
            assertNull(d.vm.toastEvent.value)
        } finally {
            tearDown(d.vm)
        }
    }

    @Test
    fun `casting again goes back to the verse the operator was on`() = runVmTest {
        val d = OnDevice(library())
        try {
            advanceUntilIdle()
            d.vm.openSongDetail(d.vm.songs.value.single())
            advanceUntilIdle()
            d.vm.toggleProjecting()
            d.vm.selectVerse(1)
            advanceUntilIdle()
            assertEquals("second", d.lastBody)

            d.vm.toggleProjecting()
            advanceUntilIdle()

            assertEquals("second", d.lastBody, "not back to the first verse")
            assertEquals(1, d.engine.index.value)
        } finally {
            tearDown(d.vm)
        }
    }

    @Test
    fun `a demo song is ready on this device's screen as soon as it is opened`() = runVmTest {
        val settings = AppSettings(InMemorySettingsStorage())
        val engine = StandaloneEngine(MutableStateFlow(AppMode.STANDALONE), SinkRegistry(), publish = {})
        val vm = SongsViewModel(settings, ServerEventService(settings), isDemoMode = true, presenter = engine)
        try {
            advanceUntilIdle()

            vm.openSongDetail(vm.songs.value.first())

            assertTrue(engine.deck.value.slides.isNotEmpty(), "the deck is loaded for the cast button")
        } finally {
            tearDown(vm)
        }
    }

    // ── A desktop that takes a moment over everything ────────────────────

    /** Answers every action a moment later, with [result]. */
    private class Slow(private val result: Result<Unit> = Result.success(Unit)) : WsSender {
        val sent = mutableListOf<String>()

        override suspend fun sendAction(type: String, payloadJson: String, fireAndForget: Boolean): Result<Unit> {
            delay(10)
            sent += type
            return result
        }
    }

    @Test
    fun `a slow desktop still gets every action in the order it was pressed`() = runVmTest {
        val sender = Slow()
        val vm = remoteVm(desktopWithGrace(), sender)
        try {
            openGrace(vm)
            vm.toggleProjecting()
            advanceUntilIdle()
            vm.selectVerse(0)
            advanceUntilIdle()
            vm.toggleProjecting()
            advanceUntilIdle()
            vm.clearDisplay()
            advanceUntilIdle()
            vm.addSongToSchedule()
            advanceUntilIdle()

            assertEquals(
                listOf(
                    WsMessageType.SELECT_SONG,
                    WsMessageType.PROJECT,
                    WsMessageType.SELECT_SONG_SECTION,
                    WsMessageType.CLEAR,
                    WsMessageType.CLEAR,
                    WsMessageType.ADD_TO_SCHEDULE,
                ),
                sender.sent,
            )
            assertEquals(ToastEvent.SongAddedToSchedule("Amazing Grace"), vm.toastEvent.value)
            assertFalse(vm.isProjecting.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a slow desktop that refuses everything leaves nothing shown as live`() = runVmTest {
        val vm = remoteVm(desktopWithGrace(), Slow(Result.failure(ApiException(403, "denied"))))
        try {
            openGrace(vm)
            vm.toggleProjecting()
            vm.selectVerse(0)
            advanceUntilIdle()
            assertEquals(ToastEvent.RequestDenied, vm.toastEvent.value)
            assertFalse(vm.isProjecting.value)

            vm.toastShown()
            vm.clearDisplay()
            vm.addSongToSchedule()
            advanceUntilIdle()
            assertEquals(ToastEvent.RequestDenied, vm.toastEvent.value)
            assertFalse(vm.scheduleAdded.value)
        } finally {
            tearDown(vm)
        }
    }

    // ── Standalone with a piece missing ──────────────────────────────────

    @Test
    fun `standalone with no screen engine or order hands the action to the sender`() = runVmTest {
        val sender = FakeWsSender()
        val vm = remoteVm(Desktop(), sender, MutableStateFlow(AppMode.STANDALONE), library())
        try {
            openGrace(vm)

            vm.toggleProjecting()
            vm.addSongToSchedule()
            advanceUntilIdle()

            val sent = sender.calls.map { it.first }
            assertTrue(WsMessageType.PROJECT in sent, "$sent")
            assertTrue(WsMessageType.ADD_TO_SCHEDULE in sent, "$sent")
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a song asked for by songbook opens even from a list that names none`() = runVmTest {
        val unnamed = grace.copy(bookName = null)
        val vm = remoteVm(Desktop(listOf(unnamed)).apply { detail = Result.success(graceDetail) })
        try {
            advanceUntilIdle()
            vm.openSongByTitle("Amazing Grace", "Hymns")
            advanceUntilIdle()

            assertEquals(unnamed, vm.selectedSong.value)
            assertTrue(vm.availableBooks.value.isEmpty())
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `leaving the tab for good stops its work`() = runVmTest {
        val desktop = desktopWithGrace()
        val mode = MutableStateFlow(AppMode.REMOTE)
        val vm = remoteVm(desktop, mode = mode, library = library())
        advanceUntilIdle()

        ViewModelStore().apply { put("songs", vm) }.clear()
        mode.value = AppMode.STANDALONE
        advanceUntilIdle()

        assertEquals(listOf(grace), vm.songs.value, "nothing reloads once it is gone")
        assertEquals(1, desktop.asked)
    }
}
