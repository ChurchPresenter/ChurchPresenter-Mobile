package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.church.presenter.churchpresentermobile.library.PlayLogRepository
import com.church.presenter.churchpresentermobile.model.ReportFixtures
import com.church.presenter.churchpresentermobile.model.ReportFixtures.at
import com.church.presenter.churchpresentermobile.model.ReportFixtures.day
import com.church.presenter.churchpresentermobile.model.ReportPreset
import com.church.presenter.churchpresentermobile.model.SongCredit
import com.church.presenter.churchpresentermobile.model.VerseCredit
import com.church.presenter.churchpresentermobile.testutil.InMemoryFileStorage
import com.church.presenter.churchpresentermobile.ui.awaitThat
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.ui.exists
import com.church.presenter.churchpresentermobile.ui.isShowing
import com.church.presenter.churchpresentermobile.ui.showScreen
import com.church.presenter.churchpresentermobile.viewmodel.CcliReportViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The CCLI report while it is open: a filter narrowing the tablet's table, a play landing under the
 * operator's eyes, and the credits that are missing something.
 */
@OptIn(ExperimentalTestApi::class)
class CcliReportLiveTest {

    private class Fixture(seeded: Boolean = true) {
        var clock = at(day(2026, 3, 25))
        val repository = PlayLogRepository(InMemoryFileStorage()) { clock }

        init {
            val today = clock
            if (seeded) {
                ReportFixtures.log.songs.forEach {
                    clock = it.at
                    repository.recordSong(it.credit)
                }
                ReportFixtures.log.verses.forEach {
                    clock = it.at
                    repository.recordVerse(it.credit)
                }
            }
            clock = today
        }

        val viewModel = CcliReportViewModel(repository, now = { clock }, zone = ReportFixtures.zone)
        val filters get() = viewModel.filters.value
    }

    private fun ComposeUiTest.showOnPhone(f: Fixture) = showScreen {
        Box(Modifier.width(360.dp)) { CcliReportScreen(f.repository, providedViewModel = f.viewModel) }
    }

    /** The test window is wide enough for the two panes. */
    private fun ComposeUiTest.showOnTablet(f: Fixture) = showScreen {
        CcliReportScreen(f.repository, providedViewModel = f.viewModel)
    }

    // ── Narrowing the tablet's tables ────────────────────────────────────

    @Test
    fun aSongbookNarrowsTheTabletsTableAndItsRankings() = runComposeUiTest {
        val f = Fixture()
        showOnTablet(f)
        assertTrue(exists(ReportTags.song(3)))

        click(ReportTags.FILTER)
        awaitThat { exists(ReportTags.filterOption("Worship")) }
        click(ReportTags.filterOption("Worship"))

        awaitThat { !exists(ReportTags.song(2)) }
        assertTrue(isShowing("Blessed Be"))
        assertFalse(isShowing("Amazing Grace"))
        assertFalse(exists(ReportTags.rankedSong(2)), "the rankings follow the table")
    }

    @Test
    fun aTranslationNarrowsTheTabletsVersesAndBooks() = runComposeUiTest {
        val f = Fixture()
        showOnTablet(f)
        click(ReportTags.tab(1))
        awaitThat { exists(ReportTags.book("John")) }

        click(ReportTags.FILTER)
        awaitThat { exists(ReportTags.filterOption("NIV")) }
        click(ReportTags.filterOption("NIV"))

        awaitThat { !exists(ReportTags.book("John")) }
        assertTrue(isShowing("Romans 8:28"))
        assertFalse(exists(ReportTags.verse(2)))
    }

    @Test
    fun theTabletsRangesAndYearsSetTheSameRangeAsThePhones() = runComposeUiTest {
        val f = Fixture()
        showOnTablet(f)

        click(ReportTags.preset(1))
        awaitThat { f.filters.preset == ReportPreset.LAST_6_MONTHS }
        click(ReportTags.preset(2))
        awaitThat { f.filters.preset == ReportPreset.LAST_12_MONTHS }
        click(ReportTags.YEAR)
        awaitThat { exists(ReportTags.year(2026)) }
        click(ReportTags.year(2026))

        awaitThat { f.filters.preset == ReportPreset.YEAR }
        assertEquals(day(2026, 12, 31), f.filters.range.to)
    }

    // ── A play lands while the report is open ────────────────────────────

    @Test
    fun aSongProjectedWhileTheReportIsOpenIsCountedAtOnce() = runComposeUiTest {
        val f = Fixture()
        showOnPhone(f)
        onNodeWithTag(ReportTags.SONG_PLAYS).assertTextContains("7")

        f.repository.recordSong(SongCredit(id = "s9", number = "9", title = "How Great Thou Art"))

        awaitThat { isShowing("How Great Thou Art") }
        onNodeWithTag(ReportTags.SONG_PLAYS).assertTextContains("8")
        onNodeWithTag(ReportTags.UNIQUE_SONGS).assertTextContains("4")
    }

    @Test
    fun aVerseProjectedWhileTheTabletsTableIsOpenJoinsIt() = runComposeUiTest {
        val f = Fixture()
        showOnTablet(f)
        click(ReportTags.tab(1))
        awaitThat { exists(ReportTags.verse(4)) }

        f.repository.recordVerse(VerseCredit(bibleName = "KJV", bookName = "Genesis", chapter = 1, verse = 1))

        awaitThat { exists(ReportTags.verse(5)) }
        assertTrue(isShowing("Genesis 1:1"))
        assertTrue(exists(ReportTags.book("Genesis")))
    }

    @Test
    fun theFirstPlayReplacesTheEmptyScreenWithAReport() = runComposeUiTest {
        val f = Fixture(seeded = false)
        showOnPhone(f)
        assertTrue(exists(ReportTags.EMPTY))

        f.repository.recordSong(ReportFixtures.amazingGrace)

        awaitThat { exists(ReportTags.song(1)) }
        assertFalse(exists(ReportTags.EMPTY))
        click(ReportTags.tab(1))
        awaitThat { exists(ReportTags.EMPTY_RANGE) }
        onNodeWithTag(ReportTags.FILTER).assertIsNotEnabled()
    }

    // ── Credits with something missing ───────────────────────────────────

    @Test
    fun theTabletsTableShowsACcliNumberAndADashWhereThereIsNone() = runComposeUiTest {
        val f = Fixture(seeded = false)
        f.repository.recordSong(SongCredit(id = "a", number = "1", title = "Licensed", ccliNumber = "22025"))
        showOnTablet(f)
        assertTrue(isShowing("22025"))
        assertFalse(isShowing("—"))

        f.repository.recordSong(SongCredit(id = "b", number = "2", title = "Our own"))

        awaitThat { isShowing("Our own") }
        assertTrue(isShowing("—"))
    }

    @Test
    fun aVerseWithoutATranslationIsListedByItsReferenceAlone() = runComposeUiTest {
        val f = Fixture(seeded = false)
        f.repository.recordVerse(VerseCredit(bibleName = "", bookName = "Ruth", chapter = 1, verse = 16))
        showOnPhone(f)

        click(ReportTags.tab(1))

        awaitThat { exists(ReportTags.verse(1)) }
        assertTrue(isShowing("Ruth 1:16"))
        click(ReportTags.FILTER)
        awaitThat { exists(ReportTags.filterOption("")) }
    }

    // ── Activity ─────────────────────────────────────────────────────────

    @Test
    fun activityOverAYearWithNothingInItHasNoBusiestPeriod() = runComposeUiTest {
        val f = Fixture()
        showOnPhone(f)
        click(ReportTags.tab(2))
        awaitThat { exists(ReportTags.BUSIEST) }

        f.viewModel.setYear(2025)

        awaitThat { f.viewModel.report.value.songPlays == 0 }
        waitForIdle()
        onNodeWithTag(ReportTags.BUSIEST).assertTextContains("—")
        onNodeWithTag(ReportTags.VERSE_PLAYS).assertTextContains("0")
    }

    @Test
    fun theTabletsActivityFollowsAPlayAndTheRange() = runComposeUiTest {
        val f = Fixture()
        showOnTablet(f)
        click(ReportTags.tab(2))
        awaitThat { exists(ReportTags.BUSIEST) }

        f.repository.recordSong(ReportFixtures.blessedBe)
        awaitThat { f.viewModel.report.value.songPlays == 8 }
        waitForIdle()
        onNodeWithTag(ReportTags.SONG_PLAYS).assertTextContains("8")

        f.viewModel.setTo(day(2026, 1, 10))
        awaitThat { f.viewModel.report.value.songPlays == 2 }
        waitForIdle()
        onNodeWithTag(ReportTags.SONG_PLAYS).assertTextContains("2")
    }

    // ── The app's own way in ─────────────────────────────────────────────

    @Test
    fun theScreenBringsItsOwnViewModelAndExportingKeepsTheHistory() = runComposeUiTest {
        val f = Fixture(seeded = false)
        f.repository.recordSong(ReportFixtures.amazingGrace)
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        showScreen {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) { CcliReportScreen(f.repository) }
        }
        click(ReportTags.preset(3))
        awaitThat { isShowing("Amazing Grace") }

        click(ReportTags.EXPORT_CSV)
        click(ReportTags.EXPORT_XLS)
        waitForIdle()

        assertEquals(1, f.repository.log.value.songs.size)
        assertTrue(isShowing("Amazing Grace"))
        owner.viewModelStore.clear()
    }
}
