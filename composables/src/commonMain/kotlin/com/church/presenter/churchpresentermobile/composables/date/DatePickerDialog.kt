package com.church.presenter.churchpresentermobile.composables.date

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerColors
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.defaults.MobileAlertDialogDefaults
import com.church.presenter.churchpresentermobile.composables.defaults.MobileDatePickerDefaults
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.DatePickerLabels
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import kotlinx.datetime.LocalDate
import androidx.compose.material3.DatePickerDialog as MaterialDatePickerDialog

/**
 * Pick a day, from the Date picker board: Material3's [MaterialDatePickerDialog] and
 * [DatePicker], restyled, with the picked date in the header, a month row, and the month's
 * grid of days. The month and weekday names, the month buttons' descriptions and the first
 * day of the week are Material's, in the device's language; today is the device's today.
 *
 * @param initial the day picked when it opens, and its month shown; null picks none and
 *   shows this month.
 * @param onPick called with the day on OK.
 * @param onDismiss called on Cancel, a tap outside or back.
 * @param labels the dialog's words.
 * @param modifier applied to the dialog's card.
 * @param range the days that can be picked; the rest are dimmed, and the year list offers only
 *   its years.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerDialog(
    initial: LocalDate?,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    labels: DatePickerLabels,
    modifier: Modifier = Modifier,
    range: ClosedRange<LocalDate>? = null,
) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial?.let(::pickerMillis),
        yearRange = range?.let { it.start.year..it.endInclusive.year } ?: DatePickerDefaults.YearRange,
        selectableDates = remember(range) {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = pickable(pickerDate(utcTimeMillis), range)
                override fun isSelectableYear(year: Int) =
                    range == null || year in range.start.year..range.endInclusive.year
            }
        },
    )
    val colors = boardDatePickerColors()
    val picked = state.selectedDateMillis?.let(::pickerDate)
    MaterialDatePickerDialog(
        onDismissRequest = onDismiss,
        // Both answers in one slot, safe one first: Material's desktop dialog orders its two
        // slots the other way round from its AlertDialog.
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(MobileAlertDialogDefaults.ActionGap)) {
                StandardButton(labels.cancel, onDismiss, hierarchy = ButtonHierarchy.Tertiary)
                StandardButton(
                    labels.confirm,
                    { picked?.let(onPick) },
                    hierarchy = ButtonHierarchy.Tertiary,
                    enabled = picked != null,
                )
            }
        },
        modifier = modifier.border(1.dp, AppTheme.colors.border, AppTheme.shapes.radius24),
        shape = AppTheme.shapes.radius24,
        tonalElevation = 0.dp,
        colors = colors,
    ) {
        DatePicker(
            state = state,
            colors = colors,
            title = {
                Text(
                    text = labels.title,
                    modifier = Modifier.padding(MobileDatePickerDefaults.HeaderPadding),
                    style = AppTheme.typography.caption,
                )
            },
            headline = {
                Text(
                    text = picked?.let(labels.format).orEmpty(),
                    modifier = Modifier.padding(MobileDatePickerDefaults.HeadlinePadding),
                    style = AppTheme.typography.titleLarge,
                )
            },
            showModeToggle = false,
        )
    }
}

/** The board's colors for Material's date picker. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun boardDatePickerColors(): DatePickerColors {
    val colors = AppTheme.colors
    return DatePickerDefaults.colors(
        containerColor = colors.surface,
        titleContentColor = colors.muted,
        headlineContentColor = colors.text,
        weekdayContentColor = colors.muted,
        subheadContentColor = colors.muted,
        navigationContentColor = colors.secondary,
        yearContentColor = colors.text,
        disabledYearContentColor = colors.onDisabled,
        currentYearContentColor = colors.accent,
        selectedYearContentColor = colors.onAccent,
        selectedYearContainerColor = colors.accent,
        dayContentColor = colors.text,
        disabledDayContentColor = colors.onDisabled,
        selectedDayContentColor = colors.onAccent,
        selectedDayContainerColor = colors.accent,
        todayContentColor = colors.accent,
        todayDateBorderColor = colors.accent,
        dividerColor = colors.border,
    )
}

