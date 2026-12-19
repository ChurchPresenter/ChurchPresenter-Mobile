package com.church.presenter.churchpresentermobile.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.ToastEvent
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The words the Presentation tab's toasts show. An event it forgets to handle would show a
 * snackbar with nothing in it, so each one it raises is asserted to produce words, and the ones
 * that belong to another tab to produce none.
 */
@OptIn(ExperimentalTestApi::class)
class PresentationToastMessageTest {

    /** Renders [message] and reports what it resolved to. */
    private fun resolve(message: @Composable () -> String): String {
        var resolved = ""
        runComposeUiTest {
            showScreen {
                val text = message()
                resolved = text
                Text(text, modifier = Modifier.testTag("toast"))
            }
            onNodeWithTag("toast").fetchSemanticsNode()
        }
        return resolved
    }

    private fun presentationMessage(event: ToastEvent) = resolve { event.presentationToastMessage() }

    @Test
    fun aFailedDeckSelectionSaysWhy() {
        assertTrue(
            presentationMessage(ToastEvent.FailedToSelectPresentation("timeout")).contains("timeout"),
        )
    }

    @Test
    fun aFailedDeckScheduleAddSaysWhy() {
        assertTrue(
            presentationMessage(ToastEvent.FailedToAddPresentationSchedule("timeout"))
                .contains("timeout"),
        )
    }

    @Test
    fun anUnsupportedUploadSaysSo() {
        assertTrue(presentationMessage(ToastEvent.UploadUnsupported).isNotBlank())
    }

    @Test
    fun aFileTooLargeSaysSo() {
        assertTrue(presentationMessage(ToastEvent.UploadFileTooLarge).isNotBlank())
    }

    @Test
    fun aServerErrorDuringUploadSaysWhat() {
        assertTrue(presentationMessage(ToastEvent.UploadServerError("500")).contains("500"))
    }

    @Test
    fun aFailedUploadSaysWhy() {
        assertTrue(presentationMessage(ToastEvent.UploadFailed("no route")).contains("no route"))
    }

    @Test
    fun aFailedReloadAfterUploadSaysWhy() {
        // The file arrived and the list did not come back — a different problem
        // from the upload failing, and the operator needs to know which.
        assertTrue(presentationMessage(ToastEvent.UploadReloadFailed("timeout")).contains("timeout"))
    }

    @Test
    fun thePresentationsTabSaysNothingAboutASongEvent() {
        assertTrue(presentationMessage(ToastEvent.SongLive).isEmpty())
    }

    @Test
    fun thePresentationsTabSaysNothingAboutABibleEvent() {
        assertTrue(presentationMessage(ToastEvent.BibleLive).isEmpty())
    }

    @Test
    fun thePresentationsTabSaysNothingAboutADeniedRequest() {
        // Not handled here today; asserted so the silence is a decision rather
        // than a surprise.
        assertTrue(presentationMessage(ToastEvent.RequestDenied).isEmpty())
    }
}
