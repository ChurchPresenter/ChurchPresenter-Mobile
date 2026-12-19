package com.church.presenter.churchpresentermobile.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import com.church.presenter.churchpresentermobile.calendar.autoStartCount
import com.church.presenter.churchpresentermobile.calendar.clockText
import com.church.presenter.churchpresentermobile.calendar.clockedRows
import com.church.presenter.churchpresentermobile.calendar.dayOverline
import com.church.presenter.churchpresentermobile.calendar.endMinutes
import com.church.presenter.churchpresentermobile.calendar.minutesText
import com.church.presenter.churchpresentermobile.calendar.parseStoredDate
import com.church.presenter.churchpresentermobile.calendar.timeFromMinutes
import com.church.presenter.churchpresentermobile.calendar.totalSeconds
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.model.IconButtonStyle
import com.church.presenter.churchpresentermobile.composables.selection.Switch
import com.church.presenter.churchpresentermobile.composables.surface.HorizontalDivider
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_add
import com.church.presenter.churchpresentermobile.icons.ic_arrow_back
import com.church.presenter.churchpresentermobile.icons.ic_content_copy_outlined
import com.church.presenter.churchpresentermobile.model.PlanRow
import com.church.presenter.churchpresentermobile.model.PlannedService
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.calendar_add_item
import com.church.presenter.churchpresentermobile.strings.calendar_armed
import com.church.presenter.churchpresentermobile.strings.calendar_auto_starts
import com.church.presenter.churchpresentermobile.strings.calendar_copy_service
import com.church.presenter.churchpresentermobile.strings.calendar_run_empty_body
import com.church.presenter.churchpresentermobile.strings.calendar_run_empty_title
import com.church.presenter.churchpresentermobile.strings.cd_back
import com.church.presenter.churchpresentermobile.ui.EmptyState
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.ui.verticalScrollbar
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

private enum class OpenSheet { NONE, ADD, COPY, EDIT_SERVICE }

/**
 * One service's run of show: colored sections, each row with its projected clock time and how it
 * runs, and the bar that adds, copies and loads. A tapped row opens its editor.
 *
 * @param onBack Drawn as a back arrow on a phone; null beside a month pane, where there is nowhere to go back to.
 * @param inline True when the rows sit beside the calendar and can be moved with buttons rather than a sheet.
 * @param sync Shown above the Armed switch on a phone; null beside a month pane, whose header already says it.
 * @param onSync Opens the sync sheet when the sync line is tapped.
 */
@Composable
internal fun RunOfShowScreen(
    service: PlannedService,
    sources: PickerSources,
    newRowId: () -> String,
    actions: RunOfShowActions,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    inline: Boolean = false,
    sync: CalendarSyncView? = null,
    onSync: (() -> Unit)? = null,
) {
    val colors = LocalAppColors.current
    var sheet by remember { mutableStateOf(OpenSheet.NONE) }
    var editingRowId by remember { mutableStateOf<String?>(null) }
    val rows = clockedRows(service)

    Column(modifier = modifier.fillMaxSize().background(colors.background)) {
        RunHeader(
            service,
            onBack = onBack,
            onEdit = { sheet = OpenSheet.EDIT_SERVICE },
            onArmed = actions.onArmed,
            sync = sync?.let { SyncLineSlot(it, onSync) },
        )
        HorizontalDivider()
        if (service.rows.isEmpty()) {
            EmptyState(
                title = stringResource(Res.string.calendar_run_empty_title),
                body = stringResource(Res.string.calendar_run_empty_body),
                actionLabel = stringResource(Res.string.calendar_add_item),
                actionIcon = vectorResource(IconsRes.drawable.ic_add),
                onAction = { sheet = OpenSheet.ADD },
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        } else {
            val listState = rememberLazyListState()
            val drag = remember(listState) { RowDragState(listState) { from, to -> actions.rows.onMove(from, to) } }
            val currentIds by rememberUpdatedState(service.rows.map { it.id })
            // While a row is dragged the list follows the order being dragged, not the saved one.
            val shown = drag.order.takeIf { drag.draggingId != null }
                ?.let { order -> rows.sortedBy { order.indexOf(it.row.id) } }
                ?: rows
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScrollbar(listState),
                contentPadding = PaddingValues(
                    horizontal = AppTheme.spacing.spacing16,
                    vertical = AppTheme.spacing.spacing10,
                ),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
            ) {
                items(shown, key = { it.row.id }) { clocked ->
                    val index = service.rows.indexOfFirst { it.id == clocked.row.id }
                    val rowActions = RowActions(
                        onOpen = { editingRowId = clocked.row.id },
                        handle = Modifier.dragHandle(drag, clocked.row.id) { currentIds },
                        onMoveUp = if (inline && index > 0) {
                            (
                                {
                                    holdScroll(listState)
                                    actions.rows.onMove(index, index - 1)
                                }
                                )
                        } else {
                            null
                        },
                        onMoveDown = if (inline && index < service.rows.lastIndex) {
                            (
                                {
                                    holdScroll(listState)
                                    actions.rows.onMove(index, index + 1)
                                }
                                )
                        } else {
                            null
                        },
                        onRemove = if (inline) ({ actions.rows.onRemove(clocked.row.id) }) else null,
                    )
                    val rowModifier = Modifier.testTag(CalendarTags.row(clocked.row.id))
                        .draggableRow(drag, clocked.row.id) { currentIds }
                    when (val row = clocked.row) {
                        is PlanRow.Section -> SectionRow(row, rowActions, rowModifier)
                        else -> ItemRow(clocked, service.startTime, rowActions, rowModifier)
                    }
                }
            }
        }
        HorizontalDivider()
        RunBottomBar(
            onAdd = { sheet = OpenSheet.ADD },
            onCopy = { sheet = OpenSheet.COPY },
        )
    }

    RunOfShowSheet(sheet, service, sources, newRowId, actions, onClose = { sheet = OpenSheet.NONE })
    editingRowId?.let { id -> RowEditor(service, id, actions.rows, onClose = { editingRowId = null }) }
}

/** The sheet [sheet] names, over [service]; [onClose] puts it away. */
@Composable
private fun RunOfShowSheet(
    sheet: OpenSheet,
    service: PlannedService,
    sources: PickerSources,
    newRowId: () -> String,
    actions: RunOfShowActions,
    onClose: () -> Unit,
) {
    when (sheet) {
        OpenSheet.ADD -> AddToServiceSheet(
            serviceName = service.name,
            serviceStart = service.startTime,
            sources = sources,
            newRowId = newRowId,
            onAdd = actions.rows.onAdd,
            onDismiss = onClose,
        )
        OpenSheet.COPY -> CopyServiceSheet(
            service = service,
            onCopy = {
                actions.onCopy(it)
                onClose()
            },
            onDismiss = onClose,
        )
        OpenSheet.EDIT_SERVICE -> EditServiceSheet(
            service = service,
            onSave = {
                actions.onUpdateService(it)
                onClose()
            },
            onDelete = {
                onClose()
                actions.onDelete()
            },
            onDismiss = onClose,
        )
        OpenSheet.NONE -> Unit
    }
}

/** The editor for the row [rowId], while that row is still in [service]. */
@Composable
private fun RowEditor(service: PlannedService, rowId: String, rows: RowListActions, onClose: () -> Unit) {
    val editing = service.rows.firstOrNull { it.id == rowId } ?: return
    val index = service.rows.indexOf(editing)
    RowEditorSheet(
        service = service,
        row = editing,
        onSave = {
            rows.onUpdate(it)
            onClose()
        },
        onMove = { delta -> rows.onMove(index, index + delta) },
        onRemove = {
            rows.onRemove(editing.id)
            onClose()
        },
        onDismiss = onClose,
    )
}

@Composable
private fun RunHeader(
    service: PlannedService,
    onBack: (() -> Unit)?,
    onEdit: () -> Unit,
    onArmed: (Boolean) -> Unit,
    sync: SyncLineSlot?,
) {
    val colors = LocalAppColors.current
    SyncLineAbove(
        sync = sync?.view,
        onSync = sync?.onClick,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onBack != null) Modifier.statusBarsPadding() else Modifier)
            .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing12),
    ) {
        if (onBack != null) {
            IconButton(
                icon = vectorResource(IconsRes.drawable.ic_arrow_back),
                contentDescription = stringResource(Res.string.cd_back),
                onClick = onBack,
                modifier = Modifier.testTag(CalendarTags.RUN_BACK),
                style = IconButtonStyle.Accent,
            )
            Spacer(Modifier.width(AppTheme.spacing.spacing04))
        }
        Column(modifier = Modifier.weight(1f).clickable(onClick = onEdit)) {
            BasicText(
                text = service.name,
                style = AppTheme.typography.titleSmall.copy(color = colors.text),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            MutedText(runSubtitle(service), maxLines = 2)
        }
        ArmedSwitch(service.armed, onArmed)
    }
}

/** The sync line and what tapping it does, carried together into the header. */
private class SyncLineSlot(val view: CalendarSyncView, val onClick: (() -> Unit)?)

@Composable
private fun ArmedSwitch(armed: Boolean, onArmed: (Boolean) -> Unit) {
    val colors = LocalAppColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        BasicText(
            text = stringResource(Res.string.calendar_armed),
            style = AppTheme.typography.labelSmall.copy(color = colors.muted),
        )
        Spacer(Modifier.width(AppTheme.spacing.spacing08))
        Switch(
            checked = armed,
            onCheckedChange = onArmed,
            modifier = Modifier.testTag(CalendarTags.RUN_ARMED),
        )
    }
}

/** `Sunday, Sep 20 · 10:00–11:09 AM · 69 min · 3 auto starts`. */
@Composable
internal fun runSubtitle(service: PlannedService): String {
    val start = clockText(service.startTime)
    val end = endMinutes(service)?.let { clockText(timeFromMinutes(it)) }
    // The name says "Sunday Morning", not which Sunday; the date is what tells them apart.
    val date = parseStoredDate(service.date)?.let(::dayOverline) ?: service.date
    val parts = mutableListOf(date, if (end != null && totalSeconds(service) > 0) "$start–$end" else start)
    if (totalSeconds(service) > 0) parts += minutesText(totalSeconds(service))
    val auto = autoStartCount(service)
    if (auto > 0) parts += stringResource(Res.string.calendar_auto_starts, auto)
    return parts.joinToString(" · ")
}

@Composable
private fun RunBottomBar(onAdd: () -> Unit, onCopy: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(
            horizontal = AppTheme.spacing.spacing16,
            vertical = AppTheme.spacing.spacing10,
        ),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10),
    ) {
        IconButton(
            icon = vectorResource(IconsRes.drawable.ic_add),
            contentDescription = stringResource(Res.string.calendar_add_item),
            onClick = onAdd,
            modifier = Modifier.testTag(CalendarTags.RUN_ADD),
            style = IconButtonStyle.Tile,
        )
        IconButton(
            icon = vectorResource(IconsRes.drawable.ic_content_copy_outlined),
            contentDescription = stringResource(Res.string.calendar_copy_service),
            onClick = onCopy,
            modifier = Modifier.testTag(CalendarTags.RUN_COPY),
            style = IconButtonStyle.Tile,
        )
    }
}
