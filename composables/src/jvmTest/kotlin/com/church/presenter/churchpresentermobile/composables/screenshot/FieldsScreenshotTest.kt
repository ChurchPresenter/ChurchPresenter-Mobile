package com.church.presenter.churchpresentermobile.composables.screenshot

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.church.presenter.churchpresentermobile.composables.date.DateField
import com.church.presenter.churchpresentermobile.composables.field.ColorField
import com.church.presenter.churchpresentermobile.composables.field.PasswordField
import com.church.presenter.churchpresentermobile.composables.field.SearchField
import com.church.presenter.churchpresentermobile.composables.field.TextField
import com.church.presenter.churchpresentermobile.composables.input.Stepper
import com.church.presenter.churchpresentermobile.composables.menu.Dropdown
import com.church.presenter.churchpresentermobile.composables.model.ColorPickerLabels
import com.church.presenter.churchpresentermobile.composables.model.DatePickerLabels
import com.church.presenter.churchpresentermobile.composables.model.MenuEntry
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_music_note
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import org.jetbrains.compose.resources.vectorResource
import kotlin.test.Test

/** The Inputs page's fields, each in each state, every variant on one sheet. */
class FieldsScreenshotTest {

    @Test
    fun textFields() {
        val variants = listOf("", "Amazing Grace")
        stateSheets("text-field", variants, width = PHONE) { value, source, enabled ->
            TextField(
                value,
                {},
                label = "Title",
                placeholder = "Song title",
                leadingIcon = vectorResource(IconsRes.drawable.ic_music_note),
                enabled = enabled,
                interactionSource = source,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        screenshot("text-field__messages", width = PHONE) {
            Sheet {
                TextField(
                    "Amazing Grace",
                    {},
                    label = "Title",
                    helper = "Shown on the slide",
                    modifier = Modifier.fillMaxWidth(),
                )
                TextField("", {}, label = "Title", error = "A title is needed", modifier = Modifier.fillMaxWidth())
                TextField(
                    "Amazing Grace (2)",
                    {},
                    label = "Title",
                    warning = "A song has this title",
                    modifier = Modifier.fillMaxWidth(),
                )
                TextField("42", {}, label = "Number", readOnly = true, modifier = Modifier.fillMaxWidth())
                TextField(
                    "Verse 1\nVerse 2",
                    {},
                    label = "Lyrics",
                    multiline = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    @Test
    fun searchFields() {
        stateSheets("search-field", listOf("", "grace"), width = PHONE) { query, source, enabled ->
            SearchField(
                query,
                {},
                "Search songs",
                "Clear",
                interactionSource = source,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        screenshot("search-field__extras", width = PHONE, prepare = spinning) {
            Sheet {
                SearchField("grace", {}, "Search songs", "Clear", loading = true, modifier = Modifier.fillMaxWidth())
                SearchField(
                    "",
                    {},
                    "Search songs",
                    "Clear",
                    onFilter = {},
                    filterContentDescription = "Filter",
                    modifier = Modifier.fillMaxWidth(),
                )
                SearchField(
                    "zzz",
                    {},
                    "Search songs",
                    "Clear",
                    noResults = "No songs match",
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    @Test
    fun passwordFields() {
        stateSheets("password-field", listOf("", "secret"), width = PHONE) { value, source, enabled ->
            PasswordField(
                value,
                {},
                "API key",
                "Show",
                "Hide",
                enabled = enabled,
                interactionSource = source,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        screenshot("password-field__messages", width = PHONE) {
            Sheet {
                PasswordField(
                    "secret",
                    {},
                    "API key",
                    "Show",
                    "Hide",
                    helper = "From the desktop app",
                    modifier = Modifier.fillMaxWidth(),
                )
                PasswordField(
                    "x",
                    {},
                    "API key",
                    "Show",
                    "Hide",
                    error = "Wrong key",
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    @Test
    fun pickerFields() {
        val colors = ColorPickerLabels("Color", "Red", "Green", "Blue", "Hex", "Not a color", "Save", "Cancel")
        val dates = DatePickerLabels(
            "Select date",
            "Cancel",
            "OK",
            "Choose date",
        ) { "${it.day} ${it.month.name} ${it.year}" }
        val books = listOf(MenuEntry.Item("hymns", "Hymns"), MenuEntry.Item("psalms", "Psalms"))
        stateSheets("picker-fields", listOf(0, 1, 2), width = PHONE) { kind, source, enabled ->
            when (kind) {
                0 -> ColorField(
                    Color(0xFF107636),
                    {},
                    "Background",
                    colors,
                    enabled = enabled,
                    interactionSource = source,
                    modifier = Modifier.fillMaxWidth(),
                )
                1 -> DateField(
                    LocalDate(2020, Month.MARCH, 15),
                    {},
                    "Service date",
                    dates,
                    enabled = enabled,
                    interactionSource = source,
                    modifier = Modifier.fillMaxWidth(),
                )
                else -> Dropdown(
                    "hymns",
                    books,
                    {},
                    "Songbook",
                    enabled = enabled,
                    interactionSource = source,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        screenshot("picker-fields__empty", width = PHONE) {
            Sheet {
                ColorField(null, {}, "Background", colors, modifier = Modifier.fillMaxWidth())
                DateField(null, {}, "Service date", dates, placeholder = "No date", modifier = Modifier.fillMaxWidth())
                Dropdown(
                    null,
                    books,
                    {},
                    "Songbook",
                    placeholder = "Pick a songbook",
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    @Test
    fun steppers() {
        screenshot("stepper__rest") {
            Sheet {
                Stepper(3, {}, 1..10, "Fewer", "More")
                Stepper(1, {}, 1..10, "Fewer", "More")
                Stepper(10, {}, 1..10, "Fewer", "More")
            }
        }
        screenshot("stepper__disabled") { Stepper(3, {}, 1..10, "Fewer", "More", enabled = false) }
    }
}
