package com.church.presenter.churchpresentermobile.composables.model

import androidx.compose.runtime.Immutable
import kotlinx.datetime.LocalDate

// The words components show. A component carries no text of its own: the app passes
// these in from its string resources, so they are translated with the rest of it.

/**
 * The words a ColorPickerDialog shows.
 *
 * @property title the dialog's title: "Background color".
 * @property red the red slider's label.
 * @property green the green slider's label.
 * @property blue the blue slider's label.
 * @property hex the hex field's label.
 * @property invalidHex the hex field's error when the value is not a color.
 * @property save the confirming button.
 * @property cancel the dismissing button.
 */
@Immutable
data class ColorPickerLabels(
    val title: String,
    val red: String,
    val green: String,
    val blue: String,
    val hex: String,
    val invalidHex: String,
    val save: String,
    val cancel: String,
)

/**
 * What a screen reader says for each of a LiveBar's buttons.
 *
 * @property previous the previous-slide button.
 * @property next the next-slide button.
 * @property blank the blank-the-screen toggle.
 */
@Immutable
data class LiveBarLabels(val previous: String, val next: String, val blank: String)

/**
 * The words on a failed UploadOverlay's buttons.
 *
 * @property retry the button that tries again.
 * @property cancel the button that gives up.
 */
@Immutable
data class UploadOverlayLabels(val retry: String, val cancel: String)

/**
 * The words of the date picker and date field, from the caller's string resources.
 *
 * @property title the caption over the picked date: "Select date".
 * @property cancel the Cancel button.
 * @property confirm the OK button.
 * @property previousMonth what a screen reader says for the previous-month button.
 * @property nextMonth what a screen reader says for the next-month button.
 * @property open what a screen reader says for the date field's calendar button.
 * @property months the twelve month names, January first.
 * @property weekdays the seven one- or two-letter day names, Monday first.
 * @property format the date in long form: "Sunday, 14 December 2026".
 */
@Immutable
data class DatePickerLabels(
    val title: String,
    val cancel: String,
    val confirm: String,
    val previousMonth: String,
    val nextMonth: String,
    val open: String,
    val months: List<String>,
    val weekdays: List<String>,
    val format: (LocalDate) -> String,
)
