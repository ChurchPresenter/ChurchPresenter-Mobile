package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.model.SpinnerSize
import com.church.presenter.churchpresentermobile.composables.progress.ProgressSpinner
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_check_circle
import com.church.presenter.churchpresentermobile.icons.ic_lock
import com.church.presenter.churchpresentermobile.icons.ic_refresh
import com.church.presenter.churchpresentermobile.icons.ic_warning
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.settings_status_bibles
import com.church.presenter.churchpresentermobile.strings.settings_status_mobile_version
import com.church.presenter.churchpresentermobile.strings.settings_status_none
import com.church.presenter.churchpresentermobile.strings.settings_status_recheck
import com.church.presenter.churchpresentermobile.strings.settings_status_server_version
import com.church.presenter.churchpresentermobile.strings.settings_status_songbooks
import com.church.presenter.churchpresentermobile.strings.status_connected
import com.church.presenter.churchpresentermobile.strings.status_connecting
import com.church.presenter.churchpresentermobile.strings.status_error_title
import com.church.presenter.churchpresentermobile.strings.status_limited_functionality
import com.church.presenter.churchpresentermobile.strings.status_not_churchpresenter_body
import com.church.presenter.churchpresentermobile.strings.status_not_churchpresenter_title
import com.church.presenter.churchpresentermobile.strings.status_permission_present
import com.church.presenter.churchpresentermobile.strings.status_permission_schedule
import com.church.presenter.churchpresentermobile.strings.status_permission_upload
import com.church.presenter.churchpresentermobile.strings.status_permissions_title
import com.church.presenter.churchpresentermobile.strings.status_unauthorized_body
import com.church.presenter.churchpresentermobile.strings.status_unauthorized_title
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.viewmodel.StatusUiState
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * The Check Server Status modal's body on a phone: one card under the next,
 * and Recheck after them. [ServerStatusTablet] is the same states across a
 * tablet.
 */
@Composable
internal fun ServerStatusPhone(
    state: StatusUiState,
    appVersion: String,
    onRecheck: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScrollWithScrollbar(rememberScrollState())
            .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing12),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
    ) {
        when (state) {
            is StatusUiState.Loading -> PhoneLoading()
            is StatusUiState.Error -> PhoneFailure(
                icon = vectorResource(IconsRes.drawable.ic_warning),
                title = stringResource(Res.string.status_error_title),
                body = state.message,
                tag = UiTags.STATUS_DIALOG_ERROR,
            )
            is StatusUiState.Unauthorized -> PhoneFailure(
                icon = vectorResource(IconsRes.drawable.ic_lock),
                title = stringResource(Res.string.status_unauthorized_title),
                body = stringResource(Res.string.status_unauthorized_body),
                tag = UiTags.STATUS_DIALOG_UNAUTHORIZED,
            )
            is StatusUiState.NotChurchPresenter -> PhoneFailure(
                icon = vectorResource(IconsRes.drawable.ic_warning),
                title = stringResource(Res.string.status_not_churchpresenter_title),
                body = stringResource(Res.string.status_not_churchpresenter_body),
                tag = UiTags.STATUS_DIALOG_NOT_CHURCHPRESENTER,
            )
            is StatusUiState.Success -> PhoneAnswered(state, appVersion)
        }
        if (state !is StatusUiState.Loading) StatusRecheckButton(onRecheck)
    }
}

@Composable
private fun PhoneLoading() {
    Column(
        Modifier.fillMaxWidth().padding(vertical = AppTheme.spacing.spacing48),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing16),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ProgressSpinner(
            modifier = Modifier.testTag(UiTags.STATUS_DIALOG_LOADING),
            size = SpinnerSize.Large,
        )
        Text(
            stringResource(Res.string.status_connecting),
            style = AppTheme.typography.bodyMedium,
            color = AppTheme.colors.secondary,
        )
    }
}

/** A failure: the same three-line message whichever way the desktop refused. */
@Composable
private fun PhoneFailure(icon: ImageVector, title: String, body: String, tag: String) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = AppTheme.spacing.spacing32),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            icon,
            null,
            tint = AppTheme.colors.danger,
            modifier = Modifier.size(48.dp),
        )
        Text(
            title,
            style = AppTheme.typography.titleMedium,
            color = AppTheme.colors.danger,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag(tag),
        )
        Text(
            body,
            style = AppTheme.typography.caption,
            color = AppTheme.colors.secondary,
            textAlign = TextAlign.Center,
        )
    }
}

/** A desktop that answered: the verdict, its permissions, its content, and its warnings if any. */
@Composable
private fun PhoneAnswered(state: StatusUiState.Success, appVersion: String) {
    val status = state.status
    val warnings = state.warnings

    PhoneVerdictCard(state, appVersion)

    // Permissions
    StatusCard(modifier = Modifier.testTag(UiTags.STATUS_DIALOG_PERMISSIONS)) {
        StatusLabel(stringResource(Res.string.status_permissions_title))
        Spacer(Modifier.height(AppTheme.spacing.spacing08))
        StatusPermissionRow(
            stringResource(Res.string.status_permission_present),
            status.permissions.canPresent,
        )
        StatusPermissionRow(
            stringResource(Res.string.status_permission_schedule),
            status.permissions.canAddToSchedule,
        )
        StatusPermissionRow(
            stringResource(Res.string.status_permission_upload),
            status.permissions.canUploadFiles,
        )
    }

    // Content (bibles + songbooks)
    StatusCard {
        StatusLabel(stringResource(Res.string.settings_status_bibles))
        Spacer(Modifier.height(AppTheme.spacing.spacing04))
        Text(
            text = if (status.bibles.isEmpty()) {
                stringResource(Res.string.settings_status_none)
            } else {
                status.bibles.joinToString("\n") { "• $it" }
            },
            style = AppTheme.typography.caption,
            color = AppTheme.colors.secondary,
            modifier = Modifier.testTag(UiTags.STATUS_DIALOG_BIBLES),
        )
        Spacer(Modifier.height(AppTheme.spacing.spacing12))
        StatusLabel(stringResource(Res.string.settings_status_songbooks))
        Spacer(Modifier.height(AppTheme.spacing.spacing04))
        Text(
            text = if (status.songbooks.isEmpty()) {
                stringResource(Res.string.settings_status_none)
            } else {
                status.songbooks.joinToString("\n") { "• $it" }
            },
            style = AppTheme.typography.caption,
            color = AppTheme.colors.secondary,
            modifier = Modifier.testTag(UiTags.STATUS_DIALOG_SONGBOOKS),
        )
    }

    // Warnings
    if (warnings.isNotEmpty()) {
        StatusCard(
            containerColor = AppTheme.colors.dangerContainer,
            modifier = Modifier.testTag(UiTags.STATUS_DIALOG_WARNINGS),
        ) {
            warnings.forEach { warning ->
                Row(Modifier.padding(vertical = AppTheme.spacing.spacing04), verticalAlignment = Alignment.Top) {
                    Icon(
                        vectorResource(IconsRes.drawable.ic_warning),
                        null,
                        tint = AppTheme.colors.onDangerContainer,
                        modifier = Modifier.size(14.dp).padding(top = AppTheme.spacing.spacing02),
                    )
                    Spacer(Modifier.size(AppTheme.spacing.spacing08))
                    Text(
                        warning::class.simpleName ?: warning.toString(),
                        style = AppTheme.typography.caption,
                        color = AppTheme.colors.onDangerContainer,
                    )
                }
            }
        }
    }
}

/** The answered desktop's verdict: connected or limited, and the server and app versions. */
@Composable
private fun PhoneVerdictCard(state: StatusUiState.Success, appVersion: String) {
    val status = state.status
    val warnings = state.warnings
    val headerColor = if (warnings.isEmpty()) {
        AppTheme.colors.surface
    } else {
        AppTheme.colors.warningContainer
    }
    StatusCard(containerColor = headerColor) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                vectorResource(
                    if (warnings.isEmpty()) {
                        IconsRes.drawable.ic_check_circle
                    } else {
                        IconsRes.drawable.ic_warning
                    },
                ),
                null,
                tint = if (warnings.isEmpty()) {
                    AppTheme.colors.accent
                } else {
                    AppTheme.colors.warning
                },
                modifier = Modifier.size(28.dp),
            )
            Spacer(Modifier.size(AppTheme.spacing.spacing12))
            Column {
                Text(
                    text = if (warnings.isEmpty()) {
                        stringResource(Res.string.status_connected)
                    } else {
                        stringResource(Res.string.status_limited_functionality)
                    },
                    style = AppTheme.typography.titleSmall,
                    modifier = Modifier.testTag(UiTags.STATUS_DIALOG_CONNECTED),
                )
                // Server version — from API response
                status.appVersion?.let { version ->
                    Text(
                        stringResource(Res.string.settings_status_server_version, version),
                        style = AppTheme.typography.caption,
                        color = AppTheme.colors.secondary,
                        modifier = Modifier.testTag(UiTags.STATUS_DIALOG_SERVER_VERSION),
                    )
                }
                // Mobile app version
                Text(
                    stringResource(Res.string.settings_status_mobile_version, appVersion),
                    style = AppTheme.typography.caption,
                    color = AppTheme.colors.secondary,
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Shared composables for the status dialog
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun StatusCard(
    containerColor: Color = AppTheme.colors.inputBg,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Card(modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = containerColor)) {
        Column(Modifier.padding(AppTheme.spacing.spacing12)) { content() }
    }
}

@Composable
private fun StatusLabel(text: String) {
    Text(text, style = AppTheme.typography.labelMedium)
}

@Composable
private fun StatusPermissionRow(label: String, granted: Boolean) {
    Row(Modifier.padding(vertical = AppTheme.spacing.spacing04), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            vectorResource(if (granted) IconsRes.drawable.ic_check_circle else IconsRes.drawable.ic_warning),
            null,
            tint = if (granted) AppTheme.colors.accent else AppTheme.colors.danger,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.size(AppTheme.spacing.spacing06))
        Text(
            label,
            style = AppTheme.typography.caption,
            modifier = Modifier.weight(1f),
            color = if (granted) AppTheme.colors.text else AppTheme.colors.danger,
        )
        Text(
            if (granted) "true" else "false",
            style = AppTheme.typography.labelMedium,
            color = if (granted) AppTheme.colors.accent else AppTheme.colors.danger,
        )
    }
}

@Composable
private fun StatusRecheckButton(onClick: () -> Unit) {
    StandardButton(
        text = stringResource(Res.string.settings_status_recheck),
        onClick = onClick,
        hierarchy = ButtonHierarchy.Secondary,
        intent = ButtonIntent.Neutral,
        icon = vectorResource(IconsRes.drawable.ic_refresh),
        fullWidth = true,
    )
}

/**
 * Confirms a mode switch before it takes effect.
 *
 * Switching mode redirects where every projection action goes, which is not
 * something to discover mid-service — so the dialog names the consequence
 * rather than asking a generic "are you sure?".
 */
