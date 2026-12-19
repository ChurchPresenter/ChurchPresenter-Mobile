package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.library.PlayLogRepository
import com.church.presenter.churchpresentermobile.model.ActivityPoint
import com.church.presenter.churchpresentermobile.model.ReportFixtures
import com.church.presenter.churchpresentermobile.model.ReportFixtures.at
import com.church.presenter.churchpresentermobile.model.ReportFixtures.day
import com.church.presenter.churchpresentermobile.model.ReportPreset
import com.church.presenter.churchpresentermobile.testutil.InMemoryFileStorage
import com.church.presenter.churchpresentermobile.ui.awaitThat
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.ui.exists
import com.church.presenter.churchpresentermobile.ui.isShowing
import com.church.presenter.churchpresentermobile.ui.showScreen
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import com.church.presenter.churchpresentermobile.viewmodel.CcliReportViewModel
import com.church.presenter.churchpresentermobile.viewmodel.ReportData
import com.church.presenter.churchpresentermobile.viewmodel.ReportTab
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The report when what surrounds it changes: the theme, the space it has, the log it reads. Then its
 * pieces on their own, with nothing to draw.
 */
@OptIn(ExperimentalTestApi::class)
class CcliReportPartsTest {

    private fun viewModel(titles: List<String> = listOf("Amazing Grace")): CcliReportViewModel {
        val today = at(day(2026, 3, 25))
        val repository = PlayLogRepository(InMemoryFileStorage()) { today }
        titles.forEach { repository.recordSong(ReportFixtures.amazingGrace.copy(id = it, title = it)) }
        repository.recordVerse(ReportFixtures.john316)
        return CcliReportViewModel(repository, now = { today }, zone = ReportFixtures.zone)
    }

    private fun ComposeUiTest.showTab(tab: Int, tag: String) {
        click(ReportTags.tab(tab))
        awaitThat { exists(tag) }
    }

    @Test
    fun changingTheThemeKeepsTheOpenViewAndItsFilters() = runComposeUiTest {
        val vm = viewModel()
        var theme by mutableStateOf(ThemeMode.LIGHT)
        setContent {
            AppTheme(themeMode = theme) { CcliReportScreen(PlayLogRepository(InMemoryFileStorage()), Modifier, vm) }
        }
        val views = listOf(ReportTags.song(1), ReportTags.verse(1), ReportTags.BUSIEST)

        views.forEachIndexed { tab, tag ->
            showTab(tab, tag)
            theme = if (theme == ThemeMode.LIGHT) ThemeMode.DARK else ThemeMode.LIGHT
            waitForIdle()
            assertTrue(exists(tag), "view $tab survives the change")
            assertEquals(ReportTab.entries[tab], vm.filters.value.tab)
        }
    }

    @Test
    fun theReportStaysPutWhenOnlyTheRoomAroundItChanges() = runComposeUiTest {
        val vm = viewModel()
        var inset by mutableStateOf(0.dp)
        showScreen {
            CcliReportScreen(PlayLogRepository(InMemoryFileStorage()), Modifier.padding(inset), vm)
        }
        showTab(1, ReportTags.verse(1))

        inset = 8.dp
        waitForIdle()

        assertTrue(exists(ReportTags.verse(1)))
        assertTrue(isShowing("John 3:16"))
    }

    @Test
    fun anotherLogReplacesTheReportAndItsControlsDriveTheNewOne() = runComposeUiTest {
        val first = viewModel(listOf("First church"))
        val second = viewModel(listOf("Second church"))
        var vm by mutableStateOf(first)
        showScreen { CcliReportScreen(PlayLogRepository(InMemoryFileStorage()), Modifier, vm) }
        assertTrue(isShowing("First church"))

        vm = second
        awaitThat { isShowing("Second church") }
        assertFalse(isShowing("First church"))
        click(ReportTags.YEAR)
        awaitThat { exists(ReportTags.year(2026)) }
        click(ReportTags.year(2026))
        showTab(1, ReportTags.verse(1))

        assertEquals(day(2026, 1, 1), second.filters.value.range.from)
        assertEquals(ReportTab.SONGS, first.filters.value.tab, "the report left behind is not touched")
        vm = first
        awaitThat { isShowing("First church") }
    }

    // ── The pieces, with nothing to draw ─────────────────────────────────

    @Test
    fun aChartWithNoPeriodsStillNamesItsTwoColors() = runComposeUiTest {
        var points by mutableStateOf(emptyList<ActivityPoint>())
        showScreen { ActivityChart(points) }
        assertTrue(isShowing("Songs"))

        points = viewModel().report.value.activity
        waitForIdle()

        assertTrue(isShowing(points.first().label))
    }

    @Test
    fun rankingsWithNoRowsKeepTheirHeading() = runComposeUiTest {
        showScreen { RankedBars(title = "Top books", rows = emptyList(), tint = Color.Blue) }

        assertTrue(isShowing("TOP BOOKS") || isShowing("Top books"))
    }

    @Test
    fun aTileFollowsItsNumberWithOrWithoutATag() = runComposeUiTest {
        var plays by mutableStateOf("1")
        showScreen {
            Column(Modifier.fillMaxSize()) {
                StatTile(plays, "Plain", Color.Blue)
                Row { StatTile(plays, "Tagged", Color.Blue, tag = ReportTags.SONG_PLAYS) }
            }
        }

        plays = "2"

        awaitThat { isShowing("2") }
        assertFalse(isShowing("1"))
        assertTrue(exists(ReportTags.SONG_PLAYS))
    }

    @Test
    fun withNoPlaysTheFiltersHaveNoYearOrSongbookToOffer() = runComposeUiTest {
        val vm = viewModel()
        var wide by mutableStateOf(false)
        showScreen { ReportFilters(vm, ReportData(vm.filters.value), wide) }
        onNodeWithTag(ReportTags.YEAR).assertIsNotEnabled()
        onNodeWithTag(ReportTags.FILTER).assertIsNotEnabled()

        wide = true

        awaitThat { isShowing("Last 3 Months") }
        onNodeWithTag(ReportTags.YEAR).assertIsNotEnabled()
    }

    @Test
    fun everyRangeHasANameAndATabletSpellsItOut() = runComposeUiTest {
        var wide by mutableStateOf(false)
        val names = mutableMapOf<ReportPreset, String>()
        showScreen {
            Column { ReportPreset.entries.forEach { Text(presetLabel(it, wide).also { name -> names[it] = name }) } }
        }
        val short = names.toMap()
        assertEquals(ReportPreset.entries.size, short.values.filter { it.isNotBlank() }.distinct().size)

        wide = true

        awaitThat { names[ReportPreset.LAST_3_MONTHS] != short[ReportPreset.LAST_3_MONTHS] }
        assertEquals(short[ReportPreset.YEAR], names[ReportPreset.YEAR], "a year reads the same either way")
    }

    @Test
    fun aFailedExportSaysWhyUntilItIsCleared() = runComposeUiTest {
        var error by mutableStateOf<String?>(null)
        showScreen { ExportFailure(error) }
        assertFalse(isShowing("disk full"))

        error = "disk full"
        awaitThat { isShowing("disk full") }
        error = null

        awaitThat { !isShowing("disk full") }
    }
}
