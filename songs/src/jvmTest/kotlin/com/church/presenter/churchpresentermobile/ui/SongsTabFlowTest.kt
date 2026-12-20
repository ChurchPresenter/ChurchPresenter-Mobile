package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.church.presenter.churchpresentermobile.library.LibraryRepository
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.LocalSong
import com.church.presenter.churchpresentermobile.model.LocalSongSection
import com.church.presenter.churchpresentermobile.model.SectionType
import com.church.presenter.churchpresentermobile.model.Song
import com.church.presenter.churchpresentermobile.model.SongDetail
import com.church.presenter.churchpresentermobile.network.ServerEventService
import com.church.presenter.churchpresentermobile.network.SongCatalog
import com.church.presenter.churchpresentermobile.network.SongReader
import com.church.presenter.churchpresentermobile.network.SongService
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemoryFileStorage
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.mockClient
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import com.church.presenter.churchpresentermobile.viewmodel.SongsViewModel
import io.ktor.client.engine.mock.respond
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The Songs tab used end to end: every control pressed on screen, and what it did to the song. */
@OptIn(ExperimentalTestApi::class)
class SongsTabFlowTest {

    private val settings = AppSettings(InMemorySettingsStorage())
    private val grace = Song(id = 1, number = "42", title = "Amazing Grace", bookName = "Hymns")

    private val owner = object : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
    }

    /** A desktop that answers the song list with [lists] in turn, the last one for good. */
    private class Desktop(
        private val detail: Result<SongDetail>,
        private val lists: List<Result<List<Song>>>,
    ) : SongReader {
        var asked = 0

        override suspend fun getSongs(): Result<List<Song>> = lists[minOf(asked++, lists.lastIndex)]

        override suspend fun getSongDetail(number: String, bookName: String?, songId: Int, title: String?) = detail
    }

    private fun answering(song: Song) = listOf(Result.success(listOf(song)))

    private fun demoVm() = SongsViewModel(settings, ServerEventService(settings), isDemoMode = true)

    private fun vm(
        reader: SongReader,
        mode: AppMode = AppMode.REMOTE,
        library: LibraryRepository? = null,
    ): SongsViewModel {
        val sender = FakeWsSender()
        val modes = MutableStateFlow(mode)
        return SongsViewModel(
            appSettings = settings,
            eventService = ServerEventService(settings, modes),
            sender = sender,
            catalog = SongCatalog(modes, reader, library),
            serviceFactory = { SongService(it, sender, mockClient { respond("{}") }) },
        )
    }

    private fun hymn(number: String) = UiTags.songCard(number, "Hymnal")

    private fun ComposeUiTest.open(card: String) {
        awaitThat { exists(card) }
        click(card)
        awaitThat { exists(UiTags.verseCard(0)) }
    }

    @Composable
    private fun Tab(vm: SongsViewModel, onScheduleRefresh: () -> Unit = {}, twoPane: Boolean = false) = SongsTable(
        appSettings = settings,
        isDemoMode = true,
        settingsSaveToken = 0,
        onScheduleRefresh = onScheduleRefresh,
        twoPane = twoPane,
        providedViewModel = vm,
    )

    @Test
    fun theTabOnItsOwnPutsAVerseUpAndTakesItDown() = runComposeUiTest {
        showScreen {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                SongsTable(appSettings = settings, isDemoMode = true, settingsSaveToken = 0)
            }
        }
        open(hymn("1"))

        click(UiTags.FAB_CAST)
        click(UiTags.verseCard(0))
        awaitThat { exists(UiTags.verseLivePill(0)) }

        click(UiTags.FAB_CLEAR_DISPLAY)
        awaitThat { !exists(UiTags.verseLivePill(0)) }
    }

    @Test
    fun typingAndPickingASongbookNarrowTheList() = runComposeUiTest {
        val vm = demoVm()
        showScreen { Tab(vm) }
        awaitThat { exists(hymn("2")) }

        type(UiTags.SONGS_SEARCH, "Amazing")
        awaitThat { !exists(hymn("2")) }
        assertTrue(exists(hymn("1")))

        click(UiTags.SONGS_BOOK_FILTER)
        click(UiTags.bookOption("Hymnal"))
        awaitThat { vm.selectedBook.value == "Hymnal" }
    }

    @Test
    fun retryAsksTheDesktopAgain() = runComposeUiTest {
        val desktop = Desktop(
            Result.success(SongDetail(title = "Amazing Grace")),
            listOf(Result.failure(IllegalStateException("off")), Result.success(listOf(grace))),
        )
        val vm = vm(desktop)
        showScreen { Tab(vm) }
        awaitThat { exists(UiTags.SONGS_ERROR) }

        click(UiTags.SONGS_RETRY)

        awaitThat { exists(UiTags.songCard("42", "Hymns")) }
        assertFalse(exists(UiTags.SONGS_ERROR))
    }

    @Test
    fun addingToTheScheduleTellsWhoeverIsListeningNow() = runComposeUiTest {
        var before = 0
        var after = 0
        var listener by mutableStateOf<() -> Unit>({ before++ })
        val vm = demoVm()
        showScreen { Tab(vm, onScheduleRefresh = listener) }
        open(hymn("1"))

        listener = { after++ }
        waitForIdle()
        click(UiTags.FAB_ADD_TO_SCHEDULE)

        awaitThat { after == 1 }
        assertEquals(0, before)
    }

    @Test
    fun withNoRunningOrderOnThisDeviceAddingIsNotOffered() = runComposeUiTest {
        val library = LibraryRepository(InMemoryFileStorage()) { 0L }
        library.upsertSong(
            LocalSong(
                id = "a",
                number = "7",
                title = "Be Thou My Vision",
                sections = listOf(LocalSongSection(SectionType.VERSE, "Be thou my vision")),
            ),
        )
        val vm = vm(Desktop(Result.failure(IllegalStateException("off")), emptyList()), AppMode.STANDALONE, library)
        showScreen { Tab(vm) }
        awaitThat { vm.songs.value.isNotEmpty() }

        vm.openSongDetail(vm.songs.value.single())
        awaitThat { exists(UiTags.verseCard(0)) }

        assertFalse(exists(UiTags.FAB_ADD_TO_SCHEDULE))
        assertTrue(exists(UiTags.FAB_CAST))
    }

    @Test
    fun aSongWhoseWordsWillNotLoadSaysSoInPlaceOfThem() = runComposeUiTest {
        var title: String? = null
        val vm = vm(Desktop(Result.failure(IllegalStateException("no words")), answering(grace)))
        showScreen {
            SongsTable(
                appSettings = settings,
                settingsSaveToken = 0,
                onDetailChanged = { shown, _ -> title = shown },
                providedViewModel = vm,
            )
        }
        awaitThat { exists(UiTags.songCard("42", "Hymns")) }

        click(UiTags.songCard("42", "Hymns"))

        awaitThat { exists(UiTags.SONG_DETAIL_ERROR) }
        awaitThat { title == "#42 - Amazing Grace" }
    }

    @Test
    fun turningATabletKeepsTheSongOpenAndBringsTheListBesideIt() = runComposeUiTest {
        var twoPane by mutableStateOf(false)
        val vm = demoVm()
        showScreen { Box(Modifier.size(1200.dp, 800.dp)) { Tab(vm, twoPane = twoPane) } }
        open(hymn("1"))
        assertFalse(exists(hymn("2")), "a phone shows one at a time")

        twoPane = true
        awaitThat { exists(hymn("2")) }
        assertTrue(exists(UiTags.verseCard(0)))

        click(hymn("2"))
        awaitThat { vm.selectedSong.value?.title == "How Great Thou Art" }
        vm.dismissSongDetail()
        awaitThat { !exists(UiTags.verseCard(0)) }
        assertTrue(exists(hymn("1")))
    }

    @Test
    fun savingTheSettingsLoadsTheSongsAfreshAndDropsTheSearch() = runComposeUiTest {
        var token by mutableStateOf(0)
        val desktop = Desktop(Result.success(SongDetail(title = "Amazing Grace")), answering(grace))
        val vm = vm(desktop)
        showScreen { SongsTable(appSettings = settings, settingsSaveToken = token, providedViewModel = vm) }
        awaitThat { exists(UiTags.songCard("42", "Hymns")) }
        vm.setSearchQuery("nothing like this")
        awaitThat { !exists(UiTags.songCard("42", "Hymns")) }

        token = 1

        awaitThat { exists(UiTags.songCard("42", "Hymns")) }
        assertEquals(2, desktop.asked)
        assertEquals("", vm.searchQuery.value)
    }

    @Test
    fun changingTheThemeLeavesTheLiveVerseUp() = runComposeUiTest {
        var theme by mutableStateOf(ThemeMode.DARK)
        val vm = demoVm()
        setContent { AppTheme(themeMode = theme) { Tab(vm) } }
        open(hymn("1"))
        click(UiTags.FAB_CAST)
        click(UiTags.verseCard(0))
        awaitThat { exists(UiTags.verseLivePill(0)) }

        theme = ThemeMode.LIGHT
        waitForIdle()

        assertTrue(exists(UiTags.verseLivePill(0)))
        assertTrue(vm.isProjecting.value)
    }

    @Test
    fun onATabletTheListPaneCarriesTheMenuAndSettings() = runComposeUiTest {
        val pressed = mutableListOf<String>()
        val vm = demoVm()
        showScreen {
            SongsTable(
                appSettings = settings,
                isDemoMode = true,
                settingsSaveToken = 0,
                twoPane = true,
                onMenu = { pressed += "menu" },
                onSettings = { pressed += "settings" },
                pendingNavSongTitle = "How Great Thou Art",
                pendingNavSongBook = "Hymnal",
                providedViewModel = vm,
                modifier = Modifier.size(1200.dp, 800.dp),
            )
        }
        awaitThat { exists(UiTags.verseCard(0)) }
        assertEquals("How Great Thou Art", vm.selectedSong.value?.title)

        click(UiTags.HEADER_MENU)
        click(UiTags.HEADER_SETTINGS)

        assertEquals(listOf("menu", "settings"), pressed)
    }

    @Test
    fun backStillLeavesASongThatFailedAfterTheSettingsAreSaved() = runComposeUiTest {
        var token by mutableStateOf(0)
        var title: String? = "stale"
        var back: (() -> Unit)? = null
        val vm = vm(Desktop(Result.failure(IllegalStateException("no words")), answering(grace)))
        showScreen {
            SongsTable(
                appSettings = settings,
                settingsSaveToken = token,
                onDetailChanged = { shown, _ -> title = shown },
                onRegisterBackAction = { back = it },
                providedViewModel = vm,
            )
        }
        awaitThat { exists(UiTags.songCard("42", "Hymns")) }
        click(UiTags.songCard("42", "Hymns"))
        awaitThat { exists(UiTags.SONG_DETAIL_ERROR) }

        token = 1
        awaitThat { title == null }
        back?.invoke()

        awaitThat { exists(UiTags.songCard("42", "Hymns")) }
        awaitThat { back == null }
    }
}
