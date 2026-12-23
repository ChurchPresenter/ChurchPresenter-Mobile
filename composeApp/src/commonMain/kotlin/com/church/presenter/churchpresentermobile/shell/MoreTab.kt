package com.church.presenter.churchpresentermobile.shell

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.church.presenter.churchpresentermobile.library.addPhoto
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.MoreDestination
import com.church.presenter.churchpresentermobile.network.BibleService
import com.church.presenter.churchpresentermobile.ui.AnnouncementsScreen
import com.church.presenter.churchpresentermobile.ui.DictionaryScreen
import com.church.presenter.churchpresentermobile.ui.MoreScreen
import com.church.presenter.churchpresentermobile.ui.MoreTwoPane
import com.church.presenter.churchpresentermobile.ui.QAAdminScreen
import com.church.presenter.churchpresentermobile.ui.WebScreen
import com.church.presenter.churchpresentermobile.ui.standalone.CcliReportScreen
import com.church.presenter.churchpresentermobile.ui.standalone.LocalPhotosScreen

/** More: the launcher, and the tool opened from it in its place or, on a tablet, beside it. */
@Composable
internal fun MoreTab(scope: ShellScope, pane: PaneActions) {
    val navigation = scope.navigation
    val destination = navigation.moreDestination
    val badges = scope.shell.newBadges
    val twoPane = scope.window.twoPane
    when {
        // Two panes of its own, so it takes the whole window rather than half of it.
        twoPane && destination == MoreDestination.CALENDAR -> MoreTool(destination, scope)
        // Drawn over everything by the shell instead.
        scope.canvasOpen -> Unit
        twoPane -> MoreTwoPane(
            mode = scope.mode,
            selected = destination,
            onSelect = { navigation.moreDestination = it },
            tool = { MoreTool(destination, scope) },
            onMenu = pane.onMenu,
            onSettings = pane.onSettings,
            modifier = Modifier.fillMaxSize(),
            newBadges = badges.showing,
            onBadgesShown = badges::shown,
        )
        destination == null -> MoreScreen(
            mode = scope.mode,
            onSelect = { navigation.moreDestination = it },
            modifier = Modifier.fillMaxSize(),
            tablet = scope.window.tablet,
            newBadges = badges.showing,
            onBadgesShown = badges::shown,
        )
        else -> MoreTool(destination, scope)
    }
}

@Composable
private fun MoreTool(destination: MoreDestination?, scope: ShellScope) {
    val app = scope.dependencies
    val navigation = scope.navigation
    val pending = navigation.pending
    val router = app.presentation.router
    val modifier = Modifier.fillMaxSize()
    when (destination) {
        MoreDestination.CALENDAR -> PlanningCalendar(
            scope,
            onBack = { navigation.moreDestination = null },
            // Filling a tablet's window, it carries the gear the launcher's header would have.
            onSettings = if (scope.window.twoPane) ({ navigation.openSettings() }) else null,
        )
        // Standalone has no desktop folders to browse, so Photos means this device's own.
        MoreDestination.PICTURES if scope.mode == AppMode.STANDALONE -> LocalPhotosScreen(
            library = app.presentation.photos,
            presenter = app.presentation.engine,
            onAddToSchedule = { app.stores.serviceOrder.addPhoto(it.id, it.fileName) },
            openPhotoId = pending.localPhotoId,
            onPhotoOpened = { pending.localPhotoId = null },
            modifier = modifier,
        )
        MoreDestination.PICTURES -> scope.screens.pictures()
        MoreDestination.QA -> QAAdminScreen(
            appSettings = app.settings,
            eventService = app.desktop,
            settingsSaveToken = scope.shell.settingsSaveToken,
            modifier = modifier,
        )
        MoreDestination.DICTIONARY -> DictionaryScreen(
            appSettings = app.settings,
            eventService = router,
            bibleServiceFactory = { BibleService(it, router) },
            settingsSaveToken = scope.shell.settingsSaveToken,
            pendingQuery = pending.dictionaryQuery,
            onPendingQueryTaken = { pending.dictionaryQuery = null },
            modifier = modifier,
        )
        MoreDestination.ANNOUNCEMENTS -> AnnouncementsScreen(
            appSettings = app.settings,
            eventService = router,
            modifier = modifier,
            pendingItem = pending.announcement,
            onPendingItemTaken = { pending.announcement = null },
        )
        // Standalone only: what this device itself has projected.
        MoreDestination.REPORT -> CcliReportScreen(repository = app.stores.playLog, modifier = modifier)
        MoreDestination.WEB -> WebScreen(
            appSettings = app.settings,
            eventService = router,
            modifier = modifier,
            pendingUrl = pending.webUrl,
            onPendingUrlTaken = { pending.webUrl = null },
        )
        MoreDestination.CANVAS, null -> Unit
    }
}
