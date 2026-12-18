@file:OptIn(ExperimentalTestApi::class)

package com.church.presenter.churchpresentermobile.composables

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.composables.button.FloatingActionButton
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.dialog.AlertDialog
import com.church.presenter.churchpresentermobile.composables.field.PasswordField
import com.church.presenter.churchpresentermobile.composables.field.SearchField
import com.church.presenter.churchpresentermobile.composables.field.TextField
import com.church.presenter.churchpresentermobile.composables.input.Stepper
import com.church.presenter.churchpresentermobile.composables.list.ListRow
import com.church.presenter.churchpresentermobile.composables.menu.Menu
import com.church.presenter.churchpresentermobile.composables.model.HeaderNavigation
import com.church.presenter.churchpresentermobile.composables.model.ProgressStatus
import com.church.presenter.churchpresentermobile.composables.navigation.ScreenHeader
import com.church.presenter.churchpresentermobile.composables.navigation.Tab
import com.church.presenter.churchpresentermobile.composables.progress.CircularProgress
import com.church.presenter.churchpresentermobile.composables.progress.ProgressSpinner
import com.church.presenter.churchpresentermobile.composables.selection.ChoiceCard
import com.church.presenter.churchpresentermobile.composables.selection.OptionTile
import com.church.presenter.churchpresentermobile.composables.selection.Slider
import com.church.presenter.churchpresentermobile.composables.selection.SliderRow
import com.church.presenter.churchpresentermobile.composables.selection.Switch
import com.church.presenter.churchpresentermobile.composables.selection.ToggleRow
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_music_note
import org.jetbrains.compose.resources.vectorResource
import kotlin.test.Test

/**
 * Each component left alone while the screen around it recomposes for a reason of its own — a
 * clock ticking, a list refreshing beside it. Its inputs are unchanged, so it must keep showing
 * what it showed: a slider that jumped back, a field that lost its text or a switch that flipped
 * would be the operator's control changing under them.
 */
class RecompositionTest {

    /**
     * Composes [content], then moves the count it is handed. [content] shows the count with [Ticker],
     * so it re-runs as a screen's body does, and the components it calls get the same inputs as before.
     */
    private fun ComposeUiTest.besideAChange(content: @Composable (tick: Int) -> Unit) {
        var tick by mutableIntStateOf(0)
        themed {
            Column { content(tick) }
        }
        tick++
        waitForIdle()
        onNodeWithText("tick 1").assertIsDisplayed()
    }

    @Test
    fun aSliderKeepsItsValue() = runComposeUiTest {
        besideAChange { tick ->
            Ticker(tick)
            Slider(value = 0.25f, onValueChange = {})
        }

        onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo(0.25f, 0f..1f)))
            .assertIsDisplayed()
    }

    @Test
    fun aSliderRowKeepsItsLabelAndReading() = runComposeUiTest {
        besideAChange { tick ->
            Ticker(tick)
            SliderRow(label = "Font size", value = 0.5f, onValueChange = {}, valueText = "50%")
        }

        onNodeWithText("Font size").assertIsDisplayed()
        onNodeWithText("50%").assertIsDisplayed()
    }

    @Test
    fun anOpenMenuStaysOpen() = runComposeUiTest {
        besideAChange { tick ->
            Ticker(tick)
            Menu(expanded = true, onDismiss = {}) {
                Text("Rename")
            }
        }

        onNodeWithText("Rename").assertIsDisplayed()
    }

    @Test
    fun aDialogKeepsItsWords() = runComposeUiTest {
        besideAChange { tick ->
            Ticker(tick)
            AlertDialog(
                title = "Delete song?",
                onDismissRequest = {},
                confirm = { Text("Delete") },
                text = "It is removed from every schedule.",
                dismiss = { Text("Keep") },
            )
        }

        onNodeWithText("Delete song?").assertIsDisplayed()
        onNodeWithText("It is removed from every schedule.").assertIsDisplayed()
        onNodeWithText("Keep").assertIsDisplayed()
    }

    @Test
    fun aDialogWithItsOwnContentKeepsIt() = runComposeUiTest {
        besideAChange { tick ->
            Ticker(tick)
            AlertDialog(title = "Pick a book", onDismissRequest = {}, confirm = { Text("Done") }) {
                Text("Genesis")
            }
        }

        onNodeWithText("Pick a book").assertIsDisplayed()
        onNodeWithText("Genesis").assertIsDisplayed()
    }

    @Test
    fun fieldsKeepWhatWasTyped() = runComposeUiTest {
        besideAChange { tick ->
            Ticker(tick)
            TextField(value = "Amazing Grace", onValueChange = {}, label = "Title")
            SearchField(query = "grace", onQueryChange = {}, placeholder = "Search", clearContentDescription = "Clear")
            PasswordField(
                value = "secret",
                onValueChange = {},
                label = "API key",
                showContentDescription = "Show key",
                hideContentDescription = "Hide key",
            )
        }

        onNodeWithText("Amazing Grace").assertIsDisplayed()
        onNodeWithText("grace").assertIsDisplayed()
        onNodeWithContentDescription("Clear").assertIsDisplayed()
        onNodeWithContentDescription("Show key").assertIsDisplayed()
    }

    @Test
    fun aHeaderKeepsItsTitleAndNavigation() = runComposeUiTest {
        besideAChange { tick ->
            Ticker(tick)
            ScreenHeader(
                title = "Songs",
                subtitle = "Hymns",
                navigation = HeaderNavigation.Back,
                navigationDescription = "Back",
            )
        }

        onNodeWithText("Songs").assertIsDisplayed()
        onNodeWithText("Hymns").assertIsDisplayed()
        onNodeWithContentDescription("Back").assertIsDisplayed()
    }

    @Test
    fun aSelectedRowStaysSelected() = runComposeUiTest {
        besideAChange { tick ->
            Ticker(tick)
            ListRow(headline = "Amazing Grace", onClick = {}, supporting = "Hymn 42", selected = true)
        }

        onNodeWithText("Amazing Grace").assertIsDisplayed()
        onNodeWithText("Hymn 42").assertIsDisplayed()
    }

    @Test
    fun buttonsKeepTheirLabels() = runComposeUiTest {
        besideAChange { tick ->
            Ticker(tick)
            val note = vectorResource(IconsRes.drawable.ic_music_note)
            FloatingActionButton(icon = note, contentDescription = "Add song", onClick = {}, badge = 2)
            IconButton(icon = note, contentDescription = "Play", onClick = {})
        }

        onNodeWithContentDescription("Add song", useUnmergedTree = true).assertIsDisplayed()
        onNodeWithContentDescription("Play").assertIsDisplayed()
    }

    @Test
    fun switchesKeepTheirState() = runComposeUiTest {
        besideAChange { tick ->
            Ticker(tick)
            ToggleRow(label = "Show chords", checked = true, onCheckedChange = {}, description = "On every slide")
            Switch(checked = false, onCheckedChange = {})
        }

        onNodeWithText("Show chords").assertIsDisplayed()
        onNodeWithText("On every slide").assertIsDisplayed()
    }

    @Test
    fun aStepperKeepsItsNumber() = runComposeUiTest {
        besideAChange { tick ->
            Ticker(tick)
            Stepper(
                value = 3,
                onValueChange = {},
                range = 1..10,
                decreaseContentDescription = "Fewer",
                increaseContentDescription = "More",
            )
        }

        onNodeWithText("3").assertIsDisplayed()
        onNodeWithContentDescription("Fewer").assertIsDisplayed()
        onNodeWithContentDescription("More").assertIsDisplayed()
    }

    @Test
    fun aSelectedTabAndChoiceStaySelected() = runComposeUiTest {
        besideAChange { tick ->
            Ticker(tick)
            Tab(label = "Bible", selected = true, onClick = {})
            ChoiceCard(title = "Remote", selected = true, onClick = {}, description = "Drive the desktop")
            OptionTile(title = "Standalone", selected = false, onClick = {})
        }

        onNodeWithText("Bible").assertIsSelected()
        onNodeWithText("Drive the desktop").assertIsDisplayed()
        onNodeWithText("Standalone").assertIsDisplayed()
    }

    @Test
    fun progressKeepsItsReading() = runComposeUiTest {
        besideAChange { tick ->
            Ticker(tick)
            CircularProgress(progress = 0.4f, status = ProgressStatus.Running)
            ProgressSpinner(contentDescription = "Loading")
        }

        onNodeWithContentDescription("Loading").assertIsDisplayed()
    }

    /** A line that changes on every tick, beside the component under test. */
    @Composable
    private fun Ticker(tick: Int) = Text("tick $tick")
}
