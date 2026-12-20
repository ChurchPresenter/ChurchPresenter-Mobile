package com.church.presenter.churchpresentermobile.network

import com.church.presenter.churchpresentermobile.model.BibleBook
import com.church.presenter.churchpresentermobile.model.BibleVerse

/**
 * The read side of the Bible feature, so `BibleCatalog` can be tested — and satisfied by a
 * downloaded module — without an HTTP client. [BibleService] already implements both methods.
 */
interface BibleReader {
    suspend fun getBooks(): Result<List<BibleBook>>
    suspend fun getChapter(bookNumber: Int, chapter: Int): Result<List<BibleVerse>>
}
