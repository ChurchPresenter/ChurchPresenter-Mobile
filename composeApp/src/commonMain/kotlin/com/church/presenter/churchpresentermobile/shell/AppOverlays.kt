package com.church.presenter.churchpresentermobile.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.church.presenter.churchpresentermobile.contactOpensOverlay
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppTab
import com.church.presenter.churchpresentermobile.model.MoreDestination
import com.church.presenter.churchpresentermobile.ui.ContactOverlay
import com.church.presenter.churchpresentermobile.ui.SettingsScreen
import com.church.presenter.churchpresentermobile.ui.SetupState
import com.church.presenter.churchpresentermobile.ui.bibles.BiblesScreen
import com.church.presenter.churchpresentermobile.ui.canvas.CanvasScreen
import com.church.presenter.churchpresentermobile.ui.standalone.DisplaySettingsPage
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import com.church.presenter.churchpresentermobile.util.appVersion
import com.church.presenter.churchpresentermobile.util.isDebugBuild

/** What can cover the whole window, in the order it is drawn. */
@Composable
internal fun AppOverlays(scope: ShellScope, setup: SetupState) {
    val navigation = scope.navigation
    if (scope.canvasOpen) CanvasOverlay(scope)
    if (navigation.showsSettings) SettingsOverlay(scope, SettingsActions(scope, setup))
    navigation.biblesPage?.let { page ->
        val stores = scope.dependencies.stores
        BiblesScreen(
            page = page,
            twoPane = scope.window.twoPane,
            repository = stores.bibles,
            downloads = stores.bibleDownloads,
            catalog = stores.bibleWebCatalog,
            onClose = { navigation.biblesPage = null },
            onOpenedBible = {
                navigation.biblesPage = null
                navigation.goTo(AppTab.BIBLE)
            },
        )
    }
    if (navigation.showsContact) ContactOverlay(appVersion, onClose = { navigation.showsContact = false })
}

/** Go Live needs somewhere to go: this device's own page, or the desktop. */
internal fun canvasCanGoLive(mode: AppMode, servesPhotos: Boolean, desktopConnected: Boolean): Boolean = when (mode) {
    AppMode.STANDALONE -> servesPhotos
    AppMode.REMOTE -> desktopConnected
    AppMode.CALENDAR -> false
}

@Composable
private fun CanvasOverlay(scope: ShellScope) {
    val app = scope.dependencies
    val photoBaseUrl by app.presentation.photos.baseUrl.collectAsState()
    val desktopConnected by app.desktop.connected.collectAsState()
    CanvasScreen(
        onBack = scope.closeTool,
        projector = app.presentation.canvas,
        canProject = canvasCanGoLive(scope.mode, servesPhotos = photoBaseUrl != null, desktopConnected),
        store = app.stores.canvas,
        pictures = app.stores.canvasPictures,
    )
}

/** What Settings leads to when the operator leaves it, one way or another. */
internal class SettingsActions(scope: ShellScope, setup: SetupState) {
    private val settings = scope.dependencies.settings
    private val navigation = scope.navigation
    private val shell = scope.shell

    val contact: () -> Unit = {
        navigation.closeSettings()
        if (contactOpensOverlay(scope.tabs)) {
            navigation.showsContact = true
        } else {
            navigation.openTool(MoreDestination.CONTACT)
        }
    }

    val themePicked: (ThemeMode) -> Unit = { shell.themeMode = it }

    val dismiss: () -> Unit = {
        settings.isSetupComplete = true
        navigation.closeSettings()
    }

    val saved: () -> Unit = {
        shell.themeMode = settings.themeMode
        shell.settingsSaved()
        // The first save ever leads on to connecting, if that has not been done.
        if (!settings.isConnectSetupDone) {
            navigation.closeSettings()
            setup.askToConnect()
        }
    }
}

@Composable
private fun SettingsOverlay(scope: ShellScope, actions: SettingsActions) {
    val settings = scope.dependencies.settings
    val presentation = scope.dependencies.presentation
    SettingsScreen(
        appSettings = settings,
        appVersion = appVersion,
        isDebugBuild = isDebugBuild,
        initialSection = scope.navigation.settingsSection,
        displayPage = {
            DisplaySettingsPage(
                engine = presentation.engine,
                registry = presentation.outputs,
                settings = settings,
                // The Photos screen's library, so a photo added there can be the backdrop here.
                photos = presentation.photos,
                videos = presentation.videos,
            )
        },
        onContact = actions.contact,
        onThemeChange = actions.themePicked,
        onDismiss = actions.dismiss,
        onSaved = actions.saved,
        twoPane = scope.window.twoPane,
    )
}
