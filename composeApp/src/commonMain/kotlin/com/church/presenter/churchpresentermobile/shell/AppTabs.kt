package com.church.presenter.churchpresentermobile.shell

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.church.presenter.churchpresentermobile.getPlatform
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppTab
import com.church.presenter.churchpresentermobile.present.SinkStatus
import com.church.presenter.churchpresentermobile.present.sink.CAST_SINK_ID
import com.church.presenter.churchpresentermobile.present.sink.EXTERNAL_DISPLAY_SINK_ID
import com.church.presenter.churchpresentermobile.ui.DesktopAddressFields
import com.church.presenter.churchpresentermobile.ui.QrScanButton
import com.church.presenter.churchpresentermobile.ui.calendar.CalendarScreen
import com.church.presenter.churchpresentermobile.ui.library.AnnouncementEditorScreen
import com.church.presenter.churchpresentermobile.ui.library.LibraryScreen
import com.church.presenter.churchpresentermobile.ui.library.LibraryTwoPane
import com.church.presenter.churchpresentermobile.ui.library.SongEditorScreen
import com.church.presenter.churchpresentermobile.ui.standalone.LocalMediaScreen
import com.church.presenter.churchpresentermobile.ui.standalone.LocalNoticesScreen
import com.church.presenter.churchpresentermobile.ui.standalone.StandaloneOutputScreen

/** One tab's screen. The phone's pager and the tablet's single pane both draw it from here. */
@Composable
internal fun TabScreen(tab: AppTab, scope: ShellScope, pane: PaneActions) {
    when (tab) {
        AppTab.SONGS -> scope.screens.songs(pane)
        AppTab.BIBLE -> scope.screens.bible(pane)
        // Standalone plays videos stored on this phone; remote drives the desktop's player.
        AppTab.MEDIA if scope.mode == AppMode.STANDALONE -> LocalMediaTab(scope, pane)
        AppTab.MEDIA -> scope.screens.media(pane)
        AppTab.PRESENTATION -> scope.screens.presentations()
        // A notice written in the Library, put on this device's own outputs.
        AppTab.ANNOUNCEMENTS -> NoticesTab(scope)
        // Calendar mode's whole app. It has the gear instead of a back arrow, because there is
        // nothing behind it to go back to.
        AppTab.CALENDAR -> PlanningCalendar(scope, onBack = null, onSettings = scope.openSettings)
        AppTab.MORE -> MoreTab(scope, pane)
        AppTab.LIBRARY -> LibraryTab(scope, pane)
    }
}

@Composable
private fun LocalMediaTab(scope: ShellScope, pane: PaneActions) {
    val presentation = scope.dependencies.presentation
    val outputs by presentation.outputs.statuses.collectAsState()
    val pending = scope.navigation.pending
    LocalMediaScreen(
        library = presentation.videos,
        transport = presentation.videoTransport,
        engine = presentation.engine,
        openVideoId = pending.localVideoId,
        onVideoOpened = { pending.localVideoId = null },
        onAddToSchedule = scope.dependencies.stores.serviceOrder::add,
        phoneSoundAvailable = !soundIsOnTheDisplay(getPlatform().os, outputs),
        casting = outputs.any { it.id == CAST_SINK_ID && it.isAttached },
        twoPane = scope.window.twoPane,
        onMenu = pane.onMenu,
        onSettings = pane.onSettings,
        modifier = Modifier.fillMaxSize(),
    )
}

/** Whether a video is heard from the screen rather than this phone: iOS moves the sound there with the picture. */
internal fun soundIsOnTheDisplay(os: String, outputs: List<SinkStatus>): Boolean =
    os == "ios" && outputs.any { it.id == EXTERNAL_DISPLAY_SINK_ID && it.isAttached }

@Composable
private fun NoticesTab(scope: ShellScope) {
    val presentation = scope.dependencies.presentation
    val outputs by presentation.outputs.statuses.collectAsState()
    LocalNoticesScreen(
        repository = scope.dependencies.stores.library,
        presenter = presentation.engine,
        hasOutput = outputs.any { it.isAttached },
        onAddToSchedule = scope.dependencies.stores.serviceOrder::add,
        modifier = Modifier.fillMaxSize(),
    )
}

/**
 * The calendar, in its own tab or behind More.
 *
 * It works in every mode: the plan lives on this device, and the picker reads songs and verses from
 * wherever the catalogs currently do.
 */
@Composable
internal fun PlanningCalendar(scope: ShellScope, onBack: (() -> Unit)?, onSettings: (() -> Unit)?) {
    val app = scope.dependencies
    CalendarScreen(
        repository = app.stores.calendar,
        catalogStore = app.stores.songbooks,
        songCatalog = app.songCatalog,
        bibleCatalog = app.bibleCatalog,
        settings = app.settings,
        twoPane = scope.window.twoPane,
        tablet = scope.window.tablet,
        scanButton = { onScanned, modifier -> QrScanButton(onScanned, modifier) },
        onBack = onBack,
        onSettings = onSettings,
        modifier = Modifier.fillMaxSize(),
    )
}

/** The Library's list, with whichever editor is open in place of it or, on a tablet, beside it. */
@Composable
private fun LibraryTab(scope: ShellScope, pane: PaneActions) {
    val navigation = scope.navigation
    val library = scope.dependencies.stores.library
    val song = navigation.songEditor
    val notice = navigation.announcementEditor
    val editor: (@Composable () -> Unit)? = when {
        song != null -> {
            {
                SongEditorScreen(
                    repository = library,
                    songId = song.id,
                    onClose = { navigation.songEditor = null },
                    output = { StandaloneOutputScreen(it) },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        notice != null -> {
            {
                AnnouncementEditorScreen(
                    repository = library,
                    announcementId = notice.id,
                    onClose = { navigation.announcementEditor = null },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        else -> null
    }
    val list: @Composable () -> Unit = {
        val app = scope.dependencies
        LibraryScreen(
            repository = library,
            bibles = app.stores.bibles,
            settings = app.settings,
            sender = app.presentation.router,
            onEditSong = { id -> navigation.songEditor = EditorTarget(id) },
            onEditAnnouncement = { id -> navigation.announcementEditor = EditorTarget(id) },
            addressForm = { DesktopAddressFields(settings = app.settings) },
            modifier = Modifier.fillMaxSize(),
        )
    }
    if (scope.window.twoPane) {
        LibraryTwoPane(
            list = list,
            editor = editor,
            onMenu = pane.onMenu,
            onSettings = pane.onSettings,
            modifier = Modifier.fillMaxSize(),
        )
    } else {
        (editor ?: list)()
    }
}
