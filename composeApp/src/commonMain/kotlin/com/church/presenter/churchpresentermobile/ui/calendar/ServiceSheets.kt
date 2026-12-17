package com.church.presenter.churchpresentermobile.ui.calendar

import com.church.presenter.churchpresentermobile.composables.selection.ChoiceCard
import com.church.presenter.churchpresentermobile.composables.field.TextField
import androidx.compose.ui.platform.testTag
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.button.SegmentedButton
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.model.IconButtonStyle
import com.church.presenter.churchpresentermobile.composables.model.SegmentedOption
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.verticalScrollbar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_delete_outlined
import org.jetbrains.compose.resources.vectorResource
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.calendar_add_service
import com.church.presenter.churchpresentermobile.strings.calendar_blank_service
import com.church.presenter.churchpresentermobile.strings.calendar_blank_service_hint
import com.church.presenter.churchpresentermobile.strings.calendar_cancel
import com.church.presenter.churchpresentermobile.strings.calendar_delete_service
import com.church.presenter.churchpresentermobile.strings.calendar_edit_service
import com.church.presenter.churchpresentermobile.strings.calendar_item_count_one
import com.church.presenter.churchpresentermobile.strings.calendar_item_count_other
import com.church.presenter.churchpresentermobile.strings.calendar_kind_midweek_short
import com.church.presenter.churchpresentermobile.strings.calendar_kind_special_short
import com.church.presenter.churchpresentermobile.strings.calendar_kind_sunday_short
import com.church.presenter.churchpresentermobile.strings.calendar_name
import com.church.presenter.churchpresentermobile.strings.calendar_new_service
import com.church.presenter.churchpresentermobile.strings.calendar_save
import com.church.presenter.churchpresentermobile.strings.calendar_start_from
import com.church.presenter.churchpresentermobile.strings.calendar_start_time
import com.church.presenter.churchpresentermobile.strings.calendar_template_hint
import com.church.presenter.churchpresentermobile.strings.calendar_type
import com.church.presenter.churchpresentermobile.calendar.clockText
import com.church.presenter.churchpresentermobile.calendar.longDate
import com.church.presenter.churchpresentermobile.calendar.parseClockText
import com.church.presenter.churchpresentermobile.calendar.storedTime
import com.church.presenter.churchpresentermobile.model.PlanRow
import com.church.presenter.churchpresentermobile.model.PlannedService
import com.church.presenter.churchpresentermobile.model.SavedTemplate
import com.church.presenter.churchpresentermobile.model.ServiceKind
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

private const val DEFAULT_START = "10:00"

/** What the new-service form produces. */
internal class ServiceDraft(val name: String, val startTime: String, val kind: String, val templateId: String?)

/** "New service" on a date: name, start time, type, and what to start from. */
@Composable
internal fun NewServiceSheet(
    date: LocalDate,
    templates: List<SavedTemplate>,
    defaultName: String,
    onCreate: (ServiceDraft) -> Unit,
    onDismiss: () -> Unit,
) {
    CalendarSheet(onDismiss) {
        ServiceForm(
            title = stringResource(Res.string.calendar_new_service),
            subtitle = longDate(date),
            initialName = defaultName,
            initialStart = DEFAULT_START,
            initialKind = ServiceKind.SUNDAY.id,
            templates = templates,
            confirmLabel = stringResource(Res.string.calendar_add_service),
            onConfirm = onCreate,
            onDismiss = onDismiss,
        )
    }
}

/** The same form over an existing service, plus Delete. */
@Composable
internal fun EditServiceSheet(
    service: PlannedService,
    onSave: (ServiceDraft) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    CalendarSheet(onDismiss) {
        ServiceForm(
            title = stringResource(Res.string.calendar_edit_service),
            subtitle = service.date.let { d -> runCatching { longDate(LocalDate.parse(d)) }.getOrDefault(d) },
            initialName = service.name,
            initialStart = service.startTime,
            initialKind = service.kind,
            templates = emptyList(),
            confirmLabel = stringResource(Res.string.calendar_save),
            onConfirm = onSave,
            onDismiss = onDismiss,
            onDelete = onDelete,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CalendarSheet(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = LocalAppColors.current.sheetBackground,
    ) {
        val scroll = rememberScrollState()
        Column(
            modifier = Modifier
                .padding(horizontal = AppTheme.spacing.spacing16)
                .verticalScrollbar(scroll)
                .verticalScroll(scroll),
        ) {
            content()
            Spacer(Modifier.height(AppTheme.spacing.spacing16))
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

/**
 * The new/edit service form, without the sheet around it.
 *
 * `internal` so each state can be driven in a test: a modal sheet is its own window, and a test
 * that reached for the screen behind it would find none of this.
 */
@Composable
internal fun ServiceForm(
    title: String,
    subtitle: String,
    initialName: String,
    initialStart: String,
    initialKind: String,
    templates: List<SavedTemplate>,
    confirmLabel: String,
    onConfirm: (ServiceDraft) -> Unit,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var name by remember { mutableStateOf(initialName) }
    var startText by remember { mutableStateOf(clockText(initialStart)) }
    var kindIndex by remember { mutableStateOf(ServiceKind.entries.indexOf(ServiceKind.byId(initialKind))) }
    var templateId by remember { mutableStateOf<String?>(null) }
    val parsedStart = parseClockText(startText)
    val valid = name.isNotBlank() && parsedStart != null

    SheetTitle(title, onClose = onDismiss, subtitle = subtitle)
    Spacer(Modifier.height(AppTheme.spacing.spacing16))
    TextField(
        value = name,
        onValueChange = { name = it },
        modifier = Modifier.testTag(SheetTags.SERVICE_NAME),
        label = stringResource(Res.string.calendar_name),
    )
    Spacer(Modifier.height(AppTheme.spacing.spacing12))
    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12)) {
        TextField(
            value = startText,
            onValueChange = { startText = it },
            modifier = Modifier.weight(1f).testTag(SheetTags.SERVICE_START),
            label = stringResource(Res.string.calendar_start_time),
        )
        Column(modifier = Modifier.weight(WIDER_COLUMN)) {
            CalendarOverline(stringResource(Res.string.calendar_type))
            Spacer(Modifier.height(AppTheme.spacing.spacing06))
            SegmentedButton(
                options = listOf(
                    stringResource(Res.string.calendar_kind_sunday_short),
                    stringResource(Res.string.calendar_kind_midweek_short),
                    stringResource(Res.string.calendar_kind_special_short),
                ).mapIndexed { segment, label ->
                    SegmentedOption(label, modifier = Modifier.testTag(SheetTags.serviceKind(segment)))
                },
                selectedIndex = kindIndex,
                onSelect = { kindIndex = it },
            )
        }
    }
    if (templates.isNotEmpty() || onDelete == null) {
        Spacer(Modifier.height(AppTheme.spacing.spacing16))
        CalendarOverline(stringResource(Res.string.calendar_start_from))
        Spacer(Modifier.height(AppTheme.spacing.spacing06))
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08)) {
            ChoiceCard(
                title = stringResource(Res.string.calendar_blank_service),
                description = stringResource(Res.string.calendar_blank_service_hint),
                selected = templateId == null,
                onClick = { templateId = null },
                modifier = Modifier.testTag(SheetTags.SERVICE_BLANK),
            )
            templates.forEach { template ->
                ChoiceCard(
                    title = template.name,
                    description = stringResource(
                        Res.string.calendar_template_hint,
                        clockText(template.startTime),
                        itemCountText(template.rows),
                    ),
                    selected = templateId == template.id,
                    onClick = { templateId = template.id },
                    modifier = Modifier.testTag(SheetTags.template(template.id)),
                )
            }
        }
    }
    Spacer(Modifier.height(AppTheme.spacing.spacing20))
    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10)) {
        if (onDelete != null) {
            IconButton(
                icon = vectorResource(IconsRes.drawable.ic_delete_outlined),
                contentDescription = stringResource(Res.string.calendar_delete_service),
                onClick = onDelete,
                modifier = Modifier.testTag(SheetTags.SERVICE_DELETE),
                style = IconButtonStyle.Tile,
            )
        }
        StandardButton(
            text = stringResource(Res.string.calendar_cancel),
            onClick = onDismiss,
            modifier = Modifier.weight(1f).testTag(SheetTags.SERVICE_CANCEL),
            hierarchy = ButtonHierarchy.Secondary,
            intent = ButtonIntent.Neutral,
        )
        StandardButton(
            text = confirmLabel,
            onClick = {
                val start = parsedStart ?: return@StandardButton
                onConfirm(ServiceDraft(name.trim(), storedTime(start), ServiceKind.entries[kindIndex].id, templateId))
            },
            modifier = Modifier.weight(WIDER_COLUMN).testTag(SheetTags.SERVICE_CONFIRM),
            enabled = valid,
        )
    }
}

/** The type picker and the confirm button sit a little wider than what they stand beside. */
private const val WIDER_COLUMN = 1.4f

@Composable
internal fun itemCountText(rows: List<PlanRow>): String {
    val count = rows.count { it !is PlanRow.Section }
    return if (count == 1) {
        stringResource(Res.string.calendar_item_count_one)
    } else {
        stringResource(Res.string.calendar_item_count_other, count)
    }
}
