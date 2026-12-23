package com.church.presenter.churchpresentermobile.shell

import androidx.compose.material3.DrawerState
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import com.church.presenter.churchpresentermobile.ScheduleDestination
import com.church.presenter.churchpresentermobile.destinationFor
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.LocalAnnouncement
import com.church.presenter.churchpresentermobile.model.LocalSetlistEntry
import com.church.presenter.churchpresentermobile.model.LocalVideo
import com.church.presenter.churchpresentermobile.model.SetlistEntryType
import com.church.presenter.churchpresentermobile.present.StoredPhoto
import com.church.presenter.churchpresentermobile.ui.ServiceOrderDrawerContent
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import kotlinx.coroutines.launch

/**
 * [content] with the schedule drawer around it, in the modes that have one.
 *
 * Left out rather than left empty in the others. At zero width its open and closed positions
 * coincide, so the drawer reads as open and its invisible scrim swallows every tap.
 */
@Composable
internal fun WithScheduleDrawer(scope: ShellScope, drawerState: DrawerState, content: @Composable () -> Unit) {
    if (!scope.hasDrawer) {
        content()
        return
    }
    val coroutineScope = rememberCoroutineScope()
    val close: () -> Unit = { coroutineScope.launch { drawerState.close() } }
    val open: (ScheduleDestination) -> Unit = { destination ->
        coroutineScope.launch {
            drawerState.close()
            scope.navigation.open(destination)
        }
    }
    ModalNavigationDrawer(
        drawerState = drawerState,
        // Not over the canvas: a stroke started at the left edge would open the drawer.
        gesturesEnabled = !scope.canvasOpen,
        scrimColor = LocalAppColors.current.scrim,
        drawerContent = {
            if (scope.mode == AppMode.STANDALONE) {
                RunningOrder(scope, close, open)
            } else {
                scope.screens.scheduleDrawer(close) { item -> open(destinationFor(item)) }
            }
        },
        content = content,
    )
}

/** Standalone's own list. It is on this device, so it can be edited in place. */
@Composable
private fun RunningOrder(scope: ShellScope, onClose: () -> Unit, onOpen: (ScheduleDestination) -> Unit) {
    val serviceOrder = scope.dependencies.stores.serviceOrder
    val entries by serviceOrder.entries.collectAsState(initial = serviceOrder.current)
    val videos by scope.dependencies.presentation.videos.videos.collectAsState()
    val photos by scope.dependencies.presentation.photos.photos.collectAsState()
    val library by scope.dependencies.stores.library.library.collectAsState()
    val liveDeck by scope.dependencies.presentation.engine.deck.collectAsState()
    ServiceOrderDrawerContent(
        entries = entries,
        liveTitle = liveDeck.title.takeUnless { liveDeck.isEmpty },
        isMissing = { it.isMissing(videos, photos, library.announcements) },
        onMove = { from, to -> serviceOrder.move(from, to) },
        onRemove = { index -> serviceOrder.removeAt(index) },
        onClear = { serviceOrder.clear() },
        onClose = onClose,
        onItemClick = { entry -> onOpen(destinationFor(entry)) },
    )
}

/** Whether what this entry points at has been deleted since. A song is found by its title, a passage by its words. */
internal fun LocalSetlistEntry.isMissing(
    videos: List<LocalVideo>,
    photos: List<StoredPhoto>,
    announcements: List<LocalAnnouncement>,
): Boolean = when (type) {
    SetlistEntryType.VIDEO -> videos.none { it.id == reference }
    SetlistEntryType.PHOTO -> photos.none { it.id == reference }
    SetlistEntryType.ANNOUNCEMENT -> announcements.none { it.id == reference }
    SetlistEntryType.SONG, SetlistEntryType.BIBLE -> false
}
