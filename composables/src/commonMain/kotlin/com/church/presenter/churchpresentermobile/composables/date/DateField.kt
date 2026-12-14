package com.church.presenter.churchpresentermobile.composables.date

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.church.presenter.churchpresentermobile.composables.field.FieldIconButton
import com.church.presenter.churchpresentermobile.composables.field.PickerField
import com.church.presenter.churchpresentermobile.composables.model.DatePickerLabels
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_calendar_month_outlined
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.vectorResource

/**
 * A date, from the Field variants board: a read-only field with the date in long form and
 * a calendar button; tapping either opens the [DatePickerDialog].
 *
 * @param date the date shown, or null for none.
 * @param onPick called with the day picked.
 * @param label the field's label.
 * @param labels the picker's words, and the long-form date.
 * @param today drawn with a ring in the picker, and shown first when [date] is null.
 * @param modifier applied to the field.
 * @param placeholder shown when [date] is null.
 * @param range the days that can be picked.
 * @param firstDayOfWeek the locale's first day of the week.
 * @param enabled whether it can be opened.
 * @param interactionSource drives the field's hover look.
 */
@Composable
fun DateField(
    date: LocalDate?,
    onPick: (LocalDate) -> Unit,
    label: String?,
    labels: DatePickerLabels,
    today: LocalDate,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    range: ClosedRange<LocalDate>? = null,
    firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    var picking by remember { mutableStateOf(false) }
    PickerField(
        label = label,
        text = date?.let(labels.format),
        placeholder = placeholder,
        open = picking,
        onOpen = { picking = true },
        modifier = modifier,
        enabled = enabled,
        interactionSource = interactionSource,
        trailing = {
            FieldIconButton(
                icon = vectorResource(IconsRes.drawable.ic_calendar_month_outlined),
                contentDescription = labels.open,
                onClick = { picking = true },
                enabled = enabled,
            )
        },
    )
    if (picking) {
        DatePickerDialog(
            initial = date ?: today,
            onPick = {
                picking = false
                onPick(it)
            },
            onDismiss = { picking = false },
            labels = labels,
            today = today,
            range = range,
            firstDayOfWeek = firstDayOfWeek,
        )
    }
}
