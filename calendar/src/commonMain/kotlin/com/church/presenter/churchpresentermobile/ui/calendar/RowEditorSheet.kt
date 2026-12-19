package com.church.presenter.churchpresentermobile.ui.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.calendar.formatDuration
import com.church.presenter.churchpresentermobile.calendar.parseDuration
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.field.TextField
import com.church.presenter.churchpresentermobile.composables.model.IconButtonStyle
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_delete_outlined
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_arrow_down
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_arrow_up
import com.church.presenter.churchpresentermobile.model.PlanRow
import com.church.presenter.churchpresentermobile.model.PlannedService
import com.church.presenter.churchpresentermobile.model.RowTiming
import com.church.presenter.churchpresentermobile.model.SectionPalette
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.calendar_duration
import com.church.presenter.churchpresentermobile.strings.calendar_move_down
import com.church.presenter.churchpresentermobile.strings.calendar_move_up
import com.church.presenter.churchpresentermobile.strings.calendar_name
import com.church.presenter.churchpresentermobile.strings.calendar_remove_row
import com.church.presenter.churchpresentermobile.strings.calendar_save_row
import com.church.presenter.churchpresentermobile.strings.calendar_section_hint
import com.church.presenter.churchpresentermobile.strings.calendar_who_or_note
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * A tapped row: its name where it can be renamed, its length, the timing panel, and the row's
 * place in the order. Desktop-authored rows keep their content read-only; only where and how
 * they run is this device's to change.
 */
@Composable
internal fun RowEditorSheet(
    service: PlannedService,
    row: PlanRow,
    onSave: (RowEdit) -> Unit,
    onMove: (delta: Int) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    CalendarSheet(onDismiss) {
        RowEditorContent(service, row, onSave, onMove, onRemove, onDismiss)
    }
}

/** The editor without the sheet around it, so each row kind's form can be driven in a test. */
@Composable
internal fun RowEditorContent(
    service: PlannedService,
    row: PlanRow,
    onSave: (RowEdit) -> Unit,
    onMove: (delta: Int) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalAppColors.current
    var title by remember { mutableStateOf(row.title) }
    var detail by remember { mutableStateOf((row as? PlanRow.Ministry)?.detail.orEmpty()) }
    var color by remember { mutableStateOf((row as? PlanRow.Section)?.color ?: SectionPalette.DEFAULT) }
    var durationText by remember { mutableStateOf(service.plannedSecondsFor(row.id)?.let(::formatDuration).orEmpty()) }
    var timing by remember {
        mutableStateOf(
            TimingDraft.of(service.timingFor(row.id), service.plannedSecondsFor(row.id), service.startTime),
        )
    }
    val index = service.rows.indexOfFirst { it.id == row.id }
    val editable = row is PlanRow.Section || row is PlanRow.Ministry || row is PlanRow.Bible

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10),
    ) {
        KindBadge(row.kindKey, size = 30.dp)
        SheetTitle(
            row.title,
            onClose = onDismiss,
            subtitle = rowSubtitle(row).ifEmpty { null },
            modifier = Modifier.weight(1f),
        )
    }
    Spacer(Modifier.height(AppTheme.spacing.spacing16))
    if (editable) {
        TextField(
            value = title,
            onValueChange = { title = it },
            modifier = Modifier.testTag(CalendarTags.ROW_NAME),
            label = stringResource(Res.string.calendar_name),
        )
        Spacer(Modifier.height(AppTheme.spacing.spacing12))
    }
    if (row is PlanRow.Ministry) {
        TextField(
            value = detail,
            onValueChange = { detail = it },
            modifier = Modifier.testTag(CalendarTags.ROW_DETAIL),
            label = stringResource(Res.string.calendar_who_or_note),
        )
        Spacer(Modifier.height(AppTheme.spacing.spacing12))
    }
    if (row is PlanRow.Section) {
        // A heading is a divider, so there is nothing to time -- only a color to give it.
        SwatchRow(color = color, onColor = { color = it })
        Spacer(Modifier.height(AppTheme.spacing.spacing08))
        BasicText(
            text = stringResource(Res.string.calendar_section_hint),
            style = AppTheme.typography.caption.copy(color = colors.muted),
        )
    } else {
        RowTiming(
            durationText = durationText,
            onDuration = { durationText = it },
            timing = timing,
            onTiming = { draft ->
                timing = draft
                durationText = draft.runSeconds?.let(::formatDuration).orEmpty()
            },
            serviceStart = service.startTime,
        )
    }
    Spacer(Modifier.height(AppTheme.spacing.spacing20))
    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10)) {
        RowPlaceButtons(
            canMoveUp = index > 0,
            canMoveDown = index in 0 until service.rows.lastIndex,
            onMove = onMove,
            onRemove = onRemove,
        )
        StandardButton(
            text = stringResource(Res.string.calendar_save_row),
            onClick = {
                val edited = when (row) {
                    is PlanRow.Section -> row.copy(title = title.trim().ifEmpty { row.title }, color = color)
                    is PlanRow.Ministry -> row.copy(
                        title = title.trim().ifEmpty { row.title },
                        detail = detail.trim(),
                    )
                    is PlanRow.Bible -> row.copy(title = title.trim().ifEmpty { row.title })
                    else -> row
                }
                val seconds = if (row is PlanRow.Section) null else parseDuration(durationText)
                val rowTiming =
                    if (row is PlanRow.Section) RowTiming.DEFAULT else timing.toTiming(service.startTime)
                onSave(RowEdit(edited, seconds, rowTiming))
            },
            modifier = Modifier.weight(1f).testTag(CalendarTags.ROW_SAVE),
        )
    }
}

/** How long a row runs, and when it fires: the two the desktop's automation reads. */
@Composable
private fun RowTiming(
    durationText: String,
    onDuration: (String) -> Unit,
    timing: TimingDraft,
    onTiming: (TimingDraft) -> Unit,
    serviceStart: String,
) {
    TextField(
        value = durationText,
        onValueChange = onDuration,
        modifier = Modifier.testTag(CalendarTags.ROW_DURATION),
        label = stringResource(Res.string.calendar_duration),
        placeholder = "4:30",
    )
    Spacer(Modifier.height(AppTheme.spacing.spacing12))
    TimingPanel(
        draft = timing.copy(runSeconds = parseDuration(durationText)),
        onChange = onTiming,
        serviceStart = serviceStart,
    )
}

/** Where the row sits, and whether it stays: up, down and remove, in that order. */
@Composable
private fun RowPlaceButtons(
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMove: (delta: Int) -> Unit,
    onRemove: () -> Unit,
) {
    IconButton(
        icon = vectorResource(IconsRes.drawable.ic_keyboard_arrow_up),
        contentDescription = stringResource(Res.string.calendar_move_up),
        onClick = { if (canMoveUp) onMove(-1) },
        modifier = Modifier.testTag(CalendarTags.ROW_UP),
        style = IconButtonStyle.Tile,
    )
    IconButton(
        icon = vectorResource(IconsRes.drawable.ic_keyboard_arrow_down),
        contentDescription = stringResource(Res.string.calendar_move_down),
        onClick = { if (canMoveDown) onMove(1) },
        modifier = Modifier.testTag(CalendarTags.ROW_DOWN),
        style = IconButtonStyle.Tile,
    )
    IconButton(
        icon = vectorResource(IconsRes.drawable.ic_delete_outlined),
        contentDescription = stringResource(Res.string.calendar_remove_row),
        onClick = onRemove,
        modifier = Modifier.testTag(CalendarTags.ROW_REMOVE),
        style = IconButtonStyle.Tile,
    )
}
