package com.church.presenter.churchpresentermobile.ui.calendar

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.calendar.CalendarRepository
import com.church.presenter.churchpresentermobile.calendar.storedDate
import com.church.presenter.churchpresentermobile.calendar.today
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.BibleBook
import com.church.presenter.churchpresentermobile.model.BibleVerse
import com.church.presenter.churchpresentermobile.model.PlanRow
import com.church.presenter.churchpresentermobile.model.PlannedService
import com.church.presenter.churchpresentermobile.model.Song
import com.church.presenter.churchpresentermobile.model.SongDurations
import com.church.presenter.churchpresentermobile.testutil.InMemoryFileStorage
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.ui.awaitThat
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.ui.exists
import com.church.presenter.churchpresentermobile.ui.isShowing
import com.church.presenter.churchpresentermobile.ui.showScreen
import com.church.presenter.churchpresentermobile.ui.type
import com.church.presenter.churchpresentermobile.viewmodel.PlanningBible
import com.church.presenter.churchpresentermobile.viewmodel.PlanningSongs
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.minus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Planning a service through the real screen: what each sheet and button leaves in the calendar
 * file, read back from the repository rather than from the screen.
 */
@OptIn(ExperimentalTestApi::class)
class CalendarPlanningTest {

    private val repository = CalendarRepository(InMemoryFileStorage(), now = { "2026-09-20T10:00:00Z" })
    private val settings = AppSettings(InMemorySettingsStorage())
    private val todayStored = storedDate(today())
    private var settingsOpened = 0
    private var backs = 0

    private val songs = object : PlanningSongs {
        override suspend fun listForPlanning() = listOf(Song(number = "42", title = "Amazing Grace"))
        override suspend fun durations() = SongDurations.NONE
    }

    private val bible = object : PlanningBible {
        override suspend fun books() = Result.success(listOf(BibleBook(name = "John", bookId = 43, chapterTotal = 21)))
        override suspend fun chapter(bookNumber: Int, chapter: Int) =
            Result.success(listOf(BibleVerse(verse = 16, text = "For God so loved the world")))
    }

    private fun ComposeUiTest.show(twoPane: Boolean = false) {
        showScreen {
            CalendarScreen(
                repository = repository,
                songCatalog = songs,
                bibleCatalog = bible,
                settings = settings,
                twoPane = twoPane,
                scanButton = { onScanned, modifier ->
                    Box(modifier.size(48.dp).clickable { onScanned("https://example.org/not-an-invite") })
                },
                onBack = { backs++ },
                onSettings = { settingsOpened++ },
            )
        }
        waitForIdle()
    }

    private fun ComposeUiTest.tap(tag: String) {
        click(tag)
        waitForIdle()
    }

    private fun ComposeUiTest.press(label: String) {
        onNode(hasClickAction() and (hasText(label) or hasContentDescription(label)))
            .performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
    }

    private val rows = listOf(
        PlanRow.Section(id = "r1", title = "Worship"),
        PlanRow.Song(id = "r2", title = "Opening"),
        PlanRow.Ministry(id = "r3", title = "Welcome"),
    )

    private fun plan(
        id: String = "s1",
        date: String = todayStored,
        name: String = "Evening Service",
        rows: List<PlanRow> = this.rows,
    ) = repository.saveService(PlannedService(id = id, date = date, name = name, startTime = "18:00", rows = rows))

    private fun rowIds(id: String = "s1") = repository.service(id)?.rows.orEmpty().map { it.id }

    private fun ComposeUiTest.openRun() {
        plan()
        show()
        tap(CalendarTags.serviceCard("s1"))
    }

    // ── A service ────────────────────────────────────────────────────────

    @Test
    fun aNewServiceIsPlannedForTheChosenDayAndOpens() = runComposeUiTest {
        show()
        tap(CalendarTags.DAY_ADD)
        type(SheetTags.SERVICE_NAME, "Harvest")
        tap(SheetTags.SERVICE_CONFIRM)

        val service = repository.document.value.services.single()
        assertEquals("Harvest", service.name)
        assertEquals(todayStored, service.date)
        assertTrue(exists(CalendarTags.RUN_BACK), "its run of show opens, ready to fill")
        assertFalse(exists(SheetTags.SERVICE_CONFIRM), "and the form is put away")
    }

    @Test
    fun cancellingTheNewServiceFormPlansNothing() = runComposeUiTest {
        show()
        tap(CalendarTags.DAY_ADD)
        tap(SheetTags.SERVICE_CANCEL)

        assertTrue(repository.document.value.services.isEmpty())
        assertFalse(exists(SheetTags.SERVICE_NAME))
    }

    @Test
    fun theHeaderOpensTheServiceForRenaming() = runComposeUiTest {
        openRun()
        press("Evening Service")
        type(SheetTags.SERVICE_NAME, "Carols")
        tap(SheetTags.SERVICE_CONFIRM)

        assertEquals("Carols", repository.service("s1")?.name)
        assertEquals(listOf("r1", "r2", "r3"), rowIds(), "its run of show is untouched")
        assertTrue(isShowing("Carols"))
    }

    @Test
    fun deletingTheOpenServiceGoesBackToTheMonth() = runComposeUiTest {
        openRun()
        press("Evening Service")
        tap(SheetTags.SERVICE_DELETE)

        assertNull(repository.service("s1"))
        assertTrue(exists(CalendarTags.MONTH_NEXT))
    }

    @Test
    fun copyingWeeklyPlansTheFollowingWeeks() = runComposeUiTest {
        openRun()
        tap(CalendarTags.RUN_COPY)
        tap(SheetTags.COPY_CONFIRM)

        val copies = repository.document.value.services.filter { it.id != "s1" }
        assertEquals(4, copies.size)
        assertTrue(copies.all { it.rows.size == 3 && it.date > todayStored })
        assertFalse(exists(SheetTags.COPY_CONFIRM))
    }

    @Test
    fun theCopySheetCanBeLeftWithoutCopying() = runComposeUiTest {
        openRun()
        tap(CalendarTags.RUN_COPY)
        tap(SheetTags.COPY_CANCEL)

        assertEquals(1, repository.document.value.services.size)
    }

    @Test
    fun anEmptyDayCanTakeLastWeeksPlan() = runComposeUiTest {
        plan(id = "last", date = storedDate(today().minus(7, DateTimeUnit.DAY)))
        show()
        tap(CalendarTags.DAY_COPY_LAST)

        val copy = assertNotNull(repository.document.value.services.singleOrNull { it.date == todayStored })
        assertEquals(listOf("Worship", "Opening", "Welcome"), copy.rows.map { it.title })
        assertTrue(exists(CalendarTags.RUN_BACK))
    }

    @Test
    fun armingAServiceIsSaved() = runComposeUiTest {
        openRun()
        val before = assertNotNull(repository.service("s1")).armed
        tap(CalendarTags.RUN_ARMED)

        assertEquals(!before, repository.service("s1")?.armed)
    }

    // ── Its rows ─────────────────────────────────────────────────────────

    @Test
    fun aSongFromTheLibraryJoinsTheRunOfShow() = runComposeUiTest {
        openRun()
        tap(CalendarTags.RUN_ADD)
        tap(PickerTags.song("42 - Amazing Grace"))
        tap(PickerTags.PICKER_ADD)

        assertEquals("42 - Amazing Grace", repository.service("s1")?.rows?.last()?.title)
        assertFalse(exists(PickerTags.PICKER_ADD), "the sheet closes, so the new row can be seen")
    }

    @Test
    fun aPassageIsPickedByBookChapterAndVerses() = runComposeUiTest {
        openRun()
        tap(CalendarTags.RUN_ADD)
        tap(PickerTags.tab(PickerTab.BIBLE))
        tap(PickerTags.book(43))
        tap(PickerTags.chapter(3))
        awaitThat { !exists(PickerTags.verse(17)) }
        tap(PickerTags.verse(16))
        tap(PickerTags.PICKER_ADD)

        val passage = repository.service("s1")?.rows?.last() as PlanRow.Bible
        assertEquals("John 3:16", passage.title)
        assertEquals("For God so loved the world", passage.preview)
    }

    @Test
    fun thePickerCanBeClosedWithoutAdding() = runComposeUiTest {
        openRun()
        tap(CalendarTags.RUN_ADD)
        tap(SheetTags.SHEET_CLOSE)

        assertEquals(3, rowIds().size)
        assertFalse(exists(PickerTags.PICKER_ADD))
    }

    @Test
    fun aRowsNewLengthIsSaved() = runComposeUiTest {
        openRun()
        tap(CalendarTags.row("r2"))
        type(CalendarTags.ROW_DURATION, "4:30")
        waitForIdle()
        tap(CalendarTags.ROW_SAVE)

        assertEquals(270, repository.service("s1")?.plannedSecondsFor("r2"))
        assertFalse(exists(CalendarTags.ROW_SAVE))
    }

    @Test
    fun theEditorMovesItsRowAndStaysOpen() = runComposeUiTest {
        openRun()
        tap(CalendarTags.row("r2"))
        tap(CalendarTags.ROW_DOWN)
        assertEquals(listOf("r1", "r3", "r2"), rowIds())

        tap(CalendarTags.ROW_UP)
        assertEquals(listOf("r1", "r2", "r3"), rowIds(), "the second move starts from where the first left it")
    }

    @Test
    fun theEditorRemovesItsRowAndCloses() = runComposeUiTest {
        openRun()
        tap(CalendarTags.row("r3"))
        tap(CalendarTags.ROW_REMOVE)

        assertEquals(listOf("r1", "r2"), rowIds())
        assertFalse(exists(CalendarTags.ROW_SAVE))
    }

    @Test
    fun theEditorCanBeLeftWithoutSaving() = runComposeUiTest {
        openRun()
        tap(CalendarTags.row("r3"))
        type(CalendarTags.ROW_NAME, "Something else")
        tap(SheetTags.SHEET_CLOSE)

        assertEquals("Welcome", repository.service("s1")?.rows?.last()?.title)
    }

    @Test
    fun anEmptyRunOfShowOffersToAddItsFirstItem() = runComposeUiTest {
        plan(rows = emptyList())
        show()
        tap(CalendarTags.serviceCard("s1"))
        onAllNodes(hasClickAction() and hasText("Add item"))[0].performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()

        assertTrue(exists(PickerTags.PICKER_ADD))
    }

    // ── The header ───────────────────────────────────────────────────────

    @Test
    fun todayComesBackFromAnotherMonth() = runComposeUiTest {
        show()
        repeat(3) { tap(CalendarTags.MONTH_NEXT) }
        assertFalse(exists(CalendarTags.day(todayStored)))
        press("Today")

        assertTrue(exists(CalendarTags.day(todayStored)))
    }

    @Test
    fun backAndSettingsReachTheShell() = runComposeUiTest {
        show()
        press("Back")
        press("Settings")

        assertEquals(1, backs)
        assertEquals(1, settingsOpened)
    }

    @Test
    fun scanningSomethingThatIsNotAnInviteSaysSoAndSavesNothing() = runComposeUiTest {
        show()
        press("Sync")
        tap(SheetTags.SYNC_SCAN)

        assertTrue(exists(SheetTags.SYNC_SCAN), "the sheet stays open to try again")
        assertTrue(settings.calendarSyncJson.isBlank() || "instanceId" !in settings.calendarSyncJson)

        tap(SheetTags.SHEET_CLOSE)
        assertFalse(exists(SheetTags.SYNC_SCAN))
    }

    // ── A tablet ─────────────────────────────────────────────────────────

    @Test
    fun aTabletMovesAndRemovesRowsInPlace() = runComposeUiTest {
        plan()
        show(twoPane = true)
        tap(CalendarTags.rowMoveDown("r1"))
        assertEquals(listOf("r2", "r1", "r3"), rowIds())
        tap(CalendarTags.rowMoveUp("r3"))
        assertEquals(listOf("r2", "r3", "r1"), rowIds())
        tap(CalendarTags.rowRemove("r2"))
        assertEquals(listOf("r3", "r1"), rowIds())
    }

    @Test
    fun aTabletSwitchesBetweenTheDaysServices() = runComposeUiTest {
        plan(id = "am", name = "Morning", rows = listOf(PlanRow.Song(id = "m", title = "Morning song")))
        plan(id = "pm", name = "Evening", rows = listOf(PlanRow.Song(id = "e", title = "Evening song")))
        show(twoPane = true)
        tap(CalendarTags.serviceCard("pm"))
        assertTrue(exists(CalendarTags.row("e")) && !exists(CalendarTags.row("m")))
        tap(CalendarTags.serviceCard("am"))
        assertTrue(exists(CalendarTags.row("m")) && !exists(CalendarTags.row("e")))
    }

    @Test
    fun aTabletsEmptyDayOffersBothWaysToFillIt() = runComposeUiTest {
        plan(id = "last", date = storedDate(today().minus(7, DateTimeUnit.DAY)))
        show(twoPane = true)
        tap(CalendarTags.DAY_ADD)
        assertTrue(exists(SheetTags.SERVICE_NAME))
        tap(SheetTags.SERVICE_CANCEL)
        tap(CalendarTags.DAY_COPY_LAST)

        assertEquals(1, repository.document.value.services.count { it.date == todayStored })
    }

    @Test
    fun aTabletsGearAndAddButtonWorkBesideAPlannedDay() = runComposeUiTest {
        plan()
        show(twoPane = true)
        press("Settings")
        assertEquals(1, settingsOpened)
        press("Add service")
        assertTrue(exists(SheetTags.SERVICE_NAME))
    }
}
