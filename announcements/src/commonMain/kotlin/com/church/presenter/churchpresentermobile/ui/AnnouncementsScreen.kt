package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.dialog.ColorPickerDialog
import com.church.presenter.churchpresentermobile.composables.feedback.ToastHostState
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.model.IconButtonSize
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_close
import com.church.presenter.churchpresentermobile.icons.ic_play_arrow
import com.church.presenter.churchpresentermobile.icons.ic_playlist_add
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.ScheduleItem
import com.church.presenter.churchpresentermobile.network.WsSender
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.action_clear
import com.church.presenter.churchpresentermobile.strings.action_go_live
import com.church.presenter.churchpresentermobile.strings.announcements_add_new
import com.church.presenter.churchpresentermobile.strings.announcements_no_saved
import com.church.presenter.churchpresentermobile.strings.announcements_saved_label
import com.church.presenter.churchpresentermobile.strings.announcements_type_sample
import com.church.presenter.churchpresentermobile.strings.cd_delete
import com.church.presenter.churchpresentermobile.strings.color_picker_title
import com.church.presenter.churchpresentermobile.strings.label_add_to_schedule
import com.church.presenter.churchpresentermobile.strings.overline_on_screen_preview
import com.church.presenter.churchpresentermobile.ui.standalone.colorPickerLabels
import com.church.presenter.churchpresentermobile.ui.standalone.toRgbHex
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.viewmodel.AnnouncementForm
import com.church.presenter.churchpresentermobile.viewmodel.AnnouncementsViewModel
import com.church.presenter.churchpresentermobile.viewmodel.SavedAnnouncement
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/** "Show on screen" is the wider of the two action buttons, against Clear's 1f. */
private const val SHOW_BUTTON_WEIGHT = 1.6f

/** Which of the notice's two colors the picker is open for. */
internal enum class PickerTarget { TEXT, BACKGROUND }

/**
 * The announcement composer: what to say or count, how it looks, and the saved ones to use again.
 *
 * @param pendingItem The announcement to open with, from one tapped in the schedule.
 * @param onPendingItemTaken The announcement was taken, so the caller can forget it.
 */
@Composable
fun AnnouncementsScreen(
    appSettings: AppSettings,
    eventService: WsSender,
    modifier: Modifier = Modifier,
    pendingItem: ScheduleItem? = null,
    onPendingItemTaken: () -> Unit = {},
) {
    val viewModel: AnnouncementsViewModel = viewModel(key = "announcements") {
        AnnouncementsViewModel(appSettings, eventService)
    }
    val form by viewModel.form.collectAsState()
    val message by viewModel.message.collectAsState()
    val saved by viewModel.saved.collectAsState()
    val toastState = remember { ToastHostState() }
    var pickerTarget by remember { mutableStateOf<PickerTarget?>(null) }

    LaunchedEffect(pendingItem) {
        pendingItem?.let {
            viewModel.preload(it)
            onPendingItemTaken()
        }
    }
    LaunchedEffect(message) {
        message?.let {
            toastState.show(it)
            viewModel.clearMessage()
        }
    }

    Box(modifier = modifier.fillMaxSize().background(AppTheme.colors.background)) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing12),
        ) {
            TypeChips(form.type, viewModel::update)

            Spacer(Modifier.height(AppTheme.spacing.spacing20))
            Overline(stringResource(Res.string.overline_on_screen_preview))
            PreviewCard(form, Modifier.testTag(UiTags.ANNOUNCE_PREVIEW))

            Spacer(Modifier.height(AppTheme.spacing.spacing16))
            TypeFields(form, viewModel::update)

            Spacer(Modifier.height(AppTheme.spacing.spacing16))
            ColorFields(form, viewModel::update, onOpenPicker = { pickerTarget = it })

            Spacer(Modifier.height(AppTheme.spacing.spacing20))
            StyleFields(form, viewModel::update)

            Spacer(Modifier.height(AppTheme.spacing.spacing20))
            ScreenActions(
                onClear = { viewModel.clearScreen() },
                onGoLive = { viewModel.showOnScreen() },
                onAddToSchedule = { viewModel.addToSchedule() },
            )

            Spacer(Modifier.height(AppTheme.spacing.spacing24))
            SavedAnnouncements(
                saved = saved,
                onSave = { viewModel.saveCurrent() },
                onOpen = viewModel::loadSaved,
                onDelete = viewModel::deleteSaved,
            )
            Spacer(Modifier.height(AppTheme.spacing.spacing24))
        }

        BottomToastHost(toastState)
    }

    pickerTarget?.let { target ->
        CustomColorDialog(target, form, viewModel::update, onClose = { pickerTarget = null })
    }
}

/** Any color at all, for the one [target] names. */
@Composable
private fun CustomColorDialog(
    target: PickerTarget,
    form: AnnouncementForm,
    onUpdate: ((AnnouncementForm) -> AnnouncementForm) -> Unit,
    onClose: () -> Unit,
) {
    ColorPickerDialog(
        initial = parseHex(if (target == PickerTarget.TEXT) form.textColor else form.backgroundColor),
        onSave = { picked ->
            val hex = picked.toRgbHex()
            onUpdate { if (target == PickerTarget.TEXT) it.copy(textColor = hex) else it.copy(backgroundColor = hex) }
            onClose()
        },
        onCancel = onClose,
        labels = colorPickerLabels(stringResource(Res.string.color_picker_title)),
        modifier = Modifier.testTag(UiTags.COLOR_PICKER),
    )
}

/** Clear, Go live, and the quieter "add to the running order". */
@Composable
private fun ScreenActions(onClear: () -> Unit, onGoLive: () -> Unit, onAddToSchedule: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10)) {
        StandardButton(
            text = stringResource(Res.string.action_clear),
            onClick = onClear,
            modifier = Modifier.weight(1f).testTag(UiTags.ANNOUNCE_CLEAR),
            hierarchy = ButtonHierarchy.Secondary,
            intent = ButtonIntent.Neutral,
        )
        StandardButton(
            text = stringResource(Res.string.action_go_live),
            onClick = onGoLive,
            modifier = Modifier.weight(SHOW_BUTTON_WEIGHT).testTag(UiTags.ANNOUNCE_GO_LIVE),
            icon = vectorResource(IconsRes.drawable.ic_play_arrow),
        )
    }
    Spacer(Modifier.height(AppTheme.spacing.spacing12))
    // Secondary: add to schedule (queue without going live)
    StandardButton(
        text = stringResource(Res.string.label_add_to_schedule),
        onClick = onAddToSchedule,
        modifier = Modifier.testTag(UiTags.ANNOUNCE_ADD_TO_SCHEDULE),
        hierarchy = ButtonHierarchy.Secondary,
        intent = ButtonIntent.Warning,
        icon = vectorResource(IconsRes.drawable.ic_playlist_add),
        fullWidth = true,
    )
}

/** The saved announcements, and the button that saves the one being composed. */
@Composable
private fun SavedAnnouncements(
    saved: List<SavedAnnouncement>,
    onSave: () -> Unit,
    onOpen: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    val colors = LocalAppColors.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(Res.string.announcements_saved_label),
            color = colors.muted,
            style = AppTheme.typography.overlineSpacing04,
            modifier = Modifier.weight(1f),
        )
        StandardButton(
            text = stringResource(Res.string.announcements_add_new),
            onClick = onSave,
            modifier = Modifier.testTag(UiTags.ANNOUNCE_SAVE),
            hierarchy = ButtonHierarchy.Tertiary,
        )
    }
    Spacer(Modifier.height(AppTheme.spacing.spacing10))
    if (saved.isEmpty()) {
        Text(
            stringResource(Res.string.announcements_no_saved),
            color = colors.muted,
            style = AppTheme.typography.caption,
            modifier = Modifier.testTag(UiTags.ANNOUNCE_NO_SAVED),
        )
    } else {
        saved.forEach { item ->
            SavedRow(
                label = item.label,
                onClick = { onOpen(item.id) },
                onDelete = { onDelete(item.id) },
                modifier = Modifier.testTag(UiTags.savedAnnouncement(item.id)),
                deleteModifier = Modifier.testTag(UiTags.savedAnnouncementDelete(item.id)),
            )
            Spacer(Modifier.height(AppTheme.spacing.spacing08))
        }
    }
}

@Composable
private fun SavedRow(
    label: String,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    deleteModifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    val shape = AppTheme.shapes.radius12
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.borderSubtle, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = AppTheme.spacing.spacing12, vertical = AppTheme.spacing.spacing10),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
    ) {
        Box(
            modifier = Modifier.size(34.dp).clip(AppTheme.shapes.radius08).background(colors.accentTint),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                stringResource(Res.string.announcements_type_sample),
                color = colors.accent,
                style = AppTheme.typography.labelSmallBold,
            )
        }
        Text(
            label,
            color = colors.text,
            style = AppTheme.typography.bodyMediumMedium,
            modifier = Modifier.weight(1f),
            maxLines = 1,
        )
        IconButton(
            icon = vectorResource(IconsRes.drawable.ic_close),
            contentDescription = stringResource(Res.string.cd_delete),
            onClick = onDelete,
            modifier = deleteModifier,
            size = IconButtonSize.ExtraSmall,
        )
    }
}
