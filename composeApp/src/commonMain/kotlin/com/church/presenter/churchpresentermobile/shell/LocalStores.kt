package com.church.presenter.churchpresentermobile.shell

import com.church.presenter.churchpresentermobile.bibleimport.catalog.BibleDownloads
import com.church.presenter.churchpresentermobile.bibleimport.catalog.BibleWebCatalog
import com.church.presenter.churchpresentermobile.calendar.CalendarRepository
import com.church.presenter.churchpresentermobile.calendar.sync.SongCatalogStore
import com.church.presenter.churchpresentermobile.library.CanvasPictures
import com.church.presenter.churchpresentermobile.library.CanvasRepository
import com.church.presenter.churchpresentermobile.library.LibraryRepository
import com.church.presenter.churchpresentermobile.library.LocalBibleRepository
import com.church.presenter.churchpresentermobile.library.PlayLogRepository
import com.church.presenter.churchpresentermobile.library.ServiceOrder
import com.church.presenter.churchpresentermobile.present.decodedImageSize
import com.church.presenter.churchpresentermobile.present.downscaleImage

/**
 * Everything the app keeps on this device, each in a file of its own.
 *
 * Built once for the whole app, so the Library tab, the Songs tab and the outputs read the same
 * content without any of them owning it. One file per store means a play never rewrites the
 * library, and a song edit never rewrites the plan.
 */
internal class LocalStores(now: () -> Long, newId: () -> String) {
    val library = LibraryRepository(now = now)

    /** What "add to schedule" writes to in standalone, in place of a desktop schedule. */
    val serviceOrder = ServiceOrder(library)

    /** Planned services, which can be synced with a desktop on their own. */
    val calendar = CalendarRepository()

    /** The desktop's songbooks as last received, for planning when no desktop answers. */
    val songbooks = SongCatalogStore()

    /** Downloaded translations. Not in [library], which is rewritten whole on every song edit. */
    val bibles = LocalBibleRepository(now = now).also { it.load() }

    /** Here rather than in the Bibles screen, because an install outlives that screen. */
    val bibleDownloads = BibleDownloads(bibles, clock = now)

    /** The web's list of Bibles, kept for the session. */
    val bibleWebCatalog = BibleWebCatalog(now = now)

    /** What this device has projected, for the CCLI report. */
    val playLog = PlayLogRepository(now = now).also { it.load() }

    val canvas = CanvasRepository()
    val canvasPictures = CanvasPictures(
        newKey = newId,
        prepare = { downscaleImage(it) },
        measure = ::decodedImageSize,
    )
}
