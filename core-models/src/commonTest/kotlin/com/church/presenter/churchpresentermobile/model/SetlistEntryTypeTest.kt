package com.church.presenter.churchpresentermobile.model

import kotlin.test.Test
import kotlin.test.assertEquals

/** What may leave this phone in an exported set, and what a set can be told is missing. */
class SetlistEntryTypeTest {

    @Test
    fun onlyFilesKeptOnThisPhoneStayBehind() {
        assertEquals(
            listOf(SetlistEntryType.VIDEO, SetlistEntryType.PHOTO),
            SetlistEntryType.entries.filterNot { it.travels },
        )
    }

    @Test
    fun aVideoOrPhotoIsNotReportedMissingFromTheLibrary() {
        // The library does not hold them, so it cannot tell.
        val setlist = LocalSetlist(
            id = "set1",
            name = "Sunday",
            entries = listOf(
                LocalSetlistEntry(SetlistEntryType.VIDEO, "v1", "Countdown"),
                LocalSetlistEntry(SetlistEntryType.PHOTO, "p1", "sunrise.jpg"),
            ),
        )

        assertEquals(ValidationResult.VALID, LibraryValidation.validateSetlist(setlist, LibraryData.EMPTY))
    }
}
