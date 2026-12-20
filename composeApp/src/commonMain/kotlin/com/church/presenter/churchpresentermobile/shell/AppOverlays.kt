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
import com.church.presenter.churchpresentermobile.util.appVersion
import com.church.presenter.churchpresentermobile.util.isDebugBuild

/** What can cover the whole window, in the order it is drawn. */
@Composable
internal fun AppOverlays(scope: ShellScope, setup: SetupState) {
    val navigation = scope.navigation
    if (scope.canvasOpen) CanvasOverlay(scope)
    if (navigation.showsSettings) SettingsOverlay(scope, setup)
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

@Composable
private fun CanvasOverlay(scope: ShellScope) {
    val app = scope.dependencies
    val photoBaseUrl by app.presentation.photos.baseUrl.collectAsState()
    val desktopConnected by app.desktop.connected.collectAsState()
    CanvasScreen(
        onBack = { scope.navigation.moreDestination = null },
        projector = app.presentation.canvas,
        // Go Live needs somewhere to go.
        canProject = when (scope.mode) {
            AppMode.STANDALONE -> photoBaseUrl != null
            AppMode.REMOTE -> desktopConnected
            AppMode.CALENDAR -> false
        },
        store = app.stores.canvas,
        pictures = app.stores.canvasPictures,
    )
}

@Composable
private fun SettingsOverlay(scope: ShellScope, setup: SetupState) {
    val settings = scope.dependencies.settings
    val presentation = scope.dependencies.presentation
    val navigation = scope.navigation
    SettingsScreen(
        appSettings = settings,
        appVersion = appVersion,
        isDebugBuild = isDebugBuild,
        initialSection = navigation.settingsSection,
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
        onContact = {
            navigation.closeSettings()
            if (contactOpensOverlay(scope.tabs)) {
                navigation.showsContact = true
            } else {
                navigation.openTool(MoreDestination.CONTACT)
            }
        },
        onThemeChange = { scope.shell.themeMode = it },
        onDismiss = {
            settings.isSetupComplete = true
            navigation.closeSettings()
        },
        onSaved = {
            scope.shell.themeMode = settings.themeMode
            scope.shell.settingsSaved()
            // The first save ever leads on to connecting, if that has not been done.
            if (!settings.isConnectSetupDone) {
                navigation.closeSettings()
                setup.askToConnect()
            }
        },
        twoPane = scope.window.twoPane,
    )
}
