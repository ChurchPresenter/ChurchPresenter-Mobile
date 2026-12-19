package com.church.presenter.churchpresentermobile.shell

import com.church.presenter.churchpresentermobile.generateUUID
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppModeHolder
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.network.BibleCatalog
import com.church.presenter.churchpresentermobile.network.BibleService
import com.church.presenter.churchpresentermobile.network.ServerEventService
import com.church.presenter.churchpresentermobile.network.SongCatalog
import com.church.presenter.churchpresentermobile.network.SongService
import kotlinx.coroutines.flow.StateFlow
import kotlin.time.Clock

/**
 * What the app is made of, put together by hand in one place.
 *
 * Built once in `App()` and never again while it runs. Screens are handed the piece they need, not
 * this: a screen that took all of it would hide what it depends on.
 */
internal class AppDependencies(
    val settings: AppSettings,
    mode: StateFlow<AppMode> = AppModeHolder.mode,
    now: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    newId: () -> String = { generateUUID() },
) {
    /** The one WebSocket to the desktop, for what it pushes and what this device asks of it. */
    val desktop = ServerEventService(settings)

    val stores = LocalStores(now, newId)
    val presentation = Presentation(settings, mode, desktop, now, newId)

    /**
     * Bible text: the desktop's in remote, a downloaded translation in standalone, and the downloaded
     * one too when the desktop cannot be reached mid-service.
     */
    val bibleCatalog = BibleCatalog(
        mode = mode,
        remote = BibleService(settings, presentation.router),
        bibles = stores.bibles,
    )

    /** Songs: the desktop's in remote, this device's library in standalone. */
    val songCatalog = SongCatalog(
        mode = mode,
        remote = SongService(settings, presentation.router),
        library = stores.library,
        catalogStore = stores.songbooks,
    )
}
