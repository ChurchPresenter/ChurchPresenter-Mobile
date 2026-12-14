@file:OptIn(ExperimentalTestApi::class)

package com.church.presenter.churchpresentermobile.composables

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.date.DateField
import com.church.presenter.churchpresentermobile.composables.date.DatePickerDialog
import com.church.presenter.churchpresentermobile.composables.field.SearchField
import com.church.presenter.churchpresentermobile.composables.input.Stepper
import com.church.presenter.churchpresentermobile.composables.model.DatePickerLabels
import com.church.presenter.churchpresentermobile.composables.model.TabItem
import com.church.presenter.churchpresentermobile.composables.navigation.TabRow
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_music_note
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import org.jetbrains.compose.resources.vectorResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class InputsTest {

    @Test
    fun theStepperNudgesAndStopsAtItsLimits() = runComposeUiTest {
        var lines by mutableIntStateOf(2)
        themed { Stepper(lines, { lines = it }, 1..3, "Fewer lines", "More lines") }
        onNodeWithText("2").assertExists()
        onNodeWithContentDescription("More lines").performClick()
        assertEquals(3, lines)
        onNodeWithContentDescription("More lines").assertIsNotEnabled()
        onNodeWithContentDescription("Fewer lines").performClick()
        onNodeWithContentDescription("Fewer lines").performClick()
        assertEquals(1, lines)
        onNodeWithContentDescription("Fewer lines").assertIsNotEnabled()
        onNodeWithContentDescription("More lines").assertIsEnabled()
    }

    @Test
    fun holdingAStepperButtonRepeats() = runComposeUiTest {
        var copies by mutableIntStateOf(0)
        themed(dark = true) { Stepper(copies, { copies = it }, 0..100, "Fewer", "More", step = 2) }
        mainClock.autoAdvance = false
        onNodeWithContentDescription("More").performTouchInput { down(center) }
        mainClock.advanceTimeBy(400L + 80L * 3 + 20L)
        onNodeWithContentDescription("More").performTouchInput { up() }
        mainClock.autoAdvance = true
        waitForIdle()
        // Four repeats while held, and the tap itself on release.
        assertEquals(10, copies)
    }

    @Test
    fun aDisabledStepperTakesNothing() = runComposeUiTest {
        themed { Stepper(5, {}, 0..10, "Fewer", "More", enabled = false) }
        onNodeWithContentDescription("Fewer").assertIsNotEnabled()
        onNodeWithContentDescription("More").assertIsNotEnabled()
    }

    @Test
    fun tabsReportTheKeyPicked() = runComposeUiTest {
        var tab by mutableStateOf("old")
        val tabs = listOf(
            TabItem("old", "Old Testament"),
            TabItem("new", "New Testament", icon = null),
            TabItem("apocrypha", "Apocrypha", enabled = false),
        )
        themed { TabRow(tabs, tab, { tab = it }) }
        onNodeWithText("Old Testament").assertIsSelected()
        onNodeWithText("New Testament").assertIsNotSelected().performClick()
        assertEquals("new", tab)
        onNodeWithText("New Testament").assertIsSelected()
        onNodeWithText("Apocrypha").assertIsNotEnabled()
        onNodeWithText("Old Testament").performMouseInput { enter(center) }
        waitForIdle()
    }

    @Test
    fun scrollableTabsKeepEveryTab() = runComposeUiTest {
        var tab by mutableStateOf("a")
        themed(dark = true) {
            TabRow(
                tabs = (1..8).map {
                    TabItem("t$it", "Section $it", icon = vectorResource(IconsRes.drawable.ic_music_note))
                },
                selectedKey = tab,
                onSelect = { tab = it },
                modifier = Modifier.width(320.dp),
                scrollable = true,
            )
        }
        onNodeWithText("Section 2").performClick()
        assertEquals("t2", tab)
        onNodeWithText("Section 8").assertExists()
    }

    @Test
    fun theSearchFieldsEndChangesWithWhatIsHappening() = runComposeUiTest {
        var query by mutableStateOf("")
        var loading by mutableStateOf(false)
        var filters = 0
        themed {
            SearchField(
                query = query,
                onQueryChange = { query = it },
                placeholder = "Search songs",
                clearContentDescription = "Clear",
                loading = loading,
                onFilter = { filters++ },
                filterContentDescription = "Filter",
                noResults = if (query == "zzz") "No songs match “zzz”" else null,
            )
        }
        onNodeWithContentDescription("Filter").performClick()
        assertEquals(1, filters)
        onNode(hasSetTextAction()).performTextInput("zzz")
        onNodeWithText("No songs match “zzz”").assertExists()
        onNodeWithContentDescription("Clear").assertExists()
        onNodeWithContentDescription("Filter").assertDoesNotExist()
        loading = true
        waitForIdle()
        onNodeWithContentDescription("Clear").assertDoesNotExist()
    }

    @Test
    fun aDateFieldOpensThePickerAndTakesTheDayPicked() = runComposeUiTest {
        var date by mutableStateOf<LocalDate?>(null)
        themed {
            DateField(date, { date = it }, "Service date", LABELS, TODAY, placeholder = "No date")
        }
        onNodeWithText("No date").assertExists()
        onNodeWithContentDescription("Choose date").performClick()
        onNodeWithText("Select date").assertExists()
        onNodeWithText("December 2026").assertExists()
        onNodeWithContentDescription("20 December 2026").performClick()
        onNodeWithText("OK").performClick()
        assertEquals(LocalDate(2026, Month.DECEMBER, 20), date)
        onNodeWithText("20 December 2026").assertExists()
        onNodeWithText("Service date").performClick()
        onNodeWithText("Cancel").performClick()
        onNodeWithText("Select date").assertDoesNotExist()
    }

    @Test
    fun thePickerMovesByMonthAndJumpsByYearAndDimsDaysOutOfRange() = runComposeUiTest {
        var picked: LocalDate? = null
        val range = LocalDate(2026, Month.NOVEMBER, 10)..LocalDate(2027, Month.MARCH, 1)
        themed(dark = true) {
            DatePickerDialog(TODAY, { picked = it }, {}, LABELS, TODAY, range = range)
        }
        onNodeWithContentDescription("13 December 2026").assertIsSelected()
        onNodeWithContentDescription("Next month").performClick()
        onNodeWithText("January 2027").assertExists()
        onNodeWithContentDescription("Previous month").performClick()
        onNodeWithContentDescription("Previous month").performClick()
        onNodeWithContentDescription("1 November 2026").assertIsNotEnabled()
        onNodeWithText("November 2026").performClick()
        onNodeWithText("2027").performClick()
        onNodeWithText("November 2027").assertExists()
        onNodeWithText("OK").performClick()
        assertTrue(picked == TODAY)
    }

    private companion object {
        val TODAY = LocalDate(2026, Month.DECEMBER, 13)
        val MONTHS = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December",
        )
        val LABELS = DatePickerLabels(
            title = "Select date",
            cancel = "Cancel",
            confirm = "OK",
            previousMonth = "Previous month",
            nextMonth = "Next month",
            open = "Choose date",
            months = MONTHS,
            weekdays = listOf("M", "T", "W", "T", "F", "S", "S"),
            format = { "${it.day} ${MONTHS[it.month.ordinal]} ${it.year}" },
        )
    }
}
