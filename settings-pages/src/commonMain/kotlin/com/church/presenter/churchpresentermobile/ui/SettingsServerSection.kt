package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.DeepLinkHandler
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.field.PasswordField
import com.church.presenter.churchpresentermobile.composables.field.TextField
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.surface.HorizontalDivider
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_check
import com.church.presenter.churchpresentermobile.icons.ic_close
import com.church.presenter.churchpresentermobile.icons.ic_qr_code_scanner
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.ServerStatus
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.cd_hide_key
import com.church.presenter.churchpresentermobile.strings.cd_show_key
import com.church.presenter.churchpresentermobile.strings.qr_scan_button
import com.church.presenter.churchpresentermobile.strings.settings_allowed
import com.church.presenter.churchpresentermobile.strings.settings_api_key_hint
import com.church.presenter.churchpresentermobile.strings.settings_api_key_label
import com.church.presenter.churchpresentermobile.strings.settings_api_key_not_accepted
import com.church.presenter.churchpresentermobile.strings.settings_device_can
import com.church.presenter.churchpresentermobile.strings.settings_draft_url_label
import com.church.presenter.churchpresentermobile.strings.settings_host_label
import com.church.presenter.churchpresentermobile.strings.settings_host_no_answer
import com.church.presenter.churchpresentermobile.strings.settings_host_placeholder
import com.church.presenter.churchpresentermobile.strings.settings_none_found
import com.church.presenter.churchpresentermobile.strings.settings_not_allowed
import com.church.presenter.churchpresentermobile.strings.settings_on_the_computer
import com.church.presenter.churchpresentermobile.strings.settings_or_type_it
import com.church.presenter.churchpresentermobile.strings.settings_port_label
import com.church.presenter.churchpresentermobile.strings.settings_port_placeholder
import com.church.presenter.churchpresentermobile.strings.settings_qr_body
import com.church.presenter.churchpresentermobile.strings.settings_qr_title
import com.church.presenter.churchpresentermobile.strings.settings_qr_title_fastest
import com.church.presenter.churchpresentermobile.strings.settings_reset_to_default
import com.church.presenter.churchpresentermobile.strings.settings_server_address_version
import com.church.presenter.churchpresentermobile.strings.settings_status_address_label
import com.church.presenter.churchpresentermobile.strings.settings_status_bibles
import com.church.presenter.churchpresentermobile.strings.settings_status_recheck
import com.church.presenter.churchpresentermobile.strings.settings_status_songbooks
import com.church.presenter.churchpresentermobile.strings.settings_try_again
import com.church.presenter.churchpresentermobile.strings.status_permission_present
import com.church.presenter.churchpresentermobile.strings.status_permission_schedule
import com.church.presenter.churchpresentermobile.strings.status_permission_upload
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.viewmodel.StatusUiState
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * The server fields as the sheet is editing them.
 *
 * Plain values rather than the ViewModel that holds them, so the form can be
 * drawn by a composable the sheet does not hand its ViewModel to (AGENT.md,
 * "ViewModel ownership"). The errors ride along because the field that shows
 * one is the field that holds the value.
 */
internal data class ServerDraft(
    val host: String,
    val port: String,
    val apiKey: String,
    val customDeviceName: String,
    val displayName: String,
    val hostError: String? = null,
    val portError: String? = null,
)

/**
 * The address as typed, for the status card and the sidebar to name while it is being edited.
 * A field left blank falls back to the saved value, so clearing one never shows a bare ":8765".
 */
internal fun ServerDraft.address(saved: AppSettings): String =
    "${host.trim().ifBlank { saved.host }}:${port.trim().ifBlank { saved.port.toString() }}"

/** What typing into each of [ServerDraft]'s fields does, and the reset beside them. */
internal class ServerDraftEdits(
    val onHost: (String) -> Unit,
    val onPort: (String) -> Unit,
    val onApiKey: (String) -> Unit,
    val onCustomDeviceName: (String) -> Unit,
    val onDisplayName: (String) -> Unit,
    val onReset: () -> Unit,
)

@Composable
internal fun ServerSection(
    appSettings: AppSettings,
    activeUrl: String,
    draft: ServerDraft,
    edits: ServerDraftEdits,
    draftUrl: String?,
    status: StatusUiState?,
    onCheckStatus: () -> Unit,
    twoPane: Boolean,
) {
    val colors = LocalAppColors.current
    val verdict = status?.let { serverVerdict(it) }
    val saved = "${appSettings.host}:${appSettings.port}"
    val address = draft.address(saved = appSettings)
    if (verdict != null) {
        StatusCard(
            verdict = verdict,
            // The version belongs to the server that was checked; once the fields name another, it would mislead.
            address = (status as? StatusUiState.Success)?.status?.appVersion?.takeIf { address == saved }
                ?.let { stringResource(Res.string.settings_server_address_version, address, it) }
                ?: address,
            onRecheck = onCheckStatus,
            twoPane = twoPane,
        )
    } else {
        Text(
            activeUrl,
            color = colors.muted,
            style = AppTheme.typography.caption,
            modifier = Modifier.padding(horizontal = AppTheme.spacing.spacing04).testTag(UiTags.SETTINGS_ACTIVE_URL),
        )
    }
    val connected = verdict?.tone == ConnectionTone.GOOD
    val noAnswer = stringResource(Res.string.settings_host_no_answer)
    val keyRefused = stringResource(Res.string.settings_api_key_not_accepted)
    if (LocalQrScanner.current.hasCamera) {
        QrCard(
            tint = colors.accent,
            prominent = !connected,
            twoPane = twoPane,
            onScanned = { url -> DeepLinkHandler.handle(url, appSettings) },
        )
        if (!connected) OrTypeIt()
    }
    Column {
        GroupLabel(
            stringResource(Res.string.settings_status_address_label),
            modifier = Modifier.testTag(UiTags.SETTINGS_SERVER_SECTION),
        ) {
            StandardButton(
                text = stringResource(Res.string.settings_reset_to_default),
                onClick = { edits.onReset() },
                modifier = Modifier.testTag(UiTags.SETTINGS_RESET),
                hierarchy = ButtonHierarchy.Tertiary,
            )
        }
        LookCard(
            padding = PaddingValues(
                start = AppTheme.spacing.spacing20,
                end = AppTheme.spacing.spacing20,
                top = AppTheme.spacing.spacing06,
                bottom = AppTheme.spacing.spacing10,
            ),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing16)) {
                TextField(
                    value = draft.host,
                    onValueChange = edits.onHost,
                    modifier = Modifier.weight(2f).testTag(UiTags.SETTINGS_HOST),
                    label = stringResource(Res.string.settings_host_label),
                    placeholder = stringResource(Res.string.settings_host_placeholder),
                    error = draft.hostError
                        ?: noAnswer.takeIf { verdict?.blame == FieldBlame.HOST },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                )
                TextField(
                    value = draft.port,
                    onValueChange = edits.onPort,
                    modifier = Modifier.weight(1f).testTag(UiTags.SETTINGS_PORT),
                    label = stringResource(Res.string.settings_port_label),
                    placeholder = stringResource(Res.string.settings_port_placeholder),
                    error = draft.portError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }
            PasswordField(
                value = draft.apiKey,
                onValueChange = edits.onApiKey,
                label = stringResource(Res.string.settings_api_key_label),
                showContentDescription = stringResource(Res.string.cd_show_key),
                hideContentDescription = stringResource(Res.string.cd_hide_key),
                modifier = Modifier.testTag(UiTags.SETTINGS_API_KEY),
                helper = stringResource(Res.string.settings_api_key_hint),
                error = keyRefused.takeIf { verdict?.blame == FieldBlame.KEY },
            )
        }
        if (draftUrl != null) DraftUrlPreview(draftUrl)
    }
    val serverStatus = (status as? StatusUiState.Success)?.status
    if (serverStatus != null) {
        PermissionsCard(serverStatus)
        LibraryCard(serverStatus)
    }
}

@Composable
private fun StatusCard(
    verdict: ServerVerdict,
    address: String,
    onRecheck: () -> Unit,
    twoPane: Boolean,
) {
    val colors = LocalAppColors.current
    val tone = colors.toneColor(verdict.tone)
    val shape = AppTheme.shapes.radius16
    val body: @Composable (Modifier) -> Unit = { modifier ->
        Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing16)) {
            Box(Modifier.padding(top = AppTheme.spacing.spacing02)) { StatusDot(tone, size = 14.dp) }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(verdict.title),
                    color = colors.text,
                    style = AppTheme.typography.titleMedium,
                )
                Text(
                    address,
                    color = colors.muted,
                    style = AppTheme.typography.caption,
                    modifier = Modifier.padding(top = AppTheme.spacing.spacing06).testTag(UiTags.SETTINGS_ACTIVE_URL),
                )
                if (verdict.reasons.isNotEmpty()) {
                    Column(
                        modifier = Modifier.padding(top = AppTheme.spacing.spacing12),
                        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06),
                    ) {
                        verdict.reasons.forEach { reason ->
                            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08)) {
                                Box(
                                    Modifier.padding(
                                        top = AppTheme.spacing.spacing08,
                                    ).size(5.dp).clip(AppTheme.shapes.full).background(tone),
                                )
                                Text(
                                    stringResource(reason),
                                    color = colors.secondary,
                                    style = AppTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    val button: @Composable () -> Unit = {
        val label = stringResource(
            if (verdict.retry) Res.string.settings_try_again else Res.string.settings_status_recheck,
        )
        val tag = Modifier.testTag(UiTags.SETTINGS_CHECK_STATUS)
        if (verdict.tone == ConnectionTone.BAD) {
            StandardButton(
                text = label,
                onClick = onRecheck,
                modifier = tag,
                intent = ButtonIntent.Critical,
            )
        } else {
            StandardButton(
                text = label,
                onClick = onRecheck,
                modifier = tag,
                hierarchy = ButtonHierarchy.Secondary,
                intent = ButtonIntent.Neutral,
            )
        }
    }
    val container = Modifier
        .fillMaxWidth()
        .clip(shape)
        .background(tone.copy(alpha = 0.1f))
        .border(1.dp, tone.copy(alpha = 0.35f), shape)
        .padding(horizontal = AppTheme.spacing.spacing24, vertical = AppTheme.spacing.spacing20)
    if (twoPane) {
        Row(modifier = container, horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing16)) {
            body(Modifier.weight(1f))
            button()
        }
    } else {
        Column(modifier = container, verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing16)) {
            body(Modifier)
            button()
        }
    }
}

@Composable
internal fun QrCard(
    tint: Color,
    prominent: Boolean,
    twoPane: Boolean,
    onScanned: (String) -> Unit,
) {
    val colors = LocalAppColors.current
    val shape = AppTheme.shapes.radius16
    val frame = if (prominent) {
        Modifier.clip(shape).background(tint.copy(alpha = 0.12f)).border(1.5.dp, tint.copy(alpha = 0.45f), shape)
    } else {
        Modifier
            .clip(shape)
            .background(tint.copy(alpha = 0.06f))
            .drawBehind {
                val w = 1.5.dp.toPx()
                drawRoundRect(
                    color = tint.copy(alpha = 0.45f),
                    topLeft = Offset(w / 2, w / 2),
                    size = Size(size.width - w, size.height - w),
                    cornerRadius = CornerRadius(18.dp.toPx()),
                    style = Stroke(width = w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))),
                )
            }
    }
    val text: @Composable (Modifier) -> Unit = { modifier ->
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing16),
        ) {
            IconTile(
                vectorResource(IconsRes.drawable.ic_qr_code_scanner),
                tint,
                size = 52.dp,
                radius = AppTheme.radius.radius16,
                iconSize = 26.dp,
                alpha = 0.16f,
            )
            Column {
                Text(
                    stringResource(
                        if (prominent) Res.string.settings_qr_title_fastest else Res.string.settings_qr_title,
                    ),
                    color = colors.text,
                    style = AppTheme.typography.titleSmall,
                )
                Text(
                    stringResource(Res.string.settings_qr_body),
                    color = colors.muted,
                    style = AppTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = AppTheme.spacing.spacing04),
                )
            }
        }
    }
    val scan: @Composable (Modifier) -> Unit = { modifier ->
        LocalQrScanner.current.launcher(onScanned) { launch ->
            StandardButton(
                text = stringResource(Res.string.qr_scan_button),
                onClick = launch,
                modifier = modifier,
                icon = vectorResource(IconsRes.drawable.ic_qr_code_scanner),
            )
        }
    }
    if (twoPane) {
        Row(
            modifier = Modifier.fillMaxWidth().then(frame).padding(
                horizontal = AppTheme.spacing.spacing20,
                vertical = AppTheme.spacing.spacing20,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing16),
        ) {
            text(Modifier.weight(1f))
            scan(Modifier)
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth().then(frame).padding(
                horizontal = AppTheme.spacing.spacing20,
                vertical = AppTheme.spacing.spacing20,
            ),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing16),
        ) {
            text(Modifier)
            scan(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun OrTypeIt() {
    val colors = LocalAppColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
    ) {
        HorizontalDivider(Modifier.weight(1f))
        Eyebrow(stringResource(Res.string.settings_or_type_it), colors.muted)
        HorizontalDivider(Modifier.weight(1f))
    }
}

@Composable
private fun PermissionsCard(status: ServerStatus) {
    Column {
        GroupLabel(stringResource(Res.string.settings_device_can))
        LookCard {
            PermissionRow(stringResource(Res.string.status_permission_present), status.permissions.canPresent)
            HorizontalDivider()
            PermissionRow(stringResource(Res.string.status_permission_schedule), status.permissions.canAddToSchedule)
            HorizontalDivider()
            PermissionRow(stringResource(Res.string.status_permission_upload), status.permissions.canUploadFiles)
        }
    }
}

@Composable
private fun PermissionRow(label: String, allowed: Boolean) {
    val colors = LocalAppColors.current
    val tone = if (allowed) colors.accent else colors.danger
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = AppTheme.spacing.spacing12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
    ) {
        IconTile(
            vectorResource(if (allowed) IconsRes.drawable.ic_check else IconsRes.drawable.ic_close),
            tone,
            size = 24.dp,
            radius = AppTheme.radius.radius12,
            iconSize = 14.dp,
            alpha = 0.16f,
        )
        Text(
            label,
            color = colors.secondary,
            style = AppTheme.typography.labelLargeMedium,
            modifier = Modifier.weight(1f),
        )
        Text(
            stringResource(if (allowed) Res.string.settings_allowed else Res.string.settings_not_allowed),
            color = tone,
            style = AppTheme.typography.labelMediumBold,
        )
    }
}

@Composable
private fun LibraryCard(status: ServerStatus) {
    Column {
        GroupLabel(stringResource(Res.string.settings_on_the_computer))
        LookCard {
            LibraryRow(stringResource(Res.string.settings_status_bibles), status.bibles)
            HorizontalDivider()
            LibraryRow(stringResource(Res.string.settings_status_songbooks), status.songbooks)
        }
    }
}

@Composable
private fun LibraryRow(label: String, names: List<String>) {
    val colors = LocalAppColors.current
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = AppTheme.spacing.spacing12)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
        ) {
            Text(
                label,
                color = colors.secondary,
                style = AppTheme.typography.labelLargeMedium,
                modifier = Modifier.weight(1f),
            )
            if (names.isEmpty()) {
                Text(
                    stringResource(Res.string.settings_none_found),
                    color = colors.danger,
                    style = AppTheme.typography.bodyMediumMedium,
                )
            }
        }
        if (names.isNotEmpty()) {
            Column(
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06),
                modifier = Modifier.fillMaxWidth().padding(top = AppTheme.spacing.spacing10),
            ) {
                names.forEach { name ->
                    Text(
                        name,
                        color = colors.secondary,
                        style = AppTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(AppTheme.shapes.radius12)
                            .background(colors.surfaceStrong)
                            .border(1.dp, colors.border, AppTheme.shapes.radius12)
                            .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing10),
                    )
                }
            }
        }
    }
}

@Composable
private fun DraftUrlPreview(draftBaseUrl: String) {
    val colors = LocalAppColors.current
    Column(
        modifier = Modifier.padding(
            top = AppTheme.spacing.spacing10,
            start = AppTheme.spacing.spacing04,
            end = AppTheme.spacing.spacing04,
        ),
    ) {
        Text(
            stringResource(Res.string.settings_draft_url_label),
            style = AppTheme.typography.caption,
            color = colors.muted,
        )
        Text(
            text = "$draftBaseUrl/songs",
            style = AppTheme.typography.labelSmall,
            color = colors.text,
            modifier = Modifier
                .padding(top = AppTheme.spacing.spacing04)
                .fillMaxWidth()
                .testTag(UiTags.SETTINGS_DRAFT_URL)
                .clip(AppTheme.shapes.radius08)
                .background(colors.inputBg)
                .padding(horizontal = AppTheme.spacing.spacing10, vertical = AppTheme.spacing.spacing06),
        )
    }
}
