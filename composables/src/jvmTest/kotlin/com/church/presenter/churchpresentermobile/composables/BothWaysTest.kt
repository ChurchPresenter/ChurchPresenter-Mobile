@file:OptIn(ExperimentalTestApi::class)

package com.church.presenter.churchpresentermobile.composables

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.chip.FilterChip
import com.church.presenter.churchpresentermobile.composables.date.DateField
import com.church.presenter.churchpresentermobile.composables.field.ColorField
import com.church.presenter.churchpresentermobile.composables.field.FieldIconButton
import com.church.presenter.churchpresentermobile.composables.field.PasswordField
import com.church.presenter.churchpresentermobile.composables.field.SearchField
import com.church.presenter.churchpresentermobile.composables.field.TextField
import com.church.presenter.churchpresentermobile.composables.list.SelectionBar
import com.church.presenter.churchpresentermobile.composables.live.LiveChip
import com.church.presenter.churchpresentermobile.composables.model.ColorPickerLabels
import com.church.presenter.churchpresentermobile.composables.model.DatePickerLabels
import com.church.presenter.churchpresentermobile.composables.model.HeaderNavigation
import com.church.presenter.churchpresentermobile.composables.model.LiveState
import com.church.presenter.churchpresentermobile.composables.navigation.ScreenHeader
import com.church.presenter.churchpresentermobile.composables.navigation.Tab
import com.church.presenter.churchpresentermobile.composables.progress.ProgressSpinner
import com.church.presenter.churchpresentermobile.composables.selection.Checkbox
import com.church.presenter.churchpresentermobile.composables.selection.ChoiceCard
import com.church.presenter.churchpresentermobile.composables.selection.OptionTile
import com.church.presenter.churchpresentermobile.composables.selection.RadioButton
import com.church.presenter.churchpresentermobile.composables.selection.Switch
import com.church.presenter.churchpresentermobile.composables.selection.ToggleRow
import com.church.presenter.churchpresentermobile.composables.selection.TriStateCheckbox
import com.church.presenter.churchpresentermobile.composables.sheet.SheetAction
import com.church.presenter.churchpresentermobile.composables.surface.Card
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_music_note
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.vectorResource
import kotlin.test.Test

/**
 * Each component used both ways a screen uses it: left at its defaults, and with every option
 * given. A default that quietly stopped applying, or an option that stopped reaching the screen,
 * shows up here as a missing label, an error line that never appeared or a control that should
 * have been disabled.
 */
class BothWaysTest {

    @Test
    fun aDateFieldShowsItsPlaceholderAndCanBeSwitchedOff() = runComposeUiTest {
        themed {
            Column {
                DateField(date = null, onPick = {}, label = "Service", labels = DATE_LABELS)
                DateField(
                    date = null,
                    onPick = {},
                    label = "Rehearsal",
                    labels = DATE_LABELS,
                    modifier = Modifier.testTag(OFF),
                    placeholder = "Pick a day",
                    range = LocalDate(2026, 1, 1)..LocalDate(2026, 12, 31),
                    enabled = false,
                )
            }
        }

        onNodeWithText("Service").assertIsDisplayed()
        onNodeWithText("Pick a day").assertIsDisplayed()
    }

    @Test
    fun choicesShowTheirWordsAndCanBeSwitchedOff() = runComposeUiTest {
        themed {
            Column {
                ChoiceCard(title = "Remote", selected = true, onClick = {})
                ChoiceCard(title = "Offline", selected = false, onClick = {}, multi = true, enabled = false)
                OptionTile(title = "Hymns", selected = true, onClick = {}, description = "Every hymnal")
                OptionTile(title = "Psalms", selected = false, onClick = {}, multi = true, enabled = false)
            }
        }

        onNodeWithText("Remote").assertIsDisplayed()
        onNodeWithText("Offline").assertIsNotEnabled()
        onNodeWithText("Every hymnal").assertIsDisplayed()
        onNodeWithText("Psalms").assertIsNotEnabled()
    }

    @Test
    fun checkMarksShowTheirLabelsAndCanBeSwitchedOff() = runComposeUiTest {
        themed {
            Column {
                Checkbox(checked = true, onCheckedChange = {}, label = "Chords")
                Checkbox(checked = false, onCheckedChange = {}, modifier = Modifier.testTag(OFF), enabled = false)
                TriStateCheckbox(state = ToggleableState.Indeterminate, onClick = {}, label = "Some books")
                TriStateCheckbox(state = ToggleableState.Off, onClick = {}, enabled = false, error = true)
                RadioButton(selected = true, onClick = {}, label = "Hymns")
                RadioButton(selected = false, onClick = {}, modifier = Modifier.testTag(RADIO), enabled = false)
            }
        }

        onNodeWithText("Chords").assertIsOn()
        onNodeWithTag(OFF).assertIsNotEnabled()
        onNodeWithText("Some books").assertIsDisplayed()
        onNodeWithText("Hymns").assertIsDisplayed()
        onNodeWithTag(RADIO).assertIsNotEnabled()
    }

    @Test
    fun fieldsShowTheirErrorsAndCanBeSwitchedOff() = runComposeUiTest {
        themed {
            Column {
                PasswordField(
                    value = "",
                    onValueChange = {},
                    label = "API key",
                    showContentDescription = "Show key",
                    hideContentDescription = "Hide key",
                    modifier = Modifier.testTag(OFF),
                    error = "The desktop refused this key",
                    enabled = false,
                )
                SearchField(
                    query = "",
                    onQueryChange = {},
                    placeholder = "Search songs",
                    clearContentDescription = "Clear",
                    modifier = Modifier.testTag(SEARCH),
                )
                TextField(
                    value = "1234",
                    onValueChange = {},
                    label = "PIN",
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardActions = KeyboardActions(onDone = {}),
                )
            }
        }

        onNodeWithText("The desktop refused this key").assertIsDisplayed()
        onNodeWithText("Search songs").assertIsDisplayed()
        onNodeWithText("PIN").assertIsDisplayed()
    }

    @Test
    fun aColorFieldShowsItsLabelAndCanBeSwitchedOff() = runComposeUiTest {
        themed {
            Column {
                ColorField(color = Color.Black, onColorChange = {}, label = "Text", labels = COLOR_LABELS)
                ColorField(
                    color = null,
                    onColorChange = {},
                    label = "Background",
                    labels = COLOR_LABELS,
                    presets = listOf(Color.White, Color.Black),
                    enabled = false,
                )
            }
        }

        onNodeWithText("Text").assertIsDisplayed()
        onNodeWithText("Background").assertIsDisplayed()
    }

    @Test
    fun rowsAndHeadersShowTheirWordsAndCanBeSwitchedOff() = runComposeUiTest {
        themed {
            Column {
                ToggleRow(label = "Chords", checked = true, onCheckedChange = {})
                ToggleRow(
                    label = "Captions",
                    checked = false,
                    onCheckedChange = {},
                    modifier = Modifier.testTag(OFF),
                    enabled = false,
                )
                ScreenHeader(title = "Bible")
                ScreenHeader(title = "Settings", subtitle = "This phone", navigation = HeaderNavigation.Back)
                SelectionBar(countText = "2 selected", onClear = {}, clearContentDescription = "Clear selection")
                Tab(label = "Songs", selected = false, onClick = {}, enabled = false)
            }
        }

        onNodeWithText("Chords").assertIsDisplayed()
        onNodeWithText("Bible").assertIsDisplayed()
        onNodeWithText("This phone").assertIsDisplayed()
        onNodeWithText("2 selected").assertIsDisplayed()
        onNodeWithContentDescription("Clear selection").assertIsDisplayed()
        onNodeWithText("Songs").assertIsNotEnabled()
    }

    @Test
    fun buttonsAndChipsShowTheirLabelsAndCanBeSwitchedOff() = runComposeUiTest {
        themed {
            val note = vectorResource(IconsRes.drawable.ic_music_note)
            Column {
                IconButton(icon = note, contentDescription = "Play", onClick = {})
                IconButton(icon = note, contentDescription = "Stop", onClick = {}, modifier = Modifier, enabled = false)
                StandardButton(text = "Project", onClick = {})
                StandardButton(text = "Add", onClick = {}, modifier = Modifier.testTag(OFF), enabled = false)
                SheetAction(text = "Rename", onClick = {})
                SheetAction(text = "Delete", onClick = {}, icon = note, danger = true, enabled = false)
                FilterChip(label = "Hymns", selected = true, onSelectedChange = {})
                FilterChip(
                    label = "Psalms",
                    selected = false,
                    onSelectedChange = {},
                    modifier = Modifier,
                    enabled = false,
                )
                FieldIconButton(icon = note, contentDescription = "Pick", onClick = {}, enabled = false)
                Switch(checked = true, onCheckedChange = {}, modifier = Modifier.testTag(SWITCH))
            }
        }

        onNodeWithContentDescription("Play").assertIsEnabled()
        onNodeWithContentDescription("Stop").assertIsNotEnabled()
        onNodeWithText("Project").assertIsDisplayed()
        onNodeWithTag(OFF).assertIsNotEnabled()
        onNodeWithText("Rename").assertIsDisplayed()
        onNodeWithText("Delete").assertIsNotEnabled()
        onNodeWithText("Psalms").assertIsNotEnabled()
        onNodeWithContentDescription("Pick").assertIsNotEnabled()
        onNodeWithTag(SWITCH).assertIsOn()
    }

    @Test
    fun cardsChipsAndSpinnersShowWhatTheyHold() = runComposeUiTest {
        themed {
            Column {
                Card { Text("Tonight") }
                Card(onClick = {}, enabled = false, modifier = Modifier.testTag(OFF)) { Text("Tomorrow") }
                LiveChip(state = LiveState.Live, label = "Live", onClick = {}, position = "2 / 4")
                ProgressSpinner(color = Color.Red, contentDescription = "Saving")
            }
        }

        onNodeWithText("Tonight").assertIsDisplayed()
        onNodeWithTag(OFF).assertIsNotEnabled()
        onNodeWithText("LIVE").assertIsDisplayed()
        onNodeWithText("2 / 4").assertIsDisplayed()
        onNodeWithContentDescription("Saving").assertIsDisplayed()
    }

    private companion object {
        const val OFF = "off"
        const val RADIO = "radio"
        const val SEARCH = "search"
        const val SWITCH = "switch"

        val DATE_LABELS = DatePickerLabels(
            title = "Select date",
            cancel = "Cancel",
            confirm = "OK",
            open = "Choose date",
            format = { "${it.day}/${it.month.ordinal + 1}/${it.year}" },
        )

        val COLOR_LABELS = ColorPickerLabels(
            title = "Background color",
            red = "Red",
            green = "Green",
            blue = "Blue",
            hex = "Hex",
            invalidHex = "Not a color",
            save = "Save",
            cancel = "Cancel",
        )
    }
}
