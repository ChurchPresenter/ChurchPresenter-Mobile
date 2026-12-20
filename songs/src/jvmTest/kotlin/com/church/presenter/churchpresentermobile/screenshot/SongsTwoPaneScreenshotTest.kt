package com.church.presenter.churchpresentermobile.screenshot

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.church.presenter.churchpresentermobile.model.Song
import com.church.presenter.churchpresentermobile.model.SongDetail
import com.church.presenter.churchpresentermobile.model.SongVerse
import com.church.presenter.churchpresentermobile.ui.SongDetailScreen
import com.church.presenter.churchpresentermobile.ui.SongsListScreen
import com.church.presenter.churchpresentermobile.ui.SongsTwoPane
import kotlin.test.Test

/**
 * The tablet's side-by-side Songs tab: each header over its own pane, an empty pane reading as
 * "nothing open yet", and the verse grid in two columns. Right to left is the app's golden, since it
 * has the navigation rail in frame.
 */
class SongsTwoPaneScreenshotTest {

    @Test
    fun songsNothingOpen() = tablet("songs-two-pane__nothing-open") {
        songsPane(showDetail = false, projecting = false)
    }

    @Test
    fun songsWithASongOpen() = tablet("songs-two-pane__song-open") {
        songsPane(showDetail = true, projecting = false)
    }

    @Test
    fun songsWithAVerseLive() = tablet("songs-two-pane__verse-live") {
        songsPane(showDetail = true, projecting = true)
    }

    @Composable
    private fun songsPane(showDetail: Boolean, projecting: Boolean) {
        SongsTwoPane(
            showDetail = showDetail,
            detailTitle = "Amazing Grace".takeIf { showDetail },
            detailSubtitle = "Hymns",
            onMenu = {},
            onSettings = {},
            listPane = {
                SongsListScreen(
                    songs = songs,
                    selectedSong = songs.first().takeIf { showDetail },
                    isLoading = false,
                    error = null,
                    searchQuery = "",
                    selectedBook = null,
                    availableBooks = listOf("Hymns", "Modern"),
                    hasActiveFilter = false,
                    onSearchQueryChange = {},
                    onBookSelected = {},
                    onSongClick = {},
                    onRefresh = {},
                    showsLocalLibrary = false,
                    modifier = Modifier.fillMaxSize(),
                )
            },
            detailPane = {
                SongDetailScreen(
                    detail = amazingGraceDetail,
                    isLoading = false,
                    error = null,
                    selectedVerseIndex = 1.takeIf { projecting },
                    isProjecting = projecting,
                    onVerseSelected = {},
                    onToggleProjecting = {},
                    onAddToSchedule = {},
                    onClearDisplay = {},
                    modifier = Modifier.fillMaxSize(),
                )
            },
        )
    }

    private fun tablet(name: String, content: @Composable () -> Unit) =
        screenshot(name = name, width = null, surface = TABLET_SURFACE, content = content)

    private val songs = listOf(
        Song(id = 1, number = "1", title = "Amazing Grace", author = "John Newton", bookName = "Hymns"),
        Song(id = 2, number = "7", title = "In Christ Alone", author = "Keith Getty", bookName = "Modern"),
        Song(id = 3, number = "23", title = "Be Thou My Vision", bookName = "Hymns"),
        Song(id = 4, number = "88", title = "Great Is Thy Faithfulness", bookName = "Hymns"),
        Song(id = 5, number = "104", title = "How Great Thou Art", bookName = "Hymns"),
    )

    private val amazingGraceDetail = SongDetail(
        title = "Amazing Grace",
        verses = listOf(
            verse(
                "Amazing grace! how sweet the sound",
                "That saved a wretch like me!",
                "I once was lost, but now am found,",
                "Was blind, but now I see.",
            ),
            verse(
                "'Twas grace that taught my heart to fear,",
                "And grace my fears relieved;",
                "How precious did that grace appear",
                "The hour I first believed!",
            ),
            verse(
                "Through many dangers, toils and snares,",
                "I have already come;",
                "'Tis grace hath brought me safe thus far,",
                "And grace will lead me home.",
            ),
            verse(
                "When we've been there ten thousand years,",
                "Bright shining as the sun,",
                "We've no less days to sing God's praise",
                "Than when we first begun.",
            ),
        ),
    )

    private fun verse(vararg lines: String) =
        SongVerse(type = "verse", text = lines.joinToString("\n"))
}
