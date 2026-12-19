package com.church.presenter.churchpresentermobile.ui.calendar

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.PlanRow
import com.church.presenter.churchpresentermobile.model.RowTiming
import com.church.presenter.churchpresentermobile.model.Song
import com.church.presenter.churchpresentermobile.ui.awaitThat
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.ui.exists
import com.church.presenter.churchpresentermobile.ui.isShowing
import com.church.presenter.churchpresentermobile.ui.showScreen
import com.church.presenter.churchpresentermobile.ui.type
import com.church.presenter.churchpresentermobile.viewmodel.ChapterPreview
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** What each tab of the picker hands back: the row built, its length, and how it runs. */
@OptIn(ExperimentalTestApi::class)
class PickerChoicesTest {

    private class Added(val row: PlanRow, val seconds: Int?, val timing: RowTiming)

    private val added = mutableListOf<Added>()

    private fun ComposeUiTest.show(sources: PickerSources = CalendarFixtures.sources()) = showScreen {
        AddToServiceContent(
            serviceName = "Sunday Morning",
            serviceStart = "10:00",
            sources = sources,
            newRowId = { "row-${added.size}" },
            onAdd = { row, seconds, timing -> added += Added(row, seconds, timing) },
            onDismiss = {},
        )
    }

    private fun ComposeUiTest.tap(tag: String) {
        click(tag)
        waitForIdle()
    }

    private fun ComposeUiTest.plusOn(tag: String) {
        onNode(hasContentDescription("Tap add") and hasAnyAncestor(hasTestTag(tag)))
            .performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
    }

    @Test
    fun aRangeOfVersesIsAddedWithItsFirstWords() = runComposeUiTest {
        val john3 = ChapterPreview(36, mapOf(16 to "For God so loved the world"))
        val base = CalendarFixtures.sources()
        show(PickerSources(base.songs, base.books, base.presets, chapterPreview = { _, _ -> john3 }))
        tap(PickerTags.tab(PickerTab.BIBLE))
        tap(PickerTags.book(43))
        tap(PickerTags.chapter(3))
        awaitThat { exists(PickerTags.verse(36)) && !exists(PickerTags.verse(37)) }
        tap(PickerTags.verse(16))
        tap(PickerTags.verse(17))
        tap(PickerTags.PICKER_ADD)

        val row = assertIs<PlanRow.Bible>(added.single().row)
        assertEquals("John 3:16-17", row.title.replace('–', '-'))
        assertEquals("For God so loved the world", row.preview)
    }

    @Test
    fun theOpenBookAndChapterCanBeClosedAgain() = runComposeUiTest {
        show()
        tap(PickerTags.tab(PickerTab.BIBLE))
        tap(PickerTags.book(43))
        tap(PickerTags.chapter(3))
        assertTrue(exists(PickerTags.verse(1)), "with no Bible to count them, verses are still offered")
        tap(PickerTags.OPEN_CHAPTER)
        assertTrue(exists(PickerTags.chapter(21)), "back to the chapters")
        tap(PickerTags.book(43))
        assertTrue(exists(PickerTags.book(19)), "back to the books")
    }

    @Test
    fun theBookListNarrowsToWhatIsTyped() = runComposeUiTest {
        show()
        tap(PickerTags.tab(PickerTab.BIBLE))
        type(PickerTags.PICKER_SEARCH, "joh")
        waitForIdle()

        assertTrue(exists(PickerTags.book(43)))
        assertFalse(exists(PickerTags.book(19)))
    }

    @Test
    fun aSongsPlusAddsItWithoutChoosingItFirst() = runComposeUiTest {
        show()
        plusOn(PickerTags.song("108 - How Great Thou Art"))

        val row = assertIs<PlanRow.Song>(added.single().row)
        assertEquals("108", row.number)
        assertEquals("Hymnal", row.songbook)
    }

    @Test
    fun theTimingChosenBelowTheListGoesWithTheRow() = runComposeUiTest {
        // One song, so the panel under the list is on screen without scrolling.
        show(CalendarFixtures.sources(songs = listOf(Song(number = "42", title = "Amazing Grace"))))
        tap(PickerTags.TIMING_ON_TIME)
        tap(PickerTags.TIMING_LOOP)
        tap(PickerTags.song("42 - Amazing Grace"))
        tap(PickerTags.PICKER_ADD)

        assertEquals("10:00", added.single().timing.startAt)
        assertEquals(0, added.single().timing.repeats)
    }

    @Test
    fun aPresetIsAddedFromItsPlusAndFromTheButton() = runComposeUiTest {
        show()
        tap(PickerTags.tab(PickerTab.PRESETS))
        onNodeWithTag(PickerTags.PICKER_ADD).assertIsNotEnabled()
        plusOn(PickerTags.preset("p1"))
        tap(PickerTags.preset("p2"))
        tap(PickerTags.PICKER_ADD)

        assertEquals(listOf("p1", "p2"), added.map { assertIs<PlanRow.Preset>(it.row).presetId })
    }

    @Test
    fun presetsNarrowToWhatIsTyped() = runComposeUiTest {
        show()
        tap(PickerTags.tab(PickerTab.PRESETS))
        type(PickerTags.PICKER_SEARCH, "offer")
        waitForIdle()
        assertFalse(exists(PickerTags.preset("p1")))
        assertTrue(exists(PickerTags.preset("p2")))

        type(PickerTags.PICKER_SEARCH, "nothing like it")
        waitForIdle()
        assertFalse(exists(PickerTags.preset("p2")))
    }

    @Test
    fun aUsualSectionNameIsAddedInItsOwnColorOnOneTap() = runComposeUiTest {
        show()
        tap(PickerTags.tab(PickerTab.SECTION))
        onNode(hasClickAction() and hasText("Worship")).performSemanticsAction(SemanticsActions.OnClick)

        val row = assertIs<PlanRow.Section>(added.single().row)
        assertEquals("Worship", row.title)
        assertEquals(RowTiming.DEFAULT, added.single().timing)
    }

    @Test
    fun typingPartOfASectionNameKeepsOnlyTheOnesThatMatch() = runComposeUiTest {
        show()
        tap(PickerTags.tab(PickerTab.SECTION))
        type(PickerTags.PICKER_SEARCH, "wor")
        waitForIdle()

        assertTrue(isShowing("Worship"))
        assertFalse(isShowing("Communion"))
    }

    @Test
    fun aMinistryItemTakesItsOwnLengthAndIsReadBackBeforeItIsAdded() = runComposeUiTest {
        show()
        tap(PickerTags.tab(PickerTab.MINISTRY))
        type(PickerTags.MINISTRY_WHAT, "Testimony")
        type(PickerTags.MINISTRY_WHO, "Maria")
        type(PickerTags.MINISTRY_DURATION, "3:30")
        waitForIdle()
        assertTrue(isShowing("Maria · 3:30"))
        tap(PickerTags.PICKER_ADD)

        assertEquals(210, added.single().seconds)
        assertEquals("Maria", assertIs<PlanRow.Ministry>(added.single().row).detail)
        onNodeWithTag(PickerTags.PICKER_ADD).assertIsNotEnabled()
    }
}
