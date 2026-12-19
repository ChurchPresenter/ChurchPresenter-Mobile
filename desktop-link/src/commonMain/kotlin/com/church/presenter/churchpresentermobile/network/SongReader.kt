package com.church.presenter.churchpresentermobile.network

import com.church.presenter.churchpresentermobile.calendar.sync.CatalogRecord
import com.church.presenter.churchpresentermobile.model.Song
import com.church.presenter.churchpresentermobile.model.SongDetail

/**
 * The read side of the songs feature, so the app's `SongCatalog` can be tested — and
 * satisfied by the library — without an HTTP client.
 *
 * [SongService] already implements these two methods; it is declared here as a
 * seam rather than depending on the concrete service.
 */
interface SongReader {
    suspend fun getSongs(): Result<List<Song>>

    /** The desktop's songbooks with each song's usual length; a source with none answers an empty list. */
    suspend fun getSongCatalog(): Result<List<CatalogRecord>> = Result.success(emptyList())

    suspend fun getSongDetail(
        number: String,
        bookName: String? = null,
        songId: Int = -1,
        title: String? = null,
    ): Result<SongDetail>
}
