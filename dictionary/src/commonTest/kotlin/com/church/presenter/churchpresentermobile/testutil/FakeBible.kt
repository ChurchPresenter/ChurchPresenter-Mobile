package com.church.presenter.churchpresentermobile.testutil

import com.church.presenter.churchpresentermobile.model.BibleBook
import com.church.presenter.churchpresentermobile.model.BibleVerse
import com.church.presenter.churchpresentermobile.viewmodel.DictionaryBible

/** A Bible of [books], every chapter of which has [verses] verses. Null for either means that request fails. */
class FakeBible(private val books: () -> List<BibleBook>?, private val verses: () -> Int?) : DictionaryBible {
    var closed = false
        private set

    override suspend fun getBooks() = answer(books())

    override suspend fun getChapter(bookNumber: Int, chapter: Int) =
        answer(verses()?.let { count -> (1..count).map { BibleVerse(verse = it, text = "verse $it") } })

    override fun closeClient() {
        closed = true
    }

    private fun <T : Any> answer(value: T?): Result<T> =
        value?.let { Result.success(it) } ?: Result.failure(IllegalStateException("no Bible"))
}
