package com.church.presenter.churchpresentermobile.shell

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.ImageLoader
import com.church.presenter.churchpresentermobile.getPlatform
import com.church.presenter.churchpresentermobile.model.ScheduleItem
import com.church.presenter.churchpresentermobile.ui.BibleScreen
import com.church.presenter.churchpresentermobile.ui.MediaScreen
import com.church.presenter.churchpresentermobile.ui.PicturesScreen
import com.church.presenter.churchpresentermobile.ui.PresentationScreen
import com.church.presenter.churchpresentermobile.ui.ScheduleDrawerContent
import com.church.presenter.churchpresentermobile.ui.SongsTable
import com.church.presenter.churchpresentermobile.ui.bibles.BibleTabEmpty
import com.church.presenter.churchpresentermobile.ui.bibles.BibleTranslationPicker
import com.church.presenter.churchpresentermobile.ui.bibles.BiblesPage
import com.church.presenter.churchpresentermobile.viewmodel.BibleViewModel
import com.church.presenter.churchpresentermobile.viewmodel.MediaSource
import com.church.presenter.churchpresentermobile.viewmodel.MediaViewModel
import com.church.presenter.churchpresentermobile.viewmodel.PicturesViewModel
import com.church.presenter.churchpresentermobile.viewmodel.PresentationsViewModel
import com.church.presenter.churchpresentermobile.viewmodel.ScheduleViewModel
import com.church.presenter.churchpresentermobile.viewmodel.SongsViewModel
import kotlinx.coroutines.flow.SharedFlow

/**
 * The screens whose content outlives them, ready to draw.
 *
 * Their ViewModels are made once, by the functions below, outside anything that leaves the
 * composition. So a loaded list of songs survives a change of tab, and loading starts behind the
 * splash. Each is held by the one function that made it: only the drawing comes out.
 */
internal class DesktopScreens(
    val songs: @Composable (PaneActions) -> Unit,
    val bible: @Composable (PaneActions) -> Unit,
    val media: @Composable (PaneActions) -> Unit,
    val presentations: @Composable () -> Unit,
    val pictures: @Composable () -> Unit,
    val scheduleDrawer: @Composable (onClose: () -> Unit, onItemClick: (ScheduleItem) -> Unit) -> Unit,
)

/** What these screens share: where content comes from, where the operator is and what is allowed. */
internal class DesktopScreenScope(
    val dependencies: AppDependencies,
    val navigation: AppNavigation,
    val shell: ShellState,
    val status: DesktopStatus,
    val isDemoMode: Boolean,
    val twoPane: Boolean,
)

@Composable
internal fun desktopScreens(scope: DesktopScreenScope): DesktopScreens {
    val imageLoader = rememberDesktopImageLoader()
    return DesktopScreens(
        songs = songsScreen(scope),
        bible = bibleScreen(scope),
        media = mediaScreen(scope),
        presentations = presentationsScreen(scope, imageLoader),
        pictures = picturesScreen(scope, imageLoader),
        scheduleDrawer = scheduleDrawer(scope),
    )
}

/** Runs [onPush] each time the desktop sends [push]. */
@Composable
internal fun OnPush(push: SharedFlow<Unit>, onPush: () -> Unit) {
    val current by rememberUpdatedState(onPush)
    LaunchedEffect(push) { push.collect { current() } }
}

@Composable
private fun songsScreen(scope: DesktopScreenScope): @Composable (PaneActions) -> Unit {
    val app = scope.dependencies
    val viewModel: SongsViewModel = viewModel(key = "songs_${scope.isDemoMode}") {
        SongsViewModel(
            app.settings,
            app.desktop,
            scope.isDemoMode,
            app.presentation.router,
            app.presentation.engine,
            service = app.stores.serviceOrder,
            catalog = app.songCatalog,
        )
    }
    OnPush(app.desktop.displayCleared) { viewModel.onDisplayCleared() }
    OnPush(app.desktop.songsUpdated) { viewModel.loadSongs(forceReload = true) }

    val navigation = scope.navigation
    return { pane ->
        SongsTable(
            providedViewModel = viewModel,
            appSettings = app.settings,
            isDemoMode = scope.isDemoMode,
            settingsSaveToken = scope.shell.settingsSaveToken,
            twoPane = scope.twoPane,
            onMenu = pane.onMenu,
            onSettings = pane.onSettings,
            onDetailChanged = { title, bookName -> navigation.song = title?.let { OpenSong(it, bookName) } },
            onRegisterBackAction = { navigation.songBack = it },
            onScheduleRefresh = scope.shell::scheduleChanged,
            pendingNavSongTitle = navigation.pending.songTitle,
            pendingNavSongBook = navigation.pending.songBook,
            onPendingNavHandled = navigation.pending::songTaken,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun bibleScreen(scope: DesktopScreenScope): @Composable (PaneActions) -> Unit {
    val app = scope.dependencies
    val viewModel: BibleViewModel = viewModel(key = "bible_${scope.isDemoMode}") {
        BibleViewModel(
            app.settings,
            app.presentation.router,
            scope.isDemoMode,
            app.presentation.engine,
            catalog = app.bibleCatalog,
            service = app.stores.serviceOrder,
        )
    }
    OnPush(app.desktop.displayCleared) { viewModel.onDisplayCleared() }
    OnPush(app.desktop.bibleUpdated) { viewModel.loadBooks(forceReload = true) }

    val navigation = scope.navigation
    // Not on the web: its storage cannot hold a Bible, and the archives refuse a browser.
    val canDownload = remember { getPlatform().os != "web" }
    val openBibles: ((BiblesPage) -> Unit)? = if (canDownload) ({ navigation.biblesPage = it }) else null
    return { pane ->
        BibleScreen(
            providedViewModel = viewModel,
            appSettings = app.settings,
            isDemoMode = scope.isDemoMode,
            settingsSaveToken = scope.shell.settingsSaveToken,
            twoPane = scope.twoPane,
            onMenu = pane.onMenu,
            onSettings = pane.onSettings,
            onNavigationChanged = { book, chapter ->
                navigation.bibleBook = book
                navigation.bibleChapter = chapter
            },
            onRegisterBackAction = { navigation.bibleBack = it },
            pendingNavBookName = navigation.pending.bibleBookName,
            pendingNavChapter = navigation.pending.bibleChapter,
            pendingNavVerses = navigation.pending.bibleVerses,
            onPendingNavHandled = navigation.pending::bibleTaken,
            onScheduleRefresh = scope.shell::scheduleChanged,
            noBibles = { modifier -> BibleTabEmpty(openBibles, modifier) },
            translationPicker = { BibleTranslationPicker(app.stores.bibles, scope.twoPane, openBibles) },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun mediaScreen(scope: DesktopScreenScope): @Composable (PaneActions) -> Unit {
    val app = scope.dependencies
    val viewModel: MediaViewModel = viewModel(key = "media") {
        MediaViewModel(app.settings, app.desktop, app.presentation.router)
    }
    val pending = scope.navigation.pending
    LaunchedEffect(pending.mediaUrl) {
        pending.mediaUrl?.let {
            viewModel.setSource(MediaSource.URL)
            viewModel.setUrl(it)
            pending.mediaUrl = null
        }
    }
    return { pane ->
        MediaScreen(
            viewModel = viewModel,
            canUploadFiles = scope.status.canUploadFiles,
            maxUploadMb = scope.status.maxMediaUploadMb,
            twoPane = scope.twoPane,
            onMenu = pane.onMenu,
            onSettings = pane.onSettings,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun presentationsScreen(scope: DesktopScreenScope, imageLoader: ImageLoader): @Composable () -> Unit {
    val app = scope.dependencies
    val viewModel: PresentationsViewModel = viewModel(key = "presentations_${scope.isDemoMode}") {
        PresentationsViewModel(app.settings, app.presentation.router, scope.isDemoMode)
    }
    OnPush(app.desktop.presentationUpdated) { viewModel.loadPresentations() }

    val pending = scope.navigation.pending
    return {
        PresentationScreen(
            appSettings = app.settings,
            isDemoMode = scope.isDemoMode,
            settingsSaveToken = scope.shell.settingsSaveToken,
            imageLoader = imageLoader,
            pendingNavPresentationId = pending.presentationId,
            onPendingNavHandled = { pending.presentationId = null },
            canUploadFiles = scope.status.canUploadFiles,
            providedViewModel = viewModel,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun picturesScreen(scope: DesktopScreenScope, imageLoader: ImageLoader): @Composable () -> Unit {
    val app = scope.dependencies
    val viewModel: PicturesViewModel = viewModel(key = "pictures_${scope.isDemoMode}") {
        PicturesViewModel(app.settings, app.presentation.router, scope.isDemoMode)
    }
    OnPush(app.desktop.picturesUpdated) { viewModel.loadPictures() }

    val pending = scope.navigation.pending
    return {
        PicturesScreen(
            appSettings = app.settings,
            isDemoMode = scope.isDemoMode,
            settingsSaveToken = scope.shell.settingsSaveToken,
            imageLoader = imageLoader,
            pendingNavFolderId = pending.pictureFolderId,
            pendingNavImageIndex = pending.pictureImageIndex,
            onPendingNavHandled = pending::pictureTaken,
            onScheduleRefresh = scope.shell::scheduleChanged,
            canUploadFiles = scope.status.canUploadFiles,
            providedViewModel = viewModel,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun scheduleDrawer(
    scope: DesktopScreenScope,
): @Composable (onClose: () -> Unit, onItemClick: (ScheduleItem) -> Unit) -> Unit {
    val app = scope.dependencies
    val viewModel: ScheduleViewModel = viewModel(key = scope.isDemoMode.toString()) {
        ScheduleViewModel(app.settings, app.desktop, scope.isDemoMode)
    }
    return { onClose, onItemClick ->
        ScheduleDrawerContent(
            appSettings = app.settings,
            isDemoMode = scope.isDemoMode,
            settingsSaveToken = scope.shell.settingsSaveToken,
            scheduleRefreshToken = scope.shell.scheduleRefreshToken,
            providedViewModel = viewModel,
            onClose = onClose,
            onItemClick = onItemClick,
        )
    }
}
