package com.church.presenter.churchpresentermobile.viewmodel

import com.church.presenter.churchpresentermobile.model.BibleBook
import com.church.presenter.churchpresentermobile.model.BibleVerse

/** The Bible the reference filter picks a book, chapter and verse from. The app's `BibleService` is it. */
interface DictionaryBible {
    suspend fun getBooks(): Result<List<BibleBook>>
    suspend fun getChapter(bookNumber: Int, chapter: Int): Result<List<BibleVerse>>
    fun closeClient()
}
