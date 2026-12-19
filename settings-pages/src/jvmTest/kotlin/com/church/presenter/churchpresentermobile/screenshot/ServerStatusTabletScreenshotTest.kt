package com.church.presenter.churchpresentermobile.screenshot

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.ui.APP_VERSION
import com.church.presenter.churchpresentermobile.ui.NOT_CHURCH_PRESENTER
import com.church.presenter.churchpresentermobile.ui.ServerStatusDialog
import com.church.presenter.churchpresentermobile.ui.UiTags
import com.church.presenter.churchpresentermobile.ui.healthyDesktop
import com.church.presenter.churchpresentermobile.ui.restrictedDesktop
import com.church.presenter.churchpresentermobile.ui.statusVm
import kotlin.test.Test

/**
 * The status modal on a tablet, laid out across a 1366dp window rather than stacked.
 *
 * The same states [SettingsScreenshotTest] captures
 * at phone width. A tablet arrangement that lost a state would be a golden
 * nobody noticed missing, so each state the phone has is here too.
 */
@OptIn(ExperimentalTestApi::class)
class ServerStatusTabletScreenshotTest {

    private fun settings(host: String = "", apiKey: String = ""): AppSettings =
        AppSettings(InMemorySettingsStorage()).apply {
            if (host.isNotEmpty()) this.host = host
            if (apiKey.isNotEmpty()) this.apiKey = apiKey
        }

    // ── Check Server Status modal ────────────────────────────────────────

    @Test
    fun statusDialogHealthy() = tablet(
        "server-status-dialog-tablet__healthy",
        dialog = true,
        until = { drew(UiTags.STATUS_DIALOG_CONNECTED) },
    ) {
        statusDialog(body = healthyDesktop)
    }

    @Test
    fun statusDialogRestricted() = tablet(
        "server-status-dialog-tablet__restricted",
        dialog = true,
        until = { drew(UiTags.STATUS_DIALOG_WARNINGS) },
    ) {
        statusDialog(body = restrictedDesktop)
    }

    @Test
    fun statusDialogWrongServer() = tablet(
        "server-status-dialog-tablet__wrong-server",
        dialog = true,
        until = { drew(UiTags.STATUS_DIALOG_NOT_CHURCHPRESENTER) },
    ) {
        statusDialog(body = NOT_CHURCH_PRESENTER)
    }

    @Composable
    private fun statusDialog(body: String) {
        val appSettings = settings(host = "192.168.1.10")
        ServerStatusDialog(
            statusViewModel = statusVm(appSettings, body = body),
            onDismiss = {},
            appVersion = APP_VERSION,
            twoPane = true,
            address = appSettings.apiBaseUrl,
        )
    }

    // ── Frame ────────────────────────────────────────────────────────────

    private fun ComposeUiTest.drew(tag: String): Boolean =
        onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    /** A tablet-wide subject on a tablet-sized window, so the second pane is not clipped off. */
    private fun tablet(
        name: String,
        dialog: Boolean = false,
        until: (ComposeUiTest.() -> Boolean)? = null,
        content: @Composable () -> Unit,
    ) = screenshot(
        name = name,
        width = null,
        dialog = dialog,
        surface = TABLET_SURFACE,
        until = until,
        content = content,
    )
}
