package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.church.presenter.churchpresentermobile.DeepLinkHandler
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.dialog.AlertDialog
import com.church.presenter.churchpresentermobile.composables.dialog.FullScreenDialog
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.surface.HorizontalDivider
import com.church.presenter.churchpresentermobile.composables.surface.VerticalDivider
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_arrow_left
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppModeHolder
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.supportsStandalone
import com.church.presenter.churchpresentermobile.storeReviewUrl
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.cd_back
import com.church.presenter.churchpresentermobile.strings.mode_switch_cancel
import com.church.presenter.churchpresentermobile.strings.mode_switch_confirm_action
import com.church.presenter.churchpresentermobile.strings.mode_switch_confirm_body
import com.church.presenter.churchpresentermobile.strings.mode_switch_confirm_title
import com.church.presenter.churchpresentermobile.strings.mode_switch_to_calendar_body
import com.church.presenter.churchpresentermobile.strings.mode_switch_to_calendar_title
import com.church.presenter.churchpresentermobile.strings.mode_switch_to_remote_body
import com.church.presenter.churchpresentermobile.strings.mode_switch_to_remote_title
import com.church.presenter.churchpresentermobile.strings.settings_done
import com.church.presenter.churchpresentermobile.strings.settings_host_empty
import com.church.presenter.churchpresentermobile.strings.settings_invalid_host
import com.church.presenter.churchpresentermobile.strings.settings_invalid_port
import com.church.presenter.churchpresentermobile.strings.settings_save
import com.church.presenter.churchpresentermobile.strings.settings_title
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import com.church.presenter.churchpresentermobile.util.Analytics
import com.church.presenter.churchpresentermobile.util.AnalyticsScreen
import com.church.presenter.churchpresentermobile.viewmodel.SettingsViewModel
import com.church.presenter.churchpresentermobile.viewmodel.StatusUiState
import com.church.presenter.churchpresentermobile.viewmodel.StatusViewModel
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

// ─────────────────────────────────────────────────────────────────────────────
// Settings screen
// ─────────────────────────────────────────────────────────────────────────────

/**
 * The settings sheet.
 *
 * @param twoPane The tablet arrangement, see [usesTwoPaneLayout]: the section
 *   list down the left, the same form beside it with the server fields paired
 *   up. On a phone the form fills the sheet and the list is not drawn.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    appSettings: AppSettings,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
    /** Opens the contact form. Settings is where people look for a way to reach support. */
    onContact: () -> Unit,
    /** This app's version, which only its own build knows. */
    appVersion: String,
    /** Adds the developer tools to Diagnostics. */
    isDebugBuild: Boolean = false,
    /**
     * Supplied by tests only, matching the seam [SongsScreen] and [BibleScreen]
     * already use. The app leaves both null and gets its own instances; a test
     * cannot, because this screen is a `Dialog` with no ViewModelStoreOwner of
     * its own to scope them to.
     */
    providedViewModel: SettingsViewModel? = null,
    providedStatusViewModel: StatusViewModel? = null,
    twoPane: Boolean = false,
    /**
     * The section to open with, or null for the usual start: a tablet opens on
     * the first section, a phone on the menu. The live bar's screens dot opens
     * on Display; a test uses it to photograph one page without tapping through.
     */
    initialSection: SettingsSection? = null,
    /**
     * Settings → Display, built by the shell: it owns the engine and the screens
     * that page drives, which this dialog has no business constructing.
     */
    displayPage: @Composable () -> Unit = {},
    /** The theme picked on Appearance, applied at once rather than on Save. */
    onThemeChange: (ThemeMode) -> Unit = {},
    /** The store page "Rate the app" opens; null, where there is no store, leaves the row out. */
    rateUrl: String? = storeReviewUrl,
    /** The page "Join the beta" opens; null, where it is not offered, leaves the row out. */
    betaUrl: String? = betaPageUrl(),
) {
    val viewModel: SettingsViewModel = providedViewModel
        ?: viewModel { SettingsViewModel(appSettings) }
    val host by viewModel.host.collectAsState()
    val port by viewModel.port.collectAsState()
    val apiKey by viewModel.apiKey.collectAsState()
    val displayName by viewModel.displayName.collectAsState()
    val customDeviceName by viewModel.customDeviceName.collectAsState()
    val hostError by viewModel.hostError.collectAsState()
    val portError by viewModel.portError.collectAsState()
    val activeUrl by viewModel.activeUrl.collectAsState()
    val draftBaseUrl by viewModel.draftBaseUrl.collectAsState()
    val urlChanged by viewModel.urlChanged.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val telemetryEnabled by viewModel.telemetryEnabled.collectAsState()

    // Mode the user has tapped but not yet confirmed. Switching mode redirects
    // where everything projects, so it asks first.
    var pendingMode by remember { mutableStateOf<AppMode?>(null) }

    // Inline server-status check
    val statusViewModel: StatusViewModel = providedStatusViewModel
        ?: viewModel(key = "settings_status") { StatusViewModel(appSettings) }

    ReloadOnDeepLink(onApplied = viewModel::reloadFromStorage)

    val emptyHostError = stringResource(Res.string.settings_host_empty)
    val invalidPortError = stringResource(Res.string.settings_invalid_port)
    val invalidHostError = stringResource(Res.string.settings_invalid_host)

    val appMode by AppModeHolder.mode.collectAsState()
    PendingModeSwitch(pendingMode, appSettings, onDone = { pendingMode = null })

    val dismiss = {
        viewModel.cancel()
        onDismiss()
    }
    val save = {
        viewModel.save(
            // The status shown beside the form describes the address it was checked against;
            // after a new one is saved, "Connected" would be a claim about the old server.
            onSuccess = {
                statusViewModel.recheck()
                onSaved()
                onDismiss()
            },
            emptyHostError = emptyHostError,
            invalidPortError = invalidPortError,
            invalidHostError = invalidHostError,
        )
    }
    // The desktop connection, for the menu's foot and the Diagnostics page.
    // Standalone has no desktop, so it shows nothing rather than "unreachable".
    val hasDesktop = appMode == AppMode.REMOTE
    val statusState by statusViewModel.uiState.collectAsState()
    val page: @Composable (SettingsSection, () -> Unit) -> Unit = { section, openServer ->
        SettingsPage(
            section = section,
            appSettings = appSettings,
            appMode = appMode,
            activeUrl = activeUrl,
            draft = ServerDraft(host, port, apiKey, customDeviceName, displayName, hostError, portError),
            edits = ServerDraftEdits(
                onHost = viewModel::setHost,
                onPort = viewModel::setPort,
                onApiKey = viewModel::setApiKey,
                onCustomDeviceName = viewModel::setCustomDeviceName,
                onDisplayName = viewModel::setDisplayName,
                onReset = viewModel::resetToDefaults,
            ),
            draftUrl = draftBaseUrl.takeIf { urlChanged },
            themeMode = themeMode,
            telemetryEnabled = telemetryEnabled,
            status = statusState.takeIf { hasDesktop },
            onModeTapped = { pendingMode = it },
            onThemeMode = { mode ->
                viewModel.setThemeMode(mode)
                appSettings.themeMode = mode
                onThemeChange(mode)
            },
            onTelemetry = viewModel::setTelemetryEnabled,
            // What the fields say, not what was saved: a wrong address typed in must not still read "Connected".
            onCheckStatus = {
                if (host.isBlank()) {
                    statusViewModel.recheck()
                } else {
                    statusViewModel.recheckAt(draftBaseUrl, apiKey.trim())
                }
            },
            onContact = onContact,
            twoPane = twoPane,
            appVersion = appVersion,
            isDebugBuild = isDebugBuild,
            displayPage = displayPage,
            onOpenServer = openServer,
        )
    }
    SettingsSheet(
        sections = settingsSectionsIn(appMode),
        status = statusState.takeIf { hasDesktop },
        address = ServerDraft(host, port, apiKey, customDeviceName, displayName).address(saved = appSettings),
        appMode = appMode,
        twoPane = twoPane,
        initialSection = initialSection,
        onDismiss = dismiss,
        onSave = save,
        links = menuLinksTo(onContact, rateUrl, betaUrl),
        page = page,
    )
}

/** The sections Settings offers in [appMode]; only remote has a desktop to show the status of. */
private fun settingsSectionsIn(appMode: AppMode): List<SettingsSection> = settingsSections(
    hasDesktop = appMode == AppMode.REMOTE,
    supportsStandalone = supportsStandalone,
    canLeaveMode = appMode != AppMode.REMOTE,
    usesComputer = appMode != AppMode.CALENDAR,
    hasDisplay = appMode == AppMode.STANDALONE,
)

/**
 * Directly observes the global deep-link counter and calls [onApplied] each time a link is applied.
 * This fires reliably even when the dialog is open — no token-passing required.
 */
@Composable
private fun ReloadOnDeepLink(onApplied: () -> Unit) {
    val deepLinkCount by DeepLinkHandler.appliedCount.collectAsState()
    LaunchedEffect(deepLinkCount) { if (deepLinkCount > 0) onApplied() }
}

/** Asks before switching to [target], the mode tapped but not yet confirmed; [onDone] forgets it either way. */
@Composable
private fun PendingModeSwitch(target: AppMode?, appSettings: AppSettings, onDone: () -> Unit) {
    if (target == null) return
    ModeSwitchDialog(
        target = target,
        onConfirm = {
            AppModeHolder.set(appSettings, target)
            onDone()
        },
        onDismiss = onDone,
    )
}

/**
 * The full-screen dialog around the pages: the menu, and the page itself.
 *
 * On a tablet the menu sits beside the page and the pane on the right shows
 * the section chosen there. On a phone the menu *is* the sheet: tapping a
 * section pushes that section's page, under a header that names it and leads
 * back. Save acts on the whole draft, so it is on every page that edits it.
 *
 * @param status The desktop connection, or null in a mode that has no desktop.
 * @param links The menu's rows that lead out of Settings, see [menuLinks].
 * @param page The page for one section, given the way to open the Server page.
 */
@Composable
internal fun SettingsSheet(
    sections: List<SettingsSection>,
    status: StatusUiState?,
    address: String,
    appMode: AppMode,
    twoPane: Boolean,
    initialSection: SettingsSection?,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    links: List<MenuLink> = emptyList(),
    page: @Composable (SettingsSection, () -> Unit) -> Unit,
) {
    val colors = LocalAppColors.current
    // The tablet always has a section open; the phone starts on the menu.
    // Keyed on the sections so a mode switch, which swaps Server for Computer,
    // cannot leave a section selected that the menu no longer offers.
    var selected by remember(sections, twoPane) {
        mutableStateOf(initialSection?.takeIf { it in sections } ?: if (twoPane) sections.first() else null)
    }
    val open = selected
    // The sheet's pages are its own, so it reports them itself: App reports
    // nothing while Settings is open (see currentScreenName).
    LaunchedEffect(open) {
        Analytics.logScreenView(AnalyticsScreen.settingsSection(open?.analyticsName))
    }
    val openServer = { if (SettingsSection.SERVER in sections) selected = SettingsSection.SERVER }
    FullScreenDialog(
        onDismissRequest = onDismiss,
        // On a phone's page, back belongs to the handler below, which returns to the menu.
        dismissOnBackPress = twoPane || open == null,
        dismissOnClickOutside = false,
    ) {
        // Inside the dialog, so it hears back before the dialog does.
        AppBackHandler(enabled = !twoPane && open != null) { selected = null }
        Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (twoPane && open != null) {
                    SettingsSectionList(
                        sections = sections,
                        current = open,
                        appMode = appMode,
                        onSelect = { selected = it },
                        onDone = onDismiss,
                        status = status,
                        address = address,
                        modifier = Modifier.width(SettingsSectionPaneWidth),
                        links = links,
                    )
                    VerticalDivider(fullHeight = true)
                }
                Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                    if (open != null) {
                        SettingsHeader(
                            title = stringResource(open.title),
                            action = {
                                HeaderAction(
                                    stringResource(Res.string.settings_save),
                                    onSave,
                                    Modifier.testTag(UiTags.SETTINGS_SAVE),
                                )
                            },
                            onBack = if (!twoPane) ({ selected = null }) else null,
                            twoPane = twoPane,
                        )
                        page(open, openServer)
                    } else {
                        SettingsHeader(
                            title = stringResource(Res.string.settings_title),
                            action = {
                                HeaderAction(
                                    stringResource(Res.string.settings_done),
                                    onDismiss,
                                    Modifier.testTag(UiTags.SETTINGS_CANCEL),
                                )
                            },
                            onBack = null,
                            twoPane = twoPane,
                        )
                        SettingsMenu(
                            sections = sections,
                            appMode = appMode,
                            onSelect = { selected = it },
                            status = status,
                            address = address,
                            modifier = Modifier.fillMaxSize(),
                            links = links,
                        )
                    }
                }
            }
        }
    }
}

/** Save or Done, looking like the Back link at the other end of the header and ending at the page's edge. */
@Composable
internal fun HeaderAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = LocalAppColors.current.accent,
        style = AppTheme.typography.bodyLargeSemiBold,
        maxLines = 1,
        modifier = modifier
            .clip(AppTheme.shapes.radius08)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = AppTheme.spacing.spacing06),
    )
}

/**
 * The top bar, fixed over what scrolls: on a phone the way back to the menu, the name and
 * [action] (Save on a page, Done on the menu); on a tablet the name on the left and [action] on the right.
 */
@Composable
private fun SettingsHeader(
    title: String,
    action: @Composable () -> Unit,
    onBack: (() -> Unit)?,
    twoPane: Boolean,
) {
    val colors = LocalAppColors.current
    if (twoPane) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().height(68.dp).padding(horizontal = AppTheme.spacing.spacing40),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    title,
                    color = colors.text,
                    style = AppTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                action()
            }
            HorizontalDivider()
        }
        return
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(52.dp)
            .padding(start = AppTheme.spacing.spacing16, end = AppTheme.spacing.spacing20),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(modifier = Modifier.width(96.dp)) {
            if (onBack != null) {
                Row(
                    modifier = Modifier
                        .clip(AppTheme.shapes.radius08)
                        .testTag(UiTags.SETTINGS_BACK)
                        .clickable(role = Role.Button, onClick = onBack)
                        .padding(vertical = AppTheme.spacing.spacing06),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = vectorResource(IconsRes.drawable.ic_keyboard_arrow_left),
                        contentDescription = stringResource(Res.string.cd_back),
                        tint = colors.accent,
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        stringResource(Res.string.settings_title),
                        color = colors.accent,
                        style = AppTheme.typography.bodyLargeSemiBold,
                    )
                }
            }
        }
        Text(
            text = title,
            color = colors.text,
            style = AppTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        Row(modifier = Modifier.width(96.dp), horizontalArrangement = Arrangement.End) { action() }
    }
}

/**
 * Confirms a mode switch before it takes effect.
 *
 * Switching mode redirects where every projection action goes, which is not
 * something to discover mid-service — so the dialog names the consequence
 * rather than asking a generic "are you sure?".
 */
@Composable
internal fun ModeSwitchDialog(
    target: AppMode,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        title = when (target) {
            AppMode.STANDALONE -> stringResource(Res.string.mode_switch_confirm_title)
            AppMode.REMOTE -> stringResource(Res.string.mode_switch_to_remote_title)
            AppMode.CALENDAR -> stringResource(Res.string.mode_switch_to_calendar_title)
        },
        onDismissRequest = onDismiss,
        confirm = {
            StandardButton(
                text = stringResource(Res.string.mode_switch_confirm_action),
                onClick = onConfirm,
                modifier = Modifier.testTag(UiTags.MODE_SWITCH_CONFIRM),
                hierarchy = ButtonHierarchy.Tertiary,
            )
        },
        text = when (target) {
            AppMode.STANDALONE -> stringResource(Res.string.mode_switch_confirm_body)
            AppMode.REMOTE -> stringResource(Res.string.mode_switch_to_remote_body)
            AppMode.CALENDAR -> stringResource(Res.string.mode_switch_to_calendar_body)
        },
        dismiss = {
            StandardButton(
                text = stringResource(Res.string.mode_switch_cancel),
                onClick = onDismiss,
                modifier = Modifier.testTag(UiTags.MODE_SWITCH_CANCEL),
                hierarchy = ButtonHierarchy.Tertiary,
                intent = ButtonIntent.Neutral,
            )
        },
    )
}
