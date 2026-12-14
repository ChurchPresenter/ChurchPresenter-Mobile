package com.church.presenter.churchpresentermobile.composables.date

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.defaults.DatePickerDefaults
import com.church.presenter.churchpresentermobile.composables.dialog.DialogCard
import com.church.presenter.churchpresentermobile.composables.foundation.animatedStateFill
import com.church.presenter.churchpresentermobile.composables.foundation.TintedIcon
import com.church.presenter.churchpresentermobile.composables.foundation.focusRing
import com.church.presenter.churchpresentermobile.composables.foundation.rememberControlState
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.DatePickerLabels
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_arrow_down
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_arrow_left
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_arrow_right
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import org.jetbrains.compose.resources.vectorResource

/** Years a year list offers with no range: this many either side of the shown one. */
private const val YEARS_AROUND = 50

/** The month chevron while the year list is open. */
private const val HALF_TURN = 180f

/** The years the year list offers. */
internal fun yearChoices(shown: Int, range: ClosedRange<LocalDate>?): IntRange =
    range?.let { it.start.year..it.endInclusive.year } ?: (shown - YEARS_AROUND)..(shown + YEARS_AROUND)

/**
 * Pick a day, from the Date picker board: a 336dp dialog with the picked date in the
 * header, a month row, and the month's grid of 40dp days. Built on foundation, not
 * Material's DatePicker.
 *
 * @param initial the day picked when it opens; its month is shown.
 * @param onPick called with the day on OK.
 * @param onDismiss called on Cancel, a tap outside or back.
 * @param labels the dialog's words.
 * @param today drawn with a ring.
 * @param modifier applied to the dialog's card.
 * @param range the days that can be picked; the rest are dimmed.
 * @param firstDayOfWeek the locale's first day of the week.
 */
@Composable
fun DatePickerDialog(
    initial: LocalDate,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    labels: DatePickerLabels,
    today: LocalDate,
    modifier: Modifier = Modifier,
    range: ClosedRange<LocalDate>? = null,
    firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
) {
    DialogCard(onDismiss, modifier, maxWidth = DatePickerDefaults.Width) {
        DatePickerContent(initial, onPick, onDismiss, labels, today, range, firstDayOfWeek)
    }
}

/** The dialog's content, without the window. */
@Composable
internal fun DatePickerContent(
    initial: LocalDate,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    labels: DatePickerLabels,
    today: LocalDate,
    range: ClosedRange<LocalDate>?,
    firstDayOfWeek: DayOfWeek,
) {
    var picked by remember { mutableStateOf(initial) }
    var month by remember { mutableStateOf(firstOfMonth(initial)) }
    var choosingYear by remember { mutableStateOf(false) }
    val colors = AppTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(DatePickerDefaults.Gap)) {
        BasicText(labels.title, style = AppTheme.typography.caption.copy(color = colors.muted))
        BasicText(labels.format(picked), style = AppTheme.typography.titleLarge.copy(color = colors.text))
        Box(Modifier.fillMaxWidth().size(DatePickerDefaults.Hairline).background(colors.border))
        MonthRow(month, labels, choosingYear, onToggleYears = { choosingYear = !choosingYear }) {
            month = shiftMonth(month, it)
        }
        if (choosingYear) {
            YearList(month.year, yearChoices(month.year, range)) {
                month = LocalDate(it, month.month, 1)
                choosingYear = false
            }
        } else {
            MonthGrid(month, picked, today, range, labels, firstDayOfWeek) { picked = it }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DatePickerDefaults.Gap, Alignment.End),
        ) {
            StandardButton(labels.cancel, onDismiss, hierarchy = ButtonHierarchy.Tertiary)
            StandardButton(labels.confirm, { onPick(picked) }, hierarchy = ButtonHierarchy.Tertiary)
        }
    }
}

@Composable
private fun MonthRow(
    month: LocalDate,
    labels: DatePickerLabels,
    choosingYear: Boolean,
    onToggleYears: () -> Unit,
    onShift: (Int) -> Unit,
) {
    val colors = AppTheme.colors
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = DatePickerDefaults.Day)
                .clickable(role = Role.Button, onClick = onToggleYears),
            horizontalArrangement = Arrangement.spacedBy(DatePickerDefaults.ChevronGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = "${labels.months[month.month.number - 1]} ${month.year}",
                style = AppTheme.typography.bodyLarge.copy(color = colors.text, fontWeight = FontWeight.SemiBold),
            )
            TintedIcon(
                rememberVectorPainter(vectorResource(IconsRes.drawable.ic_keyboard_arrow_down)),
                colors.muted,
                Modifier.size(DatePickerDefaults.Chevron).rotate(if (choosingYear) HALF_TURN else 0f),
            )
        }
        IconButton(vectorResource(IconsRes.drawable.ic_keyboard_arrow_left), labels.previousMonth, { onShift(-1) })
        IconButton(vectorResource(IconsRes.drawable.ic_keyboard_arrow_right), labels.nextMonth, { onShift(1) })
    }
}

@Composable
private fun MonthGrid(
    month: LocalDate,
    picked: LocalDate,
    today: LocalDate,
    range: ClosedRange<LocalDate>?,
    labels: DatePickerLabels,
    firstDayOfWeek: DayOfWeek,
    onPick: (LocalDate) -> Unit,
) {
    val colors = AppTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(DatePickerDefaults.RowGap)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            weekdayHeaders(labels.weekdays, firstDayOfWeek).forEach {
                Box(Modifier.size(DatePickerDefaults.Day), contentAlignment = Alignment.Center) {
                    BasicText(it, style = AppTheme.typography.labelSmall.copy(color = colors.muted))
                }
            }
        }
        monthGrid(month, firstDayOfWeek).chunked(DatePickerDefaults.DAYS_IN_WEEK).forEach { week ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                week.forEach { date ->
                    if (date == null) {
                        Box(Modifier.size(DatePickerDefaults.Day))
                    } else {
                        Day(date, date == picked, date == today, pickable(date, range), labels.format(date)) {
                            onPick(date)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Day(
    date: LocalDate,
    selected: Boolean,
    today: Boolean,
    enabled: Boolean,
    description: String,
    onClick: () -> Unit,
) {
    val colors = AppTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val state = rememberControlState(interactionSource, enabled)
    val base = if (selected) colors.accent else Color.Transparent
    val fill = animatedStateFill(base, if (selected) colors.onAccent else colors.text, state)
    val ink = when {
        !enabled -> colors.onDisabled
        selected -> colors.onAccent
        today -> colors.accent
        else -> colors.text
    }
    val shape = AppTheme.shapes.full
    Box(
        modifier = Modifier
            .size(DatePickerDefaults.Day)
            .focusRing(state, colors.focusRing, null)
            .background(fill, shape)
            .border(DatePickerDefaults.Hairline, if (today && !selected) colors.accent else Color.Transparent, shape)
            .semantics {
                contentDescription = description
                if (selected) this.selected = true
            }
            .clickable(interactionSource, null, enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = date.day.toString(),
            style = AppTheme.typography.bodyMedium.copy(
                color = ink,
                fontWeight = when {
                    selected -> FontWeight.Bold
                    today -> FontWeight.SemiBold
                    else -> FontWeight.Normal
                },
            ),
        )
    }
}

@Composable
private fun YearList(shown: Int, years: IntRange, onPick: (Int) -> Unit) {
    val colors = AppTheme.colors
    Column(
        Modifier.fillMaxWidth().heightIn(max = DatePickerDefaults.YearListHeight).verticalScroll(rememberScrollState()),
    ) {
        years.chunked(DatePickerDefaults.YEARS_PER_ROW).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { year ->
                    val current = year == shown
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = DatePickerDefaults.Day)
                            .padding(DatePickerDefaults.YearPadding)
                            .background(if (current) colors.accent else Color.Transparent, AppTheme.shapes.full)
                            .semantics { if (current) selected = true }
                            .clickable(role = Role.Button) { onPick(year) },
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            text = year.toString(),
                            style = AppTheme.typography.bodyMedium.copy(
                                color = if (current) colors.onAccent else colors.text,
                            ),
                        )
                    }
                }
                repeat(DatePickerDefaults.YEARS_PER_ROW - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}
