package com.church.presenter.churchpresentermobile.composables.screenshot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.date.DatePickerDialog
import com.church.presenter.churchpresentermobile.composables.dialog.AlertDialog
import com.church.presenter.churchpresentermobile.composables.dialog.ColorPickerDialog
import com.church.presenter.churchpresentermobile.composables.feedback.Badge
import com.church.presenter.churchpresentermobile.composables.feedback.Banner
import com.church.presenter.churchpresentermobile.composables.feedback.EmptyState
import com.church.presenter.churchpresentermobile.composables.feedback.InlineMessage
import com.church.presenter.churchpresentermobile.composables.feedback.SectionHeader
import com.church.presenter.churchpresentermobile.composables.feedback.Toast
import com.church.presenter.churchpresentermobile.composables.field.TextField
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.model.ColorPickerLabels
import com.church.presenter.churchpresentermobile.composables.model.DatePickerLabels
import com.church.presenter.churchpresentermobile.composables.model.MessageIntent
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_cloud_off_outlined
import com.church.presenter.churchpresentermobile.icons.ic_music_note
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import org.jetbrains.compose.resources.vectorResource
import kotlin.test.Test

/** Messages, toasts, empty states, badges and the dialogs. */
class FeedbackScreenshotTest {

    @Test
    fun messages() {
        screenshot("banner__intents", width = PHONE) {
            Sheet { MessageIntent.entries.forEach { Banner("Song is now live on screen", it) } }
        }
        screenshot("inline-message__intents", width = PHONE) {
            Sheet { MessageIntent.entries.forEach { InlineMessage("The title is too long", it) } }
        }
        screenshot("toast__rest") {
            Sheet {
                Toast("Song is now live on screen")
                Toast("Sent to the desktop app. It will appear in the schedule after the current item ends.")
            }
        }
        screenshot("section-header__rest", width = PHONE) {
            Sheet {
                SectionHeader("Recent", trailing = "12")
                SectionHeader("Older")
            }
        }
        screenshot("badge__counts") {
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08)) {
                listOf(1, 9, 42, 120).forEach { Badge(it) }
            }
        }
    }

    @Test
    fun emptyStates() {
        // An empty state centers itself in its space, so each is its own golden.
        screenshot("empty-state__title-only", surface = WINDOW) {
            EmptyState(vectorResource(IconsRes.drawable.ic_music_note), "No songs yet")
        }
        screenshot("empty-state__with-actions", surface = WINDOW) {
            EmptyState(
                vectorResource(IconsRes.drawable.ic_cloud_off_outlined),
                "Can't reach the computer",
                body = "Check that the desktop app is open on the same network.",
                action = {
                    StandardButton("Try again", {}, hierarchy = ButtonHierarchy.Secondary, fullWidth = true)
                },
                secondaryAction = { StandardButton("Set up", {}, hierarchy = ButtonHierarchy.Tertiary) },
            )
        }
    }

    @Test
    fun dialogs() {
        screenshot("alert-dialog__open", surface = WINDOW, popup = true) {
            AlertDialog(
                title = "Discard changes?",
                text = "Your edits will be lost.",
                onDismissRequest = {},
                dismiss = { StandardButton("Keep editing", {}, hierarchy = ButtonHierarchy.Tertiary) },
                confirm = {
                    StandardButton(
                        "Discard",
                        {},
                        hierarchy = ButtonHierarchy.Tertiary,
                        intent = ButtonIntent.Critical,
                    )
                },
            )
        }
        screenshot("alert-dialog__own-body", surface = WINDOW, popup = true) {
            AlertDialog(
                title = "Rename canvas",
                onDismissRequest = {},
                dismiss = { StandardButton("Cancel", {}, hierarchy = ButtonHierarchy.Tertiary) },
                confirm = { StandardButton("Save", {}, hierarchy = ButtonHierarchy.Tertiary) },
                icon = { Icon(vectorResource(IconsRes.drawable.ic_music_note), contentDescription = null) },
            ) {
                TextField(value = "Sunday morning", onValueChange = {}, label = "Name")
            }
        }
        screenshot("color-picker-dialog__open", surface = WINDOW, popup = true) {
            ColorPickerDialog(
                Color(0xFF107636),
                {},
                {},
                ColorPickerLabels("Background color", "Red", "Green", "Blue", "Hex", "Not a color", "Save", "Cancel"),
                presets = listOf(Color(0xFF000000), Color(0xFFFFFFFF), Color(0xFF107636), Color(0xFF1D4ED8)),
            )
        }
        // A month long past, so the device's today never rings a day and the golden stays put.
        screenshot("date-picker-dialog__open", surface = WINDOW, popup = true) {
            DatePickerDialog(
                LocalDate(2020, Month.MARCH, 15),
                {},
                {},
                DatePickerLabels("Select date", "Cancel", "OK", "Choose date") { "${it.day} March ${it.year}" },
            )
        }
    }

    private companion object {
        val WINDOW = DpSize(400.dp, 720.dp)
    }
}
