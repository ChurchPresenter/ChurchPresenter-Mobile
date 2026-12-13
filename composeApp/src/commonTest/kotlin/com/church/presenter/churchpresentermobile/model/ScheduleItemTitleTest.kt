package com.church.presenter.churchpresentermobile.model

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Tests [ScheduleItem.displayTitle]'s fallbacks: what the schedule drawer shows for an
 * item whatever the desktop happened to send.
 */
class ScheduleItemTitleTest {

    @Test
    fun aPictureShowsItsFolderAndItsName() {
        val item = ScheduleItem(type = "Picture", displayTextCamel = "Sunrise", folderNameCamel = "Easter")
        assertEquals("Easter / Sunrise", item.displayTitle)
    }

    @Test
    fun aPictureWithOnlyANameShowsTheName() {
        assertEquals("Sunrise", ScheduleItem(type = "image", displayTextCamel = "Sunrise").displayTitle)
    }

    @Test
    fun aPictureWithOnlyAFolderShowsTheFolder() {
        assertEquals("Easter", ScheduleItem(type = "image", folderNameCamel = "Easter").displayTitle)
    }

    @Test
    fun aPictureWithNeitherFallsBackToItsTitleThenItsId() {
        assertEquals("Slides", ScheduleItem(type = "image", title = "Slides").displayTitle)
        assertEquals("p-1", ScheduleItem(type = "image", id = "p-1", title = " ").displayTitle)
        assertEquals("Untitled", ScheduleItem(type = "picture").displayTitle)
    }

    @Test
    fun aVerseRangeIsPreferredOverASingleVerse() {
        val item = ScheduleItem(
            type = "bible",
            bookNameCamel = "John",
            chapter = 3,
            verseNumberCamel = 16,
            verseRangeCamel = "16-18",
        )
        assertEquals("John 3:16-18", item.displayTitle)
    }

    @Test
    fun aSingleVerseIsShownWhenThereIsNoRange() {
        val item = ScheduleItem(type = "bible", bookNameCamel = "John", chapter = 3, verseNumberCamel = 16)
        assertEquals("John 3:16", item.displayTitle)
    }

    @Test
    fun anItemWithNothingToShowIsUntitled() {
        assertEquals("Untitled", ScheduleItem().displayTitle)
    }
}
