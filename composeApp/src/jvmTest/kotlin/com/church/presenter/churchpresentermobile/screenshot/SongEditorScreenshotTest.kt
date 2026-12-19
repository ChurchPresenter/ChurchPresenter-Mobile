package com.church.presenter.churchpresentermobile.screenshot

import androidx.compose.runtime.Composable
import com.church.presenter.churchpresentermobile.model.LocalSong
import com.church.presenter.churchpresentermobile.model.LocalSongSection
import com.church.presenter.churchpresentermobile.model.SectionType
import com.church.presenter.churchpresentermobile.ui.library.SongEditorScreen
import com.church.presenter.churchpresentermobile.ui.library.libraryOf
import com.church.presenter.churchpresentermobile.ui.standalone.StandaloneOutputScreen
import kotlin.test.Test

/**
 * The song editor with the app's own output in its preview, which is why its goldens are here.
 *
 * It opens in two quite different shapes — empty for a new song, filled for an existing one — and
 * grows a section per verse, so a song with one section and a song with several are not the same
 * screen.
 */
class SongEditorScreenshotTest {

    private val song = LocalSong(
        id = "s1",
        number = "42",
        title = "Amazing Grace",
        author = "John Newton",
        sections = listOf(
            LocalSongSection(
                SectionType.VERSE,
                "Amazing grace! how sweet the sound\nThat saved a wretch like me!",
            ),
            LocalSongSection(
                SectionType.CHORUS,
                "'Twas grace that taught my heart to fear,\nAnd grace my fears relieved;",
            ),
        ),
    )

    private fun songEditor(song: LocalSong? = null): @Composable () -> Unit {
        val repository = libraryOf(songs = listOfNotNull(song))
        return {
            SongEditorScreen(
                repository = repository,
                songId = song?.id,
                onClose = {},
                output = { StandaloneOutputScreen(it) },
            )
        }
    }

    @Test
    fun newSong() = screenshot("song-editor__new", content = songEditor())

    @Test
    fun existingSong() = screenshot("song-editor__existing", content = songEditor(song))

    @Test
    fun songWithOneSection() = screenshot(
        "song-editor__single-section",
        content = songEditor(song.copy(sections = song.sections.take(1))),
    )

    @Test
    fun songWithNoWords() = screenshot(
        // A song saved with a number and title but nothing to sing — the editor
        // has to be usable in the state a half-finished entry leaves it in.
        "song-editor__no-sections",
        content = songEditor(song.copy(sections = emptyList())),
    )
}
