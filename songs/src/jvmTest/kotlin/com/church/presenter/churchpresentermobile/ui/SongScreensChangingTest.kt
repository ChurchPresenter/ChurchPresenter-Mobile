package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.SyncRequestHandler
import com.church.presenter.churchpresentermobile.TabNavigationHandler
import com.church.presenter.churchpresentermobile.model.AppTab
import com.church.presenter.churchpresentermobile.model.Song
import com.church.presenter.churchpresentermobile.model.SongDetail
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.empty_action_get_songs
import com.church.presenter.churchpresentermobile.strings.empty_action_write_song
import com.church.presenter.churchpresentermobile.ui.library.SyncSection
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import org.jetbrains.compose.resources.stringResource
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The list and the open song while what they show changes under the operator. */
@OptIn(ExperimentalTestApi::class)
class SongScreensChangingTest {

    @AfterTest
    fun nothingLeftAsked() {
        SyncRequestHandler.consume()
        TabNavigationHandler.consume()
    }

    @Test
    fun theLiveMarkFollowsTheVerseAndComesOffWhenProjectionStops() = runComposeUiTest {
        var selected by mutableStateOf<Int?>(0)
        var projecting by mutableStateOf(true)
        var theme by mutableStateOf(ThemeMode.DARK)
        var detail by mutableStateOf<SongDetail?>(amazingGrace)
        setContent {
            AppTheme(themeMode = theme) {
                SongDetailScreen(
                    detail = detail,
                    isLoading = false,
                    error = null,
                    selectedVerseIndex = selected,
                    isProjecting = projecting,
                    onVerseSelected = { selected = it },
                    onToggleProjecting = {},
                )
            }
        }
        assertTrue(exists(UiTags.verseLivePill(0)))

        click(UiTags.verseCard(2))
        awaitThat { exists(UiTags.verseLivePill(2)) }
        assertFalse(exists(UiTags.verseLivePill(0)))

        theme = ThemeMode.LIGHT
        waitForIdle()
        tagged(UiTags.verseCard(2)).assertIsSelected()

        projecting = false
        awaitThat { !exists(UiTags.verseLivePill(2)) }
        tagged(UiTags.verseCard(2)).assertIsNotSelected()

        detail = null
        awaitThat { !exists(UiTags.verseCard(0)) }
    }

    @Test
    fun turningChordsOnRedrawsTheOpenSongAsAChart() = runComposeUiTest {
        var chords by mutableStateOf(false)
        showScreen {
            SongDetailScreen(
                detail = detailOf(listOf(verse("Verse", "[G]Amazing [C]grace"))),
                isLoading = false,
                error = null,
                selectedVerseIndex = null,
                isProjecting = false,
                onVerseSelected = {},
                onToggleProjecting = {},
                showChords = chords,
            )
        }
        assertFalse(isShowing("[G]"))
        assertTrue(isShowing("Amazing grace"))

        chords = true

        awaitThat { !isShowing("Amazing grace") }
        assertTrue(isShowing("G"))
        assertFalse(isShowing("[G]"))
    }

    @Test
    fun theMarkedRowFollowsTheOpenSongThroughAChangeOfTheme() = runComposeUiTest {
        var selected by mutableStateOf<Song?>(hymns[0])
        var theme by mutableStateOf(ThemeMode.DARK)
        var book by mutableStateOf<String?>(null)
        setContent {
            AppTheme(themeMode = theme) {
                SongsListScreen(
                    songs = hymns,
                    selectedSong = selected,
                    isLoading = false,
                    error = null,
                    searchQuery = "",
                    selectedBook = book,
                    availableBooks = listOf("Hymns"),
                    hasActiveFilter = false,
                    onSearchQueryChange = {},
                    onBookSelected = { book = it },
                    onSongClick = { selected = it },
                    onRefresh = {},
                )
            }
        }
        tagged(card("42")).assertIsSelected()

        click(card("7"))
        theme = ThemeMode.LIGHT
        waitForIdle()
        tagged(card("42")).assertIsNotSelected()
        tagged(card("7")).assertIsSelected()

        click(UiTags.SONGS_BOOK_FILTER)
        click(UiTags.bookOption("Hymns"))
        awaitThat { book == "Hymns" }
        click(UiTags.SONGS_BOOK_FILTER)
        click(UiTags.bookOption(null))
        awaitThat { book == null }
    }

    @Test
    fun anEmptyPhoneLibraryCanBeFilledFromTheComputerOrByHand() = runComposeUiTest {
        var get = ""
        var write = ""
        showScreen {
            get = stringResource(Res.string.empty_action_get_songs)
            write = stringResource(Res.string.empty_action_write_song)
            SongsListScreen(
                songs = emptyList(),
                selectedSong = null,
                isLoading = false,
                error = null,
                searchQuery = "",
                selectedBook = null,
                availableBooks = emptyList(),
                hasActiveFilter = false,
                onSearchQueryChange = {},
                onBookSelected = {},
                onSongClick = {},
                onRefresh = {},
                showsLocalLibrary = true,
            )
        }

        onNode(hasText(write) and hasClickAction()).performClick()
        assertEquals(AppTab.LIBRARY, TabNavigationHandler.requestedTab.value)
        assertNull(SyncRequestHandler.requested.value, "writing a song needs no computer")

        TabNavigationHandler.consume()
        onNode(hasText(get) and hasClickAction()).performClick()
        assertEquals(AppTab.LIBRARY, TabNavigationHandler.requestedTab.value)
        assertEquals(SyncSection.SONGS, SyncRequestHandler.requested.value)
    }

    @Test
    fun aNewSongsNotesStartFoldedAndItsCueIsShown() = runComposeUiTest {
        var notes by mutableStateOf("Capo 2")
        var theme by mutableStateOf(ThemeMode.DARK)
        setContent {
            AppTheme(themeMode = theme) {
                SongNotesCard(notes)
                SectionCueChip("Piano only")
            }
        }
        click(UiTags.SONG_DETAIL_NOTES)

        notes = "Key of G"
        theme = ThemeMode.LIGHT

        awaitThat { isShowing("Key of G") }
        assertFalse(isShowing("Capo 2"))
        assertTrue(isShowing("Piano only"))
    }
}
