package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.selection.ChoiceCard
import com.church.presenter.churchpresentermobile.composables.selection.ToggleRow
import com.church.presenter.churchpresentermobile.composables.surface.HorizontalDivider
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_info_outlined
import com.church.presenter.churchpresentermobile.icons.ic_mail_outline
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.app_title
import com.church.presenter.churchpresentermobile.strings.contact_us_title
import com.church.presenter.churchpresentermobile.strings.mode_calendar_body
import com.church.presenter.churchpresentermobile.strings.mode_remote_body
import com.church.presenter.churchpresentermobile.strings.mode_standalone_body
import com.church.presenter.churchpresentermobile.strings.settings_about_copyright
import com.church.presenter.churchpresentermobile.strings.settings_app_version
import com.church.presenter.churchpresentermobile.strings.settings_computer_explain
import com.church.presenter.churchpresentermobile.strings.settings_connection_status_label
import com.church.presenter.churchpresentermobile.strings.settings_copy_from
import com.church.presenter.churchpresentermobile.strings.settings_developer_section
import com.church.presenter.churchpresentermobile.strings.settings_mode_footnote
import com.church.presenter.churchpresentermobile.strings.settings_mode_heading
import com.church.presenter.churchpresentermobile.strings.settings_privacy_section
import com.church.presenter.churchpresentermobile.strings.settings_server_section
import com.church.presenter.churchpresentermobile.strings.settings_server_version
import com.church.presenter.churchpresentermobile.strings.settings_status_address_label
import com.church.presenter.churchpresentermobile.strings.settings_telemetry_description
import com.church.presenter.churchpresentermobile.strings.settings_telemetry_label
import com.church.presenter.churchpresentermobile.strings.settings_test_error_body
import com.church.presenter.churchpresentermobile.strings.settings_test_error_send
import com.church.presenter.churchpresentermobile.strings.settings_test_error_sent
import com.church.presenter.churchpresentermobile.strings.settings_test_error_title
import com.church.presenter.churchpresentermobile.strings.settings_tvs_on_wifi
import com.church.presenter.churchpresentermobile.tv.SourceKind
import com.church.presenter.churchpresentermobile.tv.TvSource
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import com.church.presenter.churchpresentermobile.util.CrashReporting
import com.church.presenter.churchpresentermobile.viewmodel.StatusUiState
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * One page of the settings sheet: the controls of the section chosen in the
 * menu, in a scrolling column.
 *
 * @param status The desktop connection, or null in a mode that has no desktop;
 *   Server, Diagnostics and About read it.
 * @param draftUrl The base URL the server fields currently spell, or null when
 *   it is the one already saved — the preview only appears while they differ.
 * @param onCheckStatus Runs the server check again; its answer shows on the Server page.
 * @param onOpenServer Opens the Server page, from the status line on Diagnostics.
 */
@Composable
internal fun SettingsPage(
    section: SettingsSection,
    appSettings: AppSettings,
    appMode: AppMode,
    activeUrl: String,
    draft: ServerDraft,
    edits: ServerDraftEdits,
    draftUrl: String?,
    themeMode: ThemeMode,
    telemetryEnabled: Boolean,
    status: StatusUiState?,
    onModeTapped: (AppMode) -> Unit,
    onThemeMode: (ThemeMode) -> Unit,
    onTelemetry: (Boolean) -> Unit,
    onCheckStatus: () -> Unit,
    onContact: () -> Unit,
    twoPane: Boolean,
    appVersion: String,
    isDebugBuild: Boolean = false,
    displayPage: @Composable () -> Unit = {},
    tvPicker: @Composable (TvSource) -> Unit = {},
    onOpenServer: () -> Unit = {},
) {
    val scroll = rememberScrollState()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScrollbar(scroll)
            .verticalScroll(scroll)
            .padding(
                if (twoPane) {
                    PaddingValues(
                        start = AppTheme.spacing.spacing40,
                        end = AppTheme.spacing.spacing40,
                        top = AppTheme.spacing.spacing28,
                        bottom = AppTheme.spacing.spacing40,
                    )
                } else {
                    PaddingValues(
                        start = AppTheme.spacing.spacing20,
                        end = AppTheme.spacing.spacing20,
                        top = AppTheme.spacing.spacing10,
                        bottom = AppTheme.spacing.spacing32,
                    )
                },
            ),
    ) {
        Column(
            modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing28),
        ) {
            when (section) {
                SettingsSection.MODE -> ModeSection(appMode = appMode, onModeTapped = onModeTapped)
                SettingsSection.DISPLAY -> Column(modifier = Modifier.testTag(UiTags.SETTINGS_DISPLAY_SECTION)) {
                    displayPage()
                }
                SettingsSection.SERVER -> ServerSection(
                    appSettings = appSettings,
                    activeUrl = activeUrl,
                    draft = draft,
                    edits = edits,
                    draftUrl = draftUrl,
                    status = status,
                    onCheckStatus = onCheckStatus,
                    twoPane = twoPane,
                )
                SettingsSection.COMPUTER -> ComputerSection(appSettings = appSettings)
                SettingsSection.TVS -> Column {
                    GroupLabel(
                        stringResource(Res.string.settings_tvs_on_wifi),
                        modifier = Modifier.testTag(UiTags.SETTINGS_TVS_SECTION),
                    )
                    tvPicker(desktopSource(appSettings))
                }
                SettingsSection.DEVICE -> DeviceSection(draft = draft, edits = edits)
                SettingsSection.APPEARANCE -> AppearanceSection(themeMode = themeMode, onThemeMode = onThemeMode)
                SettingsSection.DIAGNOSTICS -> DiagnosticsSection(
                    status = status,
                    address = "${appSettings.host}:${appSettings.port}",
                    telemetryEnabled = telemetryEnabled,
                    onTelemetry = onTelemetry,
                    onOpenServer = onOpenServer,
                    appVersion = appVersion,
                    isDebugBuild = isDebugBuild,
                )
                SettingsSection.LEARN -> LearnSection()
                SettingsSection.ABOUT -> AboutSection(
                    status = status,
                    appVersion = appVersion,
                    onContact = onContact,
                )
            }
        }
    }
}

/** The computer this phone is connected to, as a TV reaches it. */
internal fun desktopSource(settings: AppSettings): TvSource = TvSource(
    name = settings.host,
    host = settings.host,
    port = settings.port,
    kind = SourceKind.DESKTOP,
    apiKey = settings.apiKey,
)

/** The modes the Mode page offers, in order; the position names each card's test tag. */
val settingsModes = listOf(AppMode.REMOTE, AppMode.STANDALONE, AppMode.CALENDAR)

@Composable
private fun ModeSection(appMode: AppMode, onModeTapped: (AppMode) -> Unit) {
    val colors = LocalAppColors.current
    Column {
        GroupLabel(
            stringResource(Res.string.settings_mode_heading),
            modifier = Modifier.testTag(UiTags.SETTINGS_MODE_SECTION),
        )
        Column(
            modifier = Modifier.selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10),
        ) {
            settingsModes.forEachIndexed { index, mode ->
                val selected = mode == appMode
                ChoiceCard(
                    title = stringResource(mode.titleRes()),
                    selected = selected,
                    onClick = { if (!selected) onModeTapped(mode) },
                    modifier = Modifier.testTag(UiTags.settingsMode(index)),
                    description = stringResource(modeBody(mode)),
                    icon = vectorResource(mode.icon()),
                )
            }
        }
        Footnote(
            stringResource(Res.string.settings_mode_footnote),
            modifier = Modifier.padding(top = AppTheme.spacing.spacing12),
        )
    }
}

private fun modeBody(mode: AppMode) = when (mode) {
    AppMode.REMOTE -> Res.string.mode_remote_body
    AppMode.STANDALONE -> Res.string.mode_standalone_body
    AppMode.CALENDAR -> Res.string.mode_calendar_body
}

/**
 * Standalone's one address: where songs and Bibles are copied from, never a
 * server it presents through.
 */
@Composable
private fun ComputerSection(appSettings: AppSettings) {
    val colors = LocalAppColors.current
    val tint = colors.greekAccent
    val shape = AppTheme.shapes.radius16
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(tint.copy(alpha = 0.08f))
            .border(1.dp, tint.copy(alpha = 0.25f), shape)
            .padding(horizontal = AppTheme.spacing.spacing20, vertical = AppTheme.spacing.spacing16),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
    ) {
        Icon(
            vectorResource(IconsRes.drawable.ic_info_outlined),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
        Text(
            stringResource(Res.string.settings_computer_explain),
            color = colors.secondary,
            style = AppTheme.typography.bodyMedium,
            modifier = Modifier.testTag(UiTags.SETTINGS_COMPUTER_SECTION),
        )
    }
    Column {
        GroupLabel(stringResource(Res.string.settings_copy_from))
        LookCard(padding = PaddingValues(AppTheme.spacing.spacing20)) {
            DesktopAddressFields(settings = appSettings, showHint = false)
        }
    }
}

@Composable
private fun DiagnosticsSection(
    status: StatusUiState?,
    address: String,
    telemetryEnabled: Boolean,
    onTelemetry: (Boolean) -> Unit,
    onOpenServer: () -> Unit,
    appVersion: String,
    isDebugBuild: Boolean,
) {
    val colors = LocalAppColors.current
    if (status != null) {
        Column {
            GroupLabel(stringResource(Res.string.settings_server_section))
            LookCard {
                val summary = connectionSummary(status)
                val tone = colors.toneColor(summary.tone)
                Row(
                    modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpenServer)
                        .padding(vertical = AppTheme.spacing.spacing16),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10),
                    ) {
                        StatusDot(tone)
                        Text(
                            stringResource(Res.string.settings_connection_status_label),
                            color = colors.secondary,
                            style = AppTheme.typography.labelLargeMedium,
                        )
                    }
                    Text(
                        stringResource(summary.label),
                        color = tone,
                        style = AppTheme.typography.labelLarge,
                        modifier = Modifier.testTag(UiTags.SETTINGS_CONNECTION),
                    )
                }
                HorizontalDivider()
                KeyValueRow(stringResource(Res.string.settings_status_address_label), address)
                val serverVersion = (status as? StatusUiState.Success)?.status?.appVersion
                if (serverVersion != null) {
                    HorizontalDivider()
                    KeyValueRow(stringResource(Res.string.settings_server_version), serverVersion)
                }
            }
        }
    }
    Column {
        GroupLabel(stringResource(Res.string.settings_privacy_section))
        // The row brings its own side padding; the card's would indent it past the cards around it.
        LookCard(padding = PaddingValues(vertical = AppTheme.spacing.spacing04)) {
            ToggleRow(
                label = stringResource(Res.string.settings_telemetry_label),
                checked = telemetryEnabled,
                onCheckedChange = onTelemetry,
                modifier = Modifier.testTag(UiTags.SETTINGS_TELEMETRY),
                description = stringResource(Res.string.settings_telemetry_description),
            )
        }
    }
    if (isDebugBuild) DeveloperTools(appVersion)
}

@Composable
private fun DeveloperTools(appVersion: String) {
    val colors = LocalAppColors.current
    var testErrorSent by remember { mutableStateOf(false) }
    Column {
        GroupLabel(stringResource(Res.string.settings_developer_section))
        LookCard {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = AppTheme.spacing.spacing16),
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing16),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(Res.string.settings_test_error_title),
                        color = colors.text,
                        style = AppTheme.typography.labelLarge,
                    )
                    Text(
                        stringResource(Res.string.settings_test_error_body),
                        color = colors.muted,
                        style = AppTheme.typography.caption,
                        modifier = Modifier.padding(top = AppTheme.spacing.spacing04),
                    )
                    if (testErrorSent) {
                        Text(
                            stringResource(Res.string.settings_test_error_sent),
                            color = colors.accent,
                            style = AppTheme.typography.caption,
                            modifier = Modifier.padding(
                                top = AppTheme.spacing.spacing06,
                            ).testTag(UiTags.SETTINGS_TEST_ERROR_SENT),
                        )
                    }
                }
                StandardButton(
                    text = stringResource(Res.string.settings_test_error_send),
                    onClick = {
                        CrashReporting.recordException(
                            RuntimeException("Test error — ChurchPresenter Mobile v$appVersion"),
                        )
                        testErrorSent = true
                    },
                    modifier = Modifier.testTag(UiTags.SETTINGS_TEST_ERROR),
                    hierarchy = ButtonHierarchy.Secondary,
                    intent = ButtonIntent.Neutral,
                )
            }
        }
    }
}

@Composable
private fun AboutSection(status: StatusUiState?, appVersion: String, onContact: () -> Unit) {
    val colors = LocalAppColors.current
    val shape = AppTheme.shapes.radius24
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .background(Brush.radialGradient(listOf(colors.accent.copy(alpha = 0.14f), Color.Transparent)))
            .border(1.dp, colors.border, shape)
            .padding(
                start = AppTheme.spacing.spacing20,
                end = AppTheme.spacing.spacing20,
                top = AppTheme.spacing.spacing28,
                bottom = AppTheme.spacing.spacing28,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LogoTile(size = 72.dp, radius = AppTheme.radius.radius24, crossHeight = 42.dp)
        Text(
            stringResource(Res.string.app_title),
            color = colors.text,
            style = AppTheme.typography.displaySmall,
            modifier = Modifier.padding(top = AppTheme.spacing.spacing16),
        )
        Row(
            modifier = Modifier.padding(top = AppTheme.spacing.spacing10),
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10),
        ) {
            Tagline("WORSHIP", colors.taglineWorship)
            Tagline("·", colors.muted)
            Tagline("PRESENT", colors.taglinePresent)
            Tagline("·", colors.muted)
            Tagline("CONNECT", colors.taglineConnect)
        }
    }
    LookCard {
        KeyValueRow(stringResource(Res.string.settings_app_version), appVersion)
        val serverVersion = (status as? StatusUiState.Success)?.status?.appVersion
        if (serverVersion != null) {
            HorizontalDivider()
            KeyValueRow(stringResource(Res.string.settings_server_version), serverVersion)
        }
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing16),
    ) {
        StandardButton(
            text = stringResource(Res.string.contact_us_title),
            onClick = onContact,
            modifier = Modifier.testTag(UiTags.SETTINGS_CONTACT),
            hierarchy = ButtonHierarchy.Secondary,
            intent = ButtonIntent.Neutral,
            icon = vectorResource(IconsRes.drawable.ic_mail_outline),
        )
        Text(
            stringResource(Res.string.settings_about_copyright),
            color = colors.muted,
            style = AppTheme.typography.caption,
        )
    }
}

@Composable
private fun Tagline(text: String, color: Color) {
    Text(text, color = color, style = AppTheme.typography.overline)
}
