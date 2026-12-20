package com.church.presenter.churchpresentermobile.screenshot

import androidx.compose.runtime.Composable
import com.church.presenter.churchpresentermobile.model.LocalAnnouncement
import com.church.presenter.churchpresentermobile.ui.library.AnnouncementEditorScreen
import com.church.presenter.churchpresentermobile.ui.library.libraryOf
import kotlin.test.Test

/** The notice editor, empty for a new notice and filled for an existing one. */
class NoticeEditorScreenshotTest {

    private val notice = LocalAnnouncement(
        id = "a1",
        title = "Working bee",
        body = "Saturday from 9am. Bring gloves, and a plate for morning tea.",
    )

    private fun noticeEditor(notice: LocalAnnouncement? = null): @Composable () -> Unit {
        val repository = libraryOf(notices = listOfNotNull(notice))
        return {
            AnnouncementEditorScreen(
                repository = repository,
                announcementId = notice?.id,
                onClose = {},
            )
        }
    }

    @Test
    fun newNotice() = screenshot("notice-editor__new", content = noticeEditor())

    @Test
    fun existingNotice() = screenshot("notice-editor__existing", content = noticeEditor(notice))

    @Test
    fun noticeWithLongBody() = screenshot(
        "notice-editor__long-body",
        content = noticeEditor(
            notice.copy(
                body = "Saturday from 9am. Bring gloves, secateurs if you have them, " +
                    "and a plate for morning tea. We will be tidying the car park beds " +
                    "and repainting the hall door, so old clothes are a good idea.",
            ),
        ),
    )
}
