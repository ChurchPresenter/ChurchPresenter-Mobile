package com.church.presenter.churchpresentermobile.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.calendar.RepeatRule
import com.church.presenter.churchpresentermobile.calendar.longDate
import com.church.presenter.churchpresentermobile.calendar.repeatDates
import com.church.presenter.churchpresentermobile.calendar.shortDate
import com.church.presenter.churchpresentermobile.composables.button.SegmentedButton
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.feedback.SectionHeader
import com.church.presenter.churchpresentermobile.composables.field.TextField
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.model.SegmentedOption
import com.church.presenter.churchpresentermobile.composables.selection.ChoiceCard
import com.church.presenter.churchpresentermobile.model.PlanRow
import com.church.presenter.churchpresentermobile.model.PlannedService
import com.church.presenter.churchpresentermobile.model.RowKind
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.calendar_cancel
import com.church.presenter.churchpresentermobile.strings.calendar_copy_title
import com.church.presenter.churchpresentermobile.strings.calendar_create_n
import com.church.presenter.churchpresentermobile.strings.calendar_creates_one
import com.church.presenter.churchpresentermobile.strings.calendar_creates_other
import com.church.presenter.churchpresentermobile.strings.calendar_how_many_times
import com.church.presenter.churchpresentermobile.strings.calendar_include
import com.church.presenter.churchpresentermobile.strings.calendar_include_cues
import com.church.presenter.churchpresentermobile.strings.calendar_include_cues_hint
import com.church.presenter.churchpresentermobile.strings.calendar_include_rows
import com.church.presenter.churchpresentermobile.strings.calendar_include_rows_hint
import com.church.presenter.churchpresentermobile.strings.calendar_repeat
import com.church.presenter.churchpresentermobile.strings.calendar_repeat_fortnightly
import com.church.presenter.churchpresentermobile.strings.calendar_repeat_monthly
import com.church.presenter.churchpresentermobile.strings.calendar_repeat_once
import com.church.presenter.churchpresentermobile.strings.calendar_repeat_weekly
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

private const val DEFAULT_COUNT = 4
private const val MAX_COUNT = 52

/** What the copy sheet decided. */
internal class CopyChoice(val rule: RepeatRule, val count: Int, val includeRows: Boolean, val includeCues: Boolean)

/** "Copy Sunday Morning": into next week, or repeating weekly, fortnightly or monthly. */
@Composable
internal fun CopyServiceSheet(service: PlannedService, onCopy: (CopyChoice) -> Unit, onDismiss: () -> Unit) {
    CalendarSheet(onDismiss) { CopyServiceContent(service, onCopy, onDismiss) }
}

/** The copy form without the sheet around it, so its repeat rules can be driven in a test. */
@Composable
internal fun CopyServiceContent(service: PlannedService, onCopy: (CopyChoice) -> Unit, onDismiss: () -> Unit) {
    val colors = LocalAppColors.current
    var rule by remember { mutableStateOf(RepeatRule.WEEKLY) }
    var countText by remember { mutableStateOf(DEFAULT_COUNT.toString()) }
    var includeRows by remember { mutableStateOf(true) }
    var includeCues by remember { mutableStateOf(true) }
    val count = countText.toIntOrNull()?.coerceIn(1, MAX_COUNT) ?: 1
    val from = runCatching { LocalDate.parse(service.date) }.getOrNull()
    val dates = from?.let { repeatDates(it, rule, count) }.orEmpty()
    val cueCount = service.rows.count { it is PlanRow.Ref && it.kind == RowKind.CUE }

    SheetTitle(
        title = stringResource(Res.string.calendar_copy_title, service.name),
        subtitle = "${from?.let(::shortDate) ?: service.date} · ${itemCountText(service.rows)}",
        onClose = onDismiss,
    )
    Spacer(Modifier.height(AppTheme.spacing.spacing16))
    SectionHeader(stringResource(Res.string.calendar_repeat))
    Spacer(Modifier.height(AppTheme.spacing.spacing06))
    SegmentedButton(
        options = listOf(
            stringResource(Res.string.calendar_repeat_once),
            stringResource(Res.string.calendar_repeat_weekly),
            stringResource(Res.string.calendar_repeat_fortnightly),
            stringResource(Res.string.calendar_repeat_monthly),
        ).mapIndexed { segment, label ->
            SegmentedOption(label, modifier = Modifier.testTag(SheetTags.repeatRule(segment)))
        },
        selectedIndex = RepeatRule.entries.indexOf(rule),
        onSelect = { rule = RepeatRule.entries[it] },
    )
    if (rule != RepeatRule.ONCE) {
        Spacer(Modifier.height(AppTheme.spacing.spacing12))
        HowManyTimesRow(countText, onCount = { countText = it })
    }
    Spacer(Modifier.height(AppTheme.spacing.spacing12))
    DatesPreview(dates)
    Spacer(Modifier.height(AppTheme.spacing.spacing16))
    SectionHeader(stringResource(Res.string.calendar_include))
    Spacer(Modifier.height(AppTheme.spacing.spacing06))
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08)) {
        ChoiceCard(
            title = stringResource(Res.string.calendar_include_rows),
            description = stringResource(Res.string.calendar_include_rows_hint, service.rows.size),
            selected = includeRows,
            onClick = { includeRows = !includeRows },
            multi = true,
            modifier = Modifier.testTag(SheetTags.COPY_INCLUDE_ROWS),
        )
        // Only where there is automation to carry: a service with no cues has nothing to ask.
        if (cueCount > 0) {
            ChoiceCard(
                title = stringResource(Res.string.calendar_include_cues),
                description = stringResource(Res.string.calendar_include_cues_hint, cueCount),
                selected = includeCues,
                onClick = { includeCues = !includeCues },
                multi = true,
                modifier = Modifier.testTag(SheetTags.COPY_INCLUDE_CUES),
            )
        }
    }
    Spacer(Modifier.height(AppTheme.spacing.spacing20))
    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10)) {
        StandardButton(
            text = stringResource(Res.string.calendar_cancel),
            onClick = onDismiss,
            modifier = Modifier.weight(1f).testTag(SheetTags.COPY_CANCEL),
            hierarchy = ButtonHierarchy.Secondary,
            intent = ButtonIntent.Neutral,
        )
        StandardButton(
            text = stringResource(Res.string.calendar_create_n, dates.size),
            onClick = { onCopy(CopyChoice(rule, count, includeRows, includeCues)) },
            modifier = Modifier.weight(CONFIRM_WIDTH).testTag(SheetTags.COPY_CONFIRM),
        )
    }
}

/** How many copies, asked only when the repeat makes more than one. */
@Composable
private fun HowManyTimesRow(countText: String, onCount: (String) -> Unit) {
    val colors = LocalAppColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        BasicText(
            text = stringResource(Res.string.calendar_how_many_times),
            style = AppTheme.typography.bodyMediumMedium.copy(color = colors.text),
            modifier = Modifier.weight(1f),
        )
        TextField(
            value = countText,
            onValueChange = { onCount(it.filter { c -> c.isDigit() }.take(COUNT_DIGITS)) },
            modifier = Modifier.width(COUNT_FIELD_WIDTH).testTag(SheetTags.COPY_COUNT),
            label = "",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
    }
}

/** The dates this copy would create, numbered, so nobody presses Create to find out. */
@Composable
private fun DatesPreview(dates: List<LocalDate>) {
    val colors = LocalAppColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AppTheme.shapes.radius16)
            .background(colors.surface)
            .border(1.dp, colors.borderSubtle, AppTheme.shapes.radius16)
            .padding(AppTheme.spacing.spacing16),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06),
    ) {
        SectionHeader(
            if (dates.size == 1) {
                stringResource(Res.string.calendar_creates_one)
            } else {
                stringResource(Res.string.calendar_creates_other, dates.size)
            },
        )
        dates.forEachIndexed { index, date ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    text = "${index + 1}",
                    style = AppTheme.typography.caption.copy(color = colors.muted),
                    modifier = Modifier.width(ORDINAL_WIDTH),
                )
                BasicText(
                    text = longDate(date),
                    style = AppTheme.typography.labelMedium.copy(color = colors.text),
                )
            }
        }
    }
}

/** Create sits wider than Cancel beside it. */
private const val CONFIRM_WIDTH = 1.4f
private const val COUNT_DIGITS = 2
private val COUNT_FIELD_WIDTH = 72.dp
private val ORDINAL_WIDTH = 16.dp
