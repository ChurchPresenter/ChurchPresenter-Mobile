package com.church.presenter.churchpresentermobile.screenshot

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.ui.APP_VERSION
import com.church.presenter.churchpresentermobile.ui.ServerDraft
import com.church.presenter.churchpresentermobile.ui.ServerDraftEdits
import com.church.presenter.churchpresentermobile.ui.SettingsPage
import com.church.presenter.churchpresentermobile.ui.SettingsSection
import com.church.presenter.churchpresentermobile.ui.SettingsSheet
import com.church.presenter.churchpresentermobile.ui.menuLinks
import com.church.presenter.churchpresentermobile.ui.settingsSections
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode

internal fun shotSettings(): AppSettings = AppSettings(InMemorySettingsStorage()).apply {
    host = "192.168.1.10"
    apiKey = "abc123"
    customDeviceName = "Worship iPhone"
}

/**
 * The settings sheet as a phone or tablet shows it in [mode], open on [page]
 * (null for the menu), with the desktop answering [desktop].
 *
 * Built from the sheet and its pages rather than through `SettingsScreen`, because the JVM
 * cannot leave remote mode and this target has no Mode section — both of which every phone
 * and tablet has.
 */
@Composable
internal fun SettingsShot(
    mode: AppMode,
    page: SettingsSection?,
    twoPane: Boolean,
    desktop: Desktop = if (mode == AppMode.REMOTE) Desktop.CONNECTED else Desktop.NONE,
    theme: ThemeMode = ThemeMode.SYSTEM,
) {
    val settings = remember { shotSettings() }
    val status = desktop.state.takeIf { mode == AppMode.REMOTE }
    val sections = settingsSections(
        hasDesktop = mode == AppMode.REMOTE,
        supportsStandalone = true,
        canLeaveMode = mode != AppMode.REMOTE,
        usesComputer = mode != AppMode.CALENDAR,
        hasDisplay = mode == AppMode.STANDALONE,
    )
    SettingsSheet(
        sections = sections,
        status = status,
        address = "${settings.host}:${settings.port}",
        appMode = mode,
        twoPane = twoPane,
        initialSection = page,
        links = menuLinks(onContact = {}, onRate = {}, onBeta = {}),
        onDismiss = {},
        onSave = {},
        page = { section, openServer ->
            SettingsPage(
                section = section,
                appSettings = settings,
                appMode = mode,
                activeUrl = settings.apiBaseUrl,
                draft = ServerDraft(
                    host = settings.host,
                    port = settings.port.toString(),
                    apiKey = settings.apiKey,
                    customDeviceName = settings.customDeviceName,
                    displayName = "",
                ),
                edits = ServerDraftEdits({}, {}, {}, {}, {}, {}),
                draftUrl = null,
                themeMode = theme,
                telemetryEnabled = true,
                status = status,
                onModeTapped = {},
                onThemeMode = {},
                onTelemetry = {},
                onCheckStatus = {},
                onContact = {},
                twoPane = twoPane,
                appVersion = APP_VERSION,
                isDebugBuild = true,
                onOpenServer = openServer,
            )
        },
    )
}
