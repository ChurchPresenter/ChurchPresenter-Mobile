package com.church.presenter.churchpresentermobile.shell

import androidx.lifecycle.viewmodel.CreationExtras
import com.church.presenter.churchpresentermobile.viewmodel.BibleViewModel
import com.church.presenter.churchpresentermobile.viewmodel.MediaViewModel
import com.church.presenter.churchpresentermobile.viewmodel.PicturesViewModel
import com.church.presenter.churchpresentermobile.viewmodel.PresentationsViewModel
import com.church.presenter.churchpresentermobile.viewmodel.ScheduleViewModel
import com.church.presenter.churchpresentermobile.viewmodel.SongsViewModel

// How each ViewModel in `DesktopScreens.kt` is made. Plain functions, so that file only says which screen draws it.

internal fun DesktopScreenScope.newSongsViewModel(): CreationExtras.() -> SongsViewModel = {
    SongsViewModel(
        dependencies.settings,
        dependencies.desktop,
        isDemoMode,
        dependencies.presentation.router,
        dependencies.presentation.engine,
        service = dependencies.stores.serviceOrder,
        catalog = dependencies.songCatalog,
    )
}

internal fun DesktopScreenScope.newBibleViewModel(): CreationExtras.() -> BibleViewModel = {
    BibleViewModel(
        dependencies.settings,
        dependencies.presentation.router,
        isDemoMode,
        dependencies.presentation.engine,
        catalog = dependencies.bibleCatalog,
        service = dependencies.stores.serviceOrder,
        desktopWordsPerPage = dependencies.desktop.wordsPerVersePage,
    )
}

internal fun DesktopScreenScope.newMediaViewModel(): CreationExtras.() -> MediaViewModel = {
    MediaViewModel(dependencies.settings, dependencies.desktop, dependencies.presentation.router)
}

internal fun DesktopScreenScope.newPresentationsViewModel(): CreationExtras.() -> PresentationsViewModel = {
    PresentationsViewModel(dependencies.settings, dependencies.presentation.router, isDemoMode)
}

internal fun DesktopScreenScope.newPicturesViewModel(): CreationExtras.() -> PicturesViewModel = {
    PicturesViewModel(dependencies.settings, dependencies.presentation.router, isDemoMode)
}

internal fun DesktopScreenScope.newScheduleViewModel(): CreationExtras.() -> ScheduleViewModel = {
    ScheduleViewModel(dependencies.settings, dependencies.desktop, isDemoMode)
}
