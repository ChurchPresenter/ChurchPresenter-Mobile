package com.church.presenter.churchpresentermobile.ui.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import com.church.presenter.churchpresentermobile.calendar.sync.SyncFailReason
import com.church.presenter.churchpresentermobile.calendar.sync.SyncStatus
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.feedback.InlineMessage
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.model.MessageIntent
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.calendar_cancel
import com.church.presenter.churchpresentermobile.strings.calendar_sync_denied
import com.church.presenter.churchpresentermobile.strings.calendar_sync_desktop_off
import com.church.presenter.churchpresentermobile.strings.calendar_sync_done
import com.church.presenter.churchpresentermobile.strings.calendar_sync_enroll
import com.church.presenter.churchpresentermobile.strings.calendar_sync_enroll_needs_desktop
import com.church.presenter.churchpresentermobile.strings.calendar_sync_failed
import com.church.presenter.churchpresentermobile.strings.calendar_sync_failed_blocked
import com.church.presenter.churchpresentermobile.strings.calendar_sync_failed_connection
import com.church.presenter.churchpresentermobile.strings.calendar_sync_failed_service
import com.church.presenter.churchpresentermobile.strings.calendar_sync_failed_too_many
import com.church.presenter.churchpresentermobile.strings.calendar_sync_intro
import com.church.presenter.churchpresentermobile.strings.calendar_sync_leave
import com.church.presenter.churchpresentermobile.strings.calendar_sync_now
import com.church.presenter.churchpresentermobile.strings.calendar_sync_or_ask
import com.church.presenter.churchpresentermobile.strings.calendar_sync_qr_invalid
import com.church.presenter.churchpresentermobile.strings.calendar_sync_scan_body
import com.church.presenter.churchpresentermobile.strings.calendar_sync_scan_title
import com.church.presenter.churchpresentermobile.strings.calendar_sync_status_code_expired
import com.church.presenter.churchpresentermobile.strings.calendar_sync_status_failed
import com.church.presenter.churchpresentermobile.strings.calendar_sync_status_synced
import com.church.presenter.churchpresentermobile.strings.calendar_sync_status_syncing
import com.church.presenter.churchpresentermobile.strings.calendar_sync_status_unauthorized
import com.church.presenter.churchpresentermobile.strings.calendar_sync_title
import com.church.presenter.churchpresentermobile.strings.calendar_sync_waiting_body
import com.church.presenter.churchpresentermobile.strings.calendar_sync_waiting_title
import com.church.presenter.churchpresentermobile.strings.calendar_try_again
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.viewmodel.EnrollFlow
import org.jetbrains.compose.resources.stringResource

/** A button that opens the camera and hands back the text of the QR it read. The app supplies it. */
typealias ScanButton = @Composable (onScanned: (String) -> Unit, modifier: Modifier) -> Unit

/**
 * Enrolling with the church computer and, once enrolled, how the sync is doing: the code the
 * operator compares with their prompt, then the scanner for the QR the computer shows.
 */
@Composable
internal fun CalendarSyncSheet(
    status: SyncStatus,
    flow: EnrollFlow,
    canReachDesktop: Boolean,
    actions: SyncActions,
    scanButton: ScanButton,
    onDismiss: () -> Unit,
) {
    CalendarSheet(onDismiss) {
        CalendarSyncSheetContent(status, flow, canReachDesktop, actions, scanButton, onDismiss)
    }
}

/**
 * What the sheet says, without the sheet around it.
 *
 * Separate so that each state can be photographed: a modal sheet is its own window and a capture
 * of the screen behind it shows nothing of what it is covering.
 */
@Composable
internal fun CalendarSyncSheetContent(
    status: SyncStatus,
    flow: EnrollFlow,
    canReachDesktop: Boolean,
    actions: SyncActions,
    scanButton: ScanButton,
    onDismiss: () -> Unit,
) {
    SheetTitle(stringResource(Res.string.calendar_sync_title), onClose = onDismiss)
    Spacer(Modifier.height(AppTheme.spacing.spacing12))
    when {
        status is SyncStatus.NotEnrolled || status is SyncStatus.Unauthorized || status is SyncStatus.CodeExpired ->
            EnrollPanel(status, flow, canReachDesktop, actions, scanButton)
        else -> EnrolledPanel(status, actions)
    }
    Spacer(Modifier.height(AppTheme.spacing.spacing08))
}

@Composable
private fun EnrollPanel(
    status: SyncStatus,
    flow: EnrollFlow,
    canReachDesktop: Boolean,
    actions: SyncActions,
    scanButton: ScanButton,
) {
    val colors = LocalAppColors.current
    when (flow) {
        EnrollFlow.Idle, EnrollFlow.Denied, EnrollFlow.SyncOff, is EnrollFlow.Failed ->
            EnrollStart(status, flow, canReachDesktop, actions, scanButton)
        is EnrollFlow.WaitingForApproval -> {
            TitleText(
                stringResource(Res.string.calendar_sync_waiting_title),
                style = AppTheme.typography.bodyLargeSemiBold,
            )
            Spacer(Modifier.height(AppTheme.spacing.spacing06))
            BasicText(
                text = stringResource(Res.string.calendar_sync_waiting_body),
                style = AppTheme.typography.caption.copy(color = colors.secondary),
            )
            Spacer(Modifier.height(AppTheme.spacing.spacing16))
            BasicText(
                text = flow.code.chunked(CODE_GROUP).joinToString(" "),
                style = AppTheme.typography.displayMedium.copy(color = colors.text, textAlign = TextAlign.Center),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(AppTheme.spacing.spacing16))
            StandardButton(
                text = stringResource(Res.string.calendar_cancel),
                onClick = actions.onReset,
                modifier = Modifier.testTag(SheetTags.SYNC_CANCEL),
                hierarchy = ButtonHierarchy.Secondary,
                intent = ButtonIntent.Neutral,
                fullWidth = true,
            )
        }
        EnrollFlow.ScanQr -> {
            TitleText(
                stringResource(Res.string.calendar_sync_scan_title),
                style = AppTheme.typography.bodyLargeSemiBold,
            )
            Spacer(Modifier.height(AppTheme.spacing.spacing06))
            BasicText(
                text = stringResource(Res.string.calendar_sync_scan_body),
                style = AppTheme.typography.caption.copy(color = colors.secondary),
            )
            Spacer(Modifier.height(AppTheme.spacing.spacing16))
            scanButton(actions.onScanned, Modifier.fillMaxWidth().testTag(SheetTags.SYNC_SCAN))
            Spacer(Modifier.height(AppTheme.spacing.spacing08))
            StandardButton(
                text = stringResource(Res.string.calendar_cancel),
                onClick = actions.onReset,
                modifier = Modifier.testTag(SheetTags.SYNC_CANCEL),
                hierarchy = ButtonHierarchy.Secondary,
                intent = ButtonIntent.Neutral,
                fullWidth = true,
            )
        }
        EnrollFlow.Done -> {
            BasicText(
                text = stringResource(Res.string.calendar_sync_done),
                style = AppTheme.typography.bodyMediumSemiBold.copy(color = colors.accent),
            )
        }
    }
}

/** Before an enrolment, or after one that did not finish: why, and the two ways to (re)start it. */
@Composable
private fun EnrollStart(
    status: SyncStatus,
    flow: EnrollFlow,
    canReachDesktop: Boolean,
    actions: SyncActions,
    scanButton: ScanButton,
) {
    val colors = LocalAppColors.current
    if (status is SyncStatus.Unauthorized || status is SyncStatus.CodeExpired) {
        InlineMessage(
            text = stringResource(
                if (status is SyncStatus.CodeExpired) {
                    Res.string.calendar_sync_status_code_expired
                } else {
                    Res.string.calendar_sync_status_unauthorized
                },
            ),
            intent = MessageIntent.Error,
        )
        Spacer(Modifier.height(AppTheme.spacing.spacing08))
    }
    BasicText(
        text = stringResource(Res.string.calendar_sync_intro),
        style = AppTheme.typography.caption.copy(color = colors.secondary),
    )
    Spacer(Modifier.height(AppTheme.spacing.spacing12))
    when (flow) {
        EnrollFlow.Denied -> HintText(stringResource(Res.string.calendar_sync_denied))
        EnrollFlow.SyncOff -> HintText(stringResource(Res.string.calendar_sync_desktop_off))
        is EnrollFlow.Failed -> HintText(
            if (flow.message.isEmpty()) {
                stringResource(Res.string.calendar_sync_qr_invalid)
            } else {
                stringResource(Res.string.calendar_sync_failed, flow.message)
            },
        )
        else -> Unit
    }
    Spacer(Modifier.height(AppTheme.spacing.spacing08))
    // The usual way in: an invite the church computer shows, scanned from anywhere.
    scanButton(actions.onScanned, Modifier.fillMaxWidth().testTag(SheetTags.SYNC_SCAN))
    Spacer(Modifier.height(AppTheme.spacing.spacing10))
    HintText(stringResource(Res.string.calendar_sync_or_ask))
    if (!canReachDesktop) HintText(stringResource(Res.string.calendar_sync_enroll_needs_desktop))
    Spacer(Modifier.height(AppTheme.spacing.spacing06))
    StandardButton(
        text = stringResource(
            if (flow == EnrollFlow.Idle) Res.string.calendar_sync_enroll else Res.string.calendar_try_again,
        ),
        onClick = actions.onEnroll,
        modifier = Modifier.fillMaxWidth().testTag(SheetTags.SYNC_ENROLL),
        hierarchy = ButtonHierarchy.Secondary,
        intent = ButtonIntent.Neutral,
        enabled = canReachDesktop,
    )
}

@Composable
private fun EnrolledPanel(status: SyncStatus, actions: SyncActions) {
    val colors = LocalAppColors.current
    val (line, color) = when (status) {
        is SyncStatus.Synced -> stringResource(
            Res.string.calendar_sync_status_synced,
            status.at.take(TIME_CHARS).replace('T', ' '),
        ) to colors.accent
        SyncStatus.Syncing -> stringResource(Res.string.calendar_sync_status_syncing) to colors.muted
        is SyncStatus.Failed -> failureText(status) to colors.danger
        else -> "" to colors.muted
    }
    BasicText(
        text = line,
        style = AppTheme.typography.labelMedium.copy(color = color),
    )
    Spacer(Modifier.height(AppTheme.spacing.spacing16))
    Row(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StandardButton(
            text = stringResource(Res.string.calendar_sync_now),
            onClick = actions.onSyncNow,
            modifier = Modifier.weight(1f).testTag(SheetTags.SYNC_NOW),
        )
        StandardButton(
            text = stringResource(Res.string.calendar_sync_leave),
            onClick = actions.onLeave,
            modifier = Modifier.testTag(SheetTags.SYNC_LEAVE),
            hierarchy = ButtonHierarchy.Secondary,
            intent = ButtonIntent.Neutral,
        )
    }
}

private const val CODE_GROUP = 3
private const val TIME_CHARS = 16

/** What a failed round means for the person holding the phone, by why it failed. */
@Composable
private fun failureText(status: SyncStatus.Failed): String = when (status.reason) {
    SyncFailReason.CONNECTION -> stringResource(Res.string.calendar_sync_failed_connection)
    SyncFailReason.TOO_MANY -> stringResource(Res.string.calendar_sync_failed_too_many)
    SyncFailReason.BLOCKED -> stringResource(Res.string.calendar_sync_failed_blocked)
    SyncFailReason.SERVICE -> stringResource(Res.string.calendar_sync_failed_service)
    SyncFailReason.OTHER -> stringResource(Res.string.calendar_sync_status_failed, status.message)
}
