package com.church.presenter.churchpresentermobile.ui.calendar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.calendar.sync.SyncStatus
import com.church.presenter.churchpresentermobile.model.PlanRow
import com.church.presenter.churchpresentermobile.model.PlannedService
import com.church.presenter.churchpresentermobile.model.RowKind
import com.church.presenter.churchpresentermobile.model.Song
import com.church.presenter.churchpresentermobile.ui.LocalHeaderAccessory
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.ui.exists
import com.church.presenter.churchpresentermobile.ui.isShowing
import com.church.presenter.churchpresentermobile.ui.showScreen
import com.church.presenter.churchpresentermobile.ui.type
import com.church.presenter.churchpresentermobile.viewmodel.EnrollFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * The planner's forms and rows at their edges: the first and last row, a blank name, a date or a
 * time this phone cannot read. A plan synced from the computer can hold any of these.
 */
@OptIn(ExperimentalTestApi::class)
class CalendarUnusualDataTest {

    private var saved: RowEdit? = null
    private val moves = mutableListOf<Int>()
    private var copied: CopyChoice? = null
    private var drafted: ServiceDraft? = null

    private val service = CalendarFixtures.service
    private val passage = service.rows[3]
    private val unreadable = service.copy(date = "someday", startTime = "later", timing = emptyMap())

    private fun ComposeUiTest.edit(row: PlanRow) = showScreen {
        RowEditorContent(service, row, onSave = { saved = it }, onMove = { moves += it }, onRemove = {}, onDismiss = {})
    }

    private fun ComposeUiTest.copy(of: PlannedService) = showScreen {
        CopyServiceContent(of, onCopy = { copied = it }, onDismiss = {})
    }

    private fun ComposeUiTest.run(of: PlannedService) = showScreen {
        val rows = RowListActions({ _, _, _ -> }, {}, {}, { _, _ -> })
        val actions = RunOfShowActions(rows, onArmed = {}, onCopy = {}, onUpdateService = {}, onDelete = {})
        RunOfShowScreen(of, CalendarFixtures.sources(), { "new" }, actions)
    }

    private fun ComposeUiTest.tap(tag: String) {
        click(tag)
        waitForIdle()
    }

    // ── The row editor ───────────────────────────────────────────────────

    @Test
    fun aPassageCanBeRenamed() = runComposeUiTest {
        edit(passage)
        type(CalendarTags.ROW_NAME, " Psalm 23 ")
        waitForIdle()
        tap(CalendarTags.ROW_SAVE)

        assertEquals("Psalm 23", saved?.row?.title)
    }

    @Test
    fun aPassageWithItsNameClearedKeepsTheOldOne() = runComposeUiTest {
        edit(passage)
        type(CalendarTags.ROW_NAME, " ")
        waitForIdle()
        tap(CalendarTags.ROW_SAVE)

        assertEquals(CalendarFixtures.PASSAGE, saved?.row?.title)
    }

    @Test
    fun aSectionWithItsNameClearedKeepsTheOldOne() = runComposeUiTest {
        edit(service.rows.first())
        type(CalendarTags.ROW_NAME, "")
        waitForIdle()
        tap(CalendarTags.ROW_SAVE)

        assertEquals(CalendarFixtures.SECTION, saved?.row?.title)
    }

    @Test
    fun aLengthPickedFromTheChipsIsTheLengthSaved() = runComposeUiTest {
        edit(passage)
        tap(PickerTags.timingRuns(15))
        assertTrue(isShowing("15:00"), "the typed length follows the chip")
        tap(CalendarTags.ROW_SAVE)

        assertEquals(900, saved?.seconds)
    }

    @Test
    fun goingBackToItsOwnLengthClearsTheTypedOne() = runComposeUiTest {
        edit(passage)
        tap(PickerTags.TIMING_OWN_LENGTH)
        tap(CalendarTags.ROW_SAVE)

        assertNull(assertNotNull(saved).seconds)
    }

    @Test
    fun theFirstRowCannotGoUpNorTheLastDown() = runComposeUiTest {
        edit(service.rows.first())
        tap(CalendarTags.ROW_UP)
        assertTrue(moves.isEmpty())
        tap(CalendarTags.ROW_DOWN)
        assertEquals(listOf(1), moves)
    }

    @Test
    fun theLastRowOnlyGoesUp() = runComposeUiTest {
        edit(service.rows.last())
        tap(CalendarTags.ROW_DOWN)
        assertTrue(moves.isEmpty())
        tap(CalendarTags.ROW_UP)
        assertEquals(listOf(-1), moves)
    }

    @Test
    fun aRowTheServiceNoLongerHasCannotBeMoved() = runComposeUiTest {
        edit(PlanRow.Song(id = "gone", title = "Removed on the computer"))
        tap(CalendarTags.ROW_UP)
        tap(CalendarTags.ROW_DOWN)

        assertTrue(moves.isEmpty())
    }

    // ── Copying ──────────────────────────────────────────────────────────

    @Test
    fun theAutomationCanBeLeftOutOfACopy() = runComposeUiTest {
        copy(service)
        tap(SheetTags.COPY_INCLUDE_CUES)
        tap(SheetTags.COPY_CONFIRM)
        assertEquals(false, copied?.includeCues)
        assertEquals(true, copied?.includeRows)

        tap(SheetTags.COPY_INCLUDE_CUES)
        tap(SheetTags.COPY_CONFIRM)
        assertEquals(true, copied?.includeCues)
    }

    @Test
    fun aFileRowIsNotCountedAsAutomation() = runComposeUiTest {
        copy(service.copy(rows = listOf(PlanRow.Ref(id = "v", title = "Film", kind = RowKind.MEDIA))))

        assertFalse(exists(SheetTags.COPY_INCLUDE_CUES))
    }

    @Test
    fun onlyDigitsGoIntoHowManyTimes() = runComposeUiTest {
        copy(service)
        type(SheetTags.COPY_COUNT, "a2b")
        waitForIdle()
        tap(SheetTags.COPY_CONFIRM)

        assertEquals(2, copied?.count)
    }

    @Test
    fun aServiceWhoseDateCannotBeReadIsShownAsWrittenAndOffersNoDates() = runComposeUiTest {
        copy(unreadable)

        assertTrue(isShowing("someday"))
        assertFalse(isShowing("September"))
    }

    // ── The run of show ──────────────────────────────────────────────────

    @Test
    fun aDateOrTimeThatCannotBeReadDoesNotHideTheRows() = runComposeUiTest {
        run(unreadable)

        assertTrue(isShowing("someday"))
        assertTrue(isShowing(CalendarFixtures.FIRST_SONG))
    }

    @Test
    fun eachKindOfRowSaysItsOwnSecondLine() {
        assertEquals("Hymnal", rowSubtitle(service.rows[1]))
        assertEquals("Anna", rowSubtitle(service.rows[4]))
        val preset = PlanRow.Preset(id = "p", title = "Loop", presetId = "p1", kind = RowKind.MEDIA)
        assertEquals("Loop", rowSubtitle(preset))
        assertEquals("", rowSubtitle(service.rows[0]))
    }

    @Test
    fun aSongIsNamedWithItsSecondTitleAndOnlyARealNumber() {
        assertEquals("7 - Grace · Gnade", songLabel(Song(number = "7", title = "Grace", secondaryTitle = "Gnade")))
        assertEquals("Grace", songLabel(Song(number = "0", title = "Grace", secondaryTitle = " ")))
        assertEquals("Grace", songLabel(Song(number = "", title = "Grace")))
    }

    // ── A service's form ─────────────────────────────────────────────────

    @Test
    fun aStartTimeThatCannotBeReadIsNeverSaved() = runComposeUiTest {
        showScreen {
            ServiceForm(
                title = "Edit",
                subtitle = "",
                initialName = "Carols",
                initialStart = "10:00",
                initialKind = "sunday",
                templates = emptyList(),
                confirmLabel = "Save",
                onConfirm = { drafted = it },
                onDismiss = {},
            )
        }
        type(SheetTags.SERVICE_START, "half past")
        waitForIdle()
        tap(SheetTags.SERVICE_CONFIRM)
        assertNull(drafted)

        type(SheetTags.SERVICE_START, "6:30 PM")
        waitForIdle()
        tap(SheetTags.SERVICE_CONFIRM)
        assertEquals("18:30", drafted?.startTime)
    }

    @Test
    fun editingAServiceWithAnUnreadableDateShowsTheDateAsWritten() = runComposeUiTest {
        showScreen { EditServiceSheet(unreadable, onSave = {}, onDelete = {}, onDismiss = {}) }

        assertTrue(isShowing("someday"))
    }

    // ── The picker ───────────────────────────────────────────────────────

    @Test
    fun aVerseWithNoWordsToShowIsStillAdded() {
        val picker = PickerState()
        picker.pickBook(CalendarFixtures.books.last())
        picker.pickChapter(3)
        picker.pickVerse(16)

        val pending = picker.pendingRow(PickerTab.BIBLE, "", null, { "n" })
        assertEquals("", assertIs<PlanRow.Bible>(pending?.row).preview)
    }

    // ── The header ───────────────────────────────────────────────────────

    @Test
    fun theLiveChipSitsBesideTheGear() = runComposeUiTest {
        showScreen {
            CompositionLocalProvider(LocalHeaderAccessory provides { Box(Modifier.size(1.dp).testTag("chip")) }) {
                DayHeader(CalendarFixtures.SUNDAY, emptyList(), onAdd = {}, onSettings = {})
            }
        }

        assertTrue(exists("chip"))
    }

    @Test
    fun theSyncClockMovesOnlyWhileThePhoneIsSyncing() = runComposeUiTest {
        mainClock.autoAdvance = false
        var ticking = Instant.DISTANT_PAST
        var idle = Instant.DISTANT_PAST
        showScreen {
            ticking = rememberSyncClock(active = true)
            idle = rememberSyncClock(active = false)
        }
        mainClock.advanceTimeBy(SETTLE_MS)
        val firstTick = ticking
        val firstIdle = idle
        mainClock.advanceTimeBy(TWO_TICKS_MS)

        assertTrue(ticking > firstTick)
        assertEquals(firstIdle, idle)
    }

    @Test
    fun anExpiredInviteSaysHowToGetANewOne() = runComposeUiTest {
        showScreen {
            CalendarSyncSheetContent(
                SyncStatus.CodeExpired,
                EnrollFlow.Idle,
                canReachDesktop = true,
                actions = SyncActions({}, {}, {}, {}, {}),
                scanButton = { _, modifier -> Box(modifier) },
                onDismiss = {},
            )
        }

        assertTrue(isShowing("Invite a phone"))
        assertFalse(isShowing("no longer accepts"))
    }

    private companion object {
        const val SETTLE_MS = 100L
        const val TWO_TICKS_MS = 31_000L
    }
}
