package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.dialog.AlertDialog
import com.church.presenter.churchpresentermobile.composables.feedback.ToastHostState
import com.church.presenter.churchpresentermobile.composables.field.TextField
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.model.IconButtonSize
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_campaign
import com.church.presenter.churchpresentermobile.icons.ic_delete_outline_outlined
import com.church.presenter.churchpresentermobile.icons.ic_delete_outlined
import com.church.presenter.churchpresentermobile.icons.ic_playlist_add
import com.church.presenter.churchpresentermobile.icons.ic_wifi
import com.church.presenter.churchpresentermobile.library.LibraryRepository
import com.church.presenter.churchpresentermobile.model.LibraryValidation
import com.church.presenter.churchpresentermobile.model.LocalAnnouncement
import com.church.presenter.churchpresentermobile.present.StandaloneEngine
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.action_add_to_schedule
import com.church.presenter.churchpresentermobile.strings.action_cancel
import com.church.presenter.churchpresentermobile.strings.action_clear_display
import com.church.presenter.churchpresentermobile.strings.action_go_live
import com.church.presenter.churchpresentermobile.strings.cd_delete
import com.church.presenter.churchpresentermobile.strings.library_delete
import com.church.presenter.churchpresentermobile.strings.library_delete_confirm_body
import com.church.presenter.churchpresentermobile.strings.library_delete_confirm_title
import com.church.presenter.churchpresentermobile.strings.notices_empty
import com.church.presenter.churchpresentermobile.strings.quick_text_label
import com.church.presenter.churchpresentermobile.strings.quick_text_present
import com.church.presenter.churchpresentermobile.strings.quick_text_save
import com.church.presenter.churchpresentermobile.strings.standalone_no_output
import com.church.presenter.churchpresentermobile.ui.BottomToastHost
import com.church.presenter.churchpresentermobile.ui.addToScheduleWithToast
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.viewmodel.LocalNoticesViewModel
import com.church.presenter.churchpresentermobile.viewmodel.QUICK_TEXT_ID
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * A notice from this device's library, put on the audience screen.
 *
 * The remote Announcements screen drives a desktop; this one drives this
 * phone's own outputs. Notices are written and kept in the Library tab, and
 * going live is a deliberate press here — the Library row itself does nothing,
 * so browsing your own content cannot project it by accident.
 */
@Composable
fun LocalNoticesScreen(
    repository: LibraryRepository,
    presenter: StandaloneEngine?,
    hasOutput: Boolean,
    modifier: Modifier = Modifier,
    /** Adds a notice to the service's running order; null leaves the button out. */
    onAddToSchedule: ((LocalAnnouncement) -> Unit)? = null,
    /** Supplied by tests only; the screen owns its own otherwise. */
    providedViewModel: LocalNoticesViewModel? = null,
) {
    val colors = LocalAppColors.current
    val vm: LocalNoticesViewModel = providedViewModel
        ?: viewModel(key = "local_notices") { LocalNoticesViewModel(repository, presenter) }
    val notices by vm.notices.collectAsState()
    val liveId by vm.liveId.collectAsState()

    val toastState = remember { ToastHostState() }
    val schedule = addToScheduleWithToast(toastState, onAddToSchedule, ::noticeTitle)
    var pendingDelete by remember { mutableStateOf<LocalAnnouncement?>(null) }
    pendingDelete?.let { notice ->
        DeleteNoticeDialog(
            name = noticeTitle(notice),
            onConfirm = {
                vm.delete(notice)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }

    Box(modifier) {
        Column(
            modifier = Modifier.fillMaxSize().background(colors.background),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
        ) {
            if (!hasOutput) {
                Text(
                    text = stringResource(Res.string.standalone_no_output),
                    color = colors.muted,
                    style = AppTheme.typography.caption,
                    modifier = Modifier
                        .padding(start = AppTheme.spacing.spacing16, top = AppTheme.spacing.spacing16)
                        .testTag(StandaloneTags.NO_OUTPUT),
                )
            }

            QuickText(
                onPresent = vm::presentNow,
                onSave = vm::saveForLater,
                onClear = vm::clear,
                isLive = liveId == QUICK_TEXT_ID,
            )

            if (notices.isEmpty()) {
                Text(
                    text = stringResource(Res.string.notices_empty),
                    color = colors.muted,
                    style = AppTheme.typography.caption,
                    modifier = Modifier.padding(AppTheme.spacing.spacing16).testTag(StandaloneTags.NOTICES_EMPTY),
                )
                return@Column
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(AppTheme.spacing.spacing16),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10),
            ) {
                items(notices, key = { it.id }) { notice ->
                    NoticeRow(
                        title = noticeTitle(notice),
                        subtitle = notice.body.lineSequence().firstOrNull().orEmpty(),
                        isLive = notice.id == liveId,
                        onProject = { vm.project(notice) },
                        onClear = { vm.clear() },
                        onAddToSchedule = schedule?.let { add -> { add(notice) } },
                        onDelete = { pendingDelete = notice },
                        modifier = Modifier.testTag(StandaloneTags.notice(notice.id)),
                        projectModifier = Modifier.testTag(StandaloneTags.noticeProject(notice.id)),
                        clearModifier = Modifier.testTag(StandaloneTags.noticeClear(notice.id)),
                        scheduleModifier = Modifier.testTag(StandaloneTags.noticeSchedule(notice.id)),
                        deleteModifier = Modifier.testTag(StandaloneTags.noticeDelete(notice.id)),
                    )
                }
            }
        }
        BottomToastHost(toastState)
    }
}

private fun noticeTitle(notice: LocalAnnouncement): String =
    notice.title.ifBlank { notice.body.lineSequence().first() }

@Composable
private fun DeleteNoticeDialog(name: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        title = stringResource(Res.string.library_delete_confirm_title),
        onDismissRequest = onDismiss,
        confirm = {
            StandardButton(
                text = stringResource(Res.string.library_delete),
                onClick = onConfirm,
                modifier = Modifier.testTag(StandaloneTags.NOTICE_DELETE_CONFIRM),
                hierarchy = ButtonHierarchy.Tertiary,
                intent = ButtonIntent.Critical,
            )
        },
        text = "$name\n\n" + stringResource(Res.string.library_delete_confirm_body),
        dismiss = {
            StandardButton(
                text = stringResource(Res.string.action_cancel),
                onClick = onDismiss,
                modifier = Modifier.testTag(StandaloneTags.NOTICE_DELETE_CANCEL),
                hierarchy = ButtonHierarchy.Tertiary,
                intent = ButtonIntent.Neutral,
            )
        },
    )
}

/**
 * A box to type anything and put it on the screen: a name, a sermon topic, a Bible reference.
 * Its look is the one set in Settings → Display, like every other slide.
 */
@Composable
private fun QuickText(
    onPresent: (String) -> Unit,
    onSave: (String) -> Unit,
    onClear: () -> Unit,
    isLive: Boolean,
) {
    var text by rememberSaveable { mutableStateOf("") }
    Column(
        modifier = Modifier.fillMaxWidth().padding(
            horizontal = AppTheme.spacing.spacing16,
        ).padding(top = AppTheme.spacing.spacing12),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
    ) {
        TextField(
            value = text.take(LibraryValidation.MAX_FIELD_CHARS),
            onValueChange = { text = it.take(LibraryValidation.MAX_FIELD_CHARS) },
            modifier = Modifier.testTag(StandaloneTags.QUICK_TEXT),
            label = stringResource(Res.string.quick_text_label),
            multiline = true,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10),
            modifier = Modifier.fillMaxWidth(),
        ) {
            StandardButton(
                text = stringResource(Res.string.quick_text_present),
                onClick = { onPresent(text) },
                modifier = Modifier.testTag(StandaloneTags.QUICK_TEXT_PRESENT).weight(1f),
                hierarchy = ButtonHierarchy.Secondary,
                intent = ButtonIntent.Neutral,
                icon = vectorResource(IconsRes.drawable.ic_wifi),
                fullWidth = true,
            )
            StandardButton(
                text = stringResource(Res.string.quick_text_save),
                onClick = { onSave(text) },
                modifier = Modifier.testTag(StandaloneTags.QUICK_TEXT_SAVE).weight(1f),
                hierarchy = ButtonHierarchy.Secondary,
                intent = ButtonIntent.Neutral,
                icon = vectorResource(IconsRes.drawable.ic_campaign),
                fullWidth = true,
            )
        }
        if (isLive) {
            StandardButton(
                text = stringResource(Res.string.action_clear_display),
                onClick = onClear,
                modifier = Modifier.testTag(StandaloneTags.QUICK_TEXT_CLEAR).fillMaxWidth(),
                hierarchy = ButtonHierarchy.Secondary,
                intent = ButtonIntent.Neutral,
                icon = vectorResource(IconsRes.drawable.ic_delete_outlined),
                fullWidth = true,
            )
        }
    }
}

@Composable
private fun NoticeRow(
    title: String,
    subtitle: String,
    isLive: Boolean,
    onProject: () -> Unit,
    onClear: () -> Unit,
    onAddToSchedule: (() -> Unit)?,
    onDelete: () -> Unit,
    modifier: Modifier,
    projectModifier: Modifier,
    clearModifier: Modifier,
    scheduleModifier: Modifier,
    deleteModifier: Modifier,
) {
    val colors = LocalAppColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(AppTheme.shapes.radius16)
            .background(if (isLive) colors.surfaceElevated else colors.surface)
            .clickable(onClick = onProject)
            .padding(AppTheme.spacing.spacing16),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
        ) {
            Icon(
                imageVector = vectorResource(IconsRes.drawable.ic_campaign),
                contentDescription = null,
                tint = if (isLive) colors.accent else colors.muted,
                modifier = Modifier.size(18.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing02),
            ) {
                Text(
                    text = title,
                    color = colors.text,
                    style = AppTheme.typography.bodyMediumMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        color = colors.muted,
                        style = AppTheme.typography.caption,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row {
                if (onAddToSchedule != null) {
                    IconButton(
                        icon = vectorResource(IconsRes.drawable.ic_playlist_add),
                        contentDescription = stringResource(Res.string.action_add_to_schedule),
                        onClick = onAddToSchedule,
                        modifier = scheduleModifier,
                        size = IconButtonSize.ExtraSmall,
                    )
                }
                IconButton(
                    icon = vectorResource(IconsRes.drawable.ic_delete_outline_outlined),
                    contentDescription = stringResource(Res.string.cd_delete),
                    onClick = onDelete,
                    modifier = deleteModifier,
                    size = IconButtonSize.ExtraSmall,
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10),
            modifier = Modifier.fillMaxWidth(),
        ) {
            StandardButton(
                text = stringResource(Res.string.action_go_live),
                onClick = onProject,
                modifier = projectModifier.weight(1f),
                hierarchy = ButtonHierarchy.Secondary,
                intent = ButtonIntent.Neutral,
                icon = vectorResource(IconsRes.drawable.ic_wifi),
                fullWidth = true,
            )
            if (isLive) {
                StandardButton(
                    text = stringResource(Res.string.action_clear_display),
                    onClick = onClear,
                    modifier = clearModifier.weight(1f),
                    hierarchy = ButtonHierarchy.Secondary,
                    intent = ButtonIntent.Neutral,
                    icon = vectorResource(IconsRes.drawable.ic_delete_outlined),
                    fullWidth = true,
                )
            }
        }
    }
}
