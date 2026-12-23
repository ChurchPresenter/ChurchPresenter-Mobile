package com.church.presenter.churchpresentermobile.shell

import com.church.presenter.churchpresentermobile.model.LocalAnnouncement
import com.church.presenter.churchpresentermobile.model.LocalSetlistEntry
import com.church.presenter.churchpresentermobile.model.LocalVideo
import com.church.presenter.churchpresentermobile.model.SetlistEntryType
import com.church.presenter.churchpresentermobile.present.StoredPhoto
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Which rows of the running order point at something deleted since it was scheduled. */
class RunningOrderMissingTest {

    private val videos = listOf(LocalVideo(id = "a", title = "Countdown", fileName = "a.mp4"))
    private val photos = listOf(StoredPhoto(id = "b", fileName = "b.jpg"))
    private val notices = listOf(LocalAnnouncement(id = "c", title = "Welcome"))

    private fun missing(type: SetlistEntryType, id: String) =
        LocalSetlistEntry(type, id, "title").isMissing(videos, photos, notices)

    @Test
    fun `each kind is looked for among its own`() {
        val own =
            mapOf(SetlistEntryType.VIDEO to "a", SetlistEntryType.PHOTO to "b", SetlistEntryType.ANNOUNCEMENT to "c")
        for ((type, id) in own) {
            assertFalse(missing(type, id), "$type is there")
            (own.values - id).forEach { assertTrue(missing(type, it), "$type is not $it") }
        }
    }

    @Test
    fun `a song and a passage are never called missing`() {
        assertEquals(
            listOf(false, false),
            listOf(SetlistEntryType.SONG, SetlistEntryType.BIBLE).map { missing(it, "gone") },
        )
    }
}
