package com.church.presenter.churchpresentermobile.ui.library

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import com.church.presenter.churchpresentermobile.library.LibraryRepository
import com.church.presenter.churchpresentermobile.library.LocalBibleRepository
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.LocalAnnouncement
import com.church.presenter.churchpresentermobile.model.LocalSong
import com.church.presenter.churchpresentermobile.model.LocalSongSection
import com.church.presenter.churchpresentermobile.model.SectionType
import com.church.presenter.churchpresentermobile.network.WsSender
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemoryFileStorage
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.ui.DesktopAddressFields
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode

/** Library content for the app's tests, and the library as the app shows it. :song-library has its own copy. */
internal fun libraryOf(
    songs: List<LocalSong> = emptyList(),
    notices: List<LocalAnnouncement> = emptyList(),
) = LibraryRepository(InMemoryFileStorage()).apply {
    songs.forEach { upsertSong(it) }
    notices.forEach { upsertAnnouncement(it) }
}

internal fun song(id: String, number: String, title: String) =
    LocalSong(id = id, number = number, title = title)

internal fun amazingGrace() = LocalSong(
    id = "s1",
    number = "42",
    title = "Amazing Grace",
    sections = listOf(LocalSongSection(SectionType.VERSE, "Amazing grace, how sweet the sound")),
)

/**
 * A translation already on the phone, for the cases where the Bible chip only
 * exists because one is.
 */
internal fun biblesWith(vararg titles: String): LocalBibleRepository {
    val repository = LocalBibleRepository(InMemoryFileStorage(), now = { 0L })
    titles.forEachIndexed { i, title ->
        repository.install(
            fileName = "bible_$i.spb",
            text = """
                ##Title: $title
                1 Genesis 50
                -----
                B001C001V001 1 1 1 In the beginning.
            """.trimIndent(),
        )
    }
    return repository
}

@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.showLibrary(
    repository: LibraryRepository,
    onEditSong: (String?) -> Unit = {},
    onEditAnnouncement: (String?) -> Unit = {},
    sender: WsSender = FakeWsSender(),
    bibles: LocalBibleRepository = LocalBibleRepository(InMemoryFileStorage()),
    settings: AppSettings = AppSettings(InMemorySettingsStorage()),
) {
    setContent {
        AppTheme(themeMode = ThemeMode.DARK) {
            LibraryScreen(
                repository = repository,
                bibles = bibles,
                settings = settings,
                sender = sender,
                onEditSong = onEditSong,
                onEditAnnouncement = onEditAnnouncement,
                addressForm = { DesktopAddressFields(settings = settings) },
            )
        }
    }
}
