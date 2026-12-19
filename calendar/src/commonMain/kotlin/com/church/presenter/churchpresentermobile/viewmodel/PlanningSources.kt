package com.church.presenter.churchpresentermobile.viewmodel

import com.church.presenter.churchpresentermobile.model.BibleBook
import com.church.presenter.churchpresentermobile.model.BibleVerse
import com.church.presenter.churchpresentermobile.model.Song
import com.church.presenter.churchpresentermobile.model.SongDurations

/** The songs a service can be planned with, wherever the app currently reads them from. */
interface PlanningSongs {
    suspend fun listForPlanning(): List<Song>

    /** How long each song usually runs. */
    suspend fun durations(): SongDurations
}

/** The Bible a passage is picked from, wherever the app currently reads it from. */
interface PlanningBible {
    suspend fun books(): Result<List<BibleBook>>
    suspend fun chapter(bookNumber: Int, chapter: Int): Result<List<BibleVerse>>
}
