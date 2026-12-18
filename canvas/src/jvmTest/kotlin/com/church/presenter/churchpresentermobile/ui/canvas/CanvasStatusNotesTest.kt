package com.church.presenter.churchpresentermobile.ui.canvas

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.canvas_live_failed
import com.church.presenter.churchpresentermobile.strings.canvas_live_unsupported
import com.church.presenter.churchpresentermobile.strings.canvas_not_approved
import com.church.presenter.churchpresentermobile.strings.canvas_not_saved
import com.church.presenter.churchpresentermobile.strings.canvas_picture_failed
import com.church.presenter.churchpresentermobile.strings.canvas_saved
import com.church.presenter.churchpresentermobile.strings.canvas_saving
import com.church.presenter.churchpresentermobile.ui.exists
import com.church.presenter.churchpresentermobile.ui.isShowing
import com.church.presenter.churchpresentermobile.ui.showScreen
import com.church.presenter.churchpresentermobile.viewmodel.CanvasUiState
import com.church.presenter.churchpresentermobile.viewmodel.LiveNote
import com.church.presenter.churchpresentermobile.viewmodel.SaveStatus
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import kotlin.test.Test
import kotlin.test.assertFalse

/** What the top bar tells the operator: whether the canvas is saved, and why Go Live did not stay up. */
@OptIn(ExperimentalTestApi::class)
class CanvasStatusNotesTest {

    private fun words(resource: StringResource) = runBlocking { getString(resource) }

    @Test
    fun eachSaveStatusSaysWhereTheCanvasStands() {
        mapOf(
            SaveStatus.SAVED to Res.string.canvas_saved,
            SaveStatus.SAVING to Res.string.canvas_saving,
            SaveStatus.FAILED to Res.string.canvas_not_saved,
        ).forEach { (status, note) ->
            runComposeUiTest {
                showScreen { CanvasEditor(CanvasUiState(saveStatus = status), onIntent = {}, onBack = {}, canProject = true) }
                onNodeWithText(words(note), substring = true).assertExists("$status")
            }
        }
    }

    @Test
    fun aCanvasThatIsNotKeptSaysNothingAboutSaving() = runComposeUiTest {
        showScreen { CanvasEditor(state = CanvasUiState(), onIntent = {}, onBack = {}, canProject = true) }
        listOf(Res.string.canvas_saved, Res.string.canvas_saving, Res.string.canvas_not_saved).forEach {
            assertFalse(isShowing(words(it)), words(it))
        }
    }

    @Test
    fun aPictureThatWouldNotOpenIsSaidSo() = runComposeUiTest {
        showScreen {
            CanvasEditor(state = CanvasUiState(pictureFailed = true), onIntent = {}, onBack = {}, canProject = true)
        }
        onNodeWithText(words(Res.string.canvas_picture_failed), substring = true).assertExists()
    }

    @Test
    fun whyGoLiveDidNotStayUpIsShownInItsOwnNote() {
        mapOf(
            LiveNote.DECLINED to Res.string.canvas_not_approved,
            LiveNote.FAILED to Res.string.canvas_live_failed,
            LiveNote.UNSUPPORTED to Res.string.canvas_live_unsupported,
        ).forEach { (why, note) ->
            runComposeUiTest {
                showScreen { CanvasEditor(CanvasUiState(liveNote = why), onIntent = {}, onBack = {}, canProject = true) }
                onNode(hasTestTag(CanvasTags.LIVE_NOTE) and hasText(words(note))).assertExists("$why")
            }
        }
    }

    @Test
    fun withNothingToSayThereIsNoLiveNote() = runComposeUiTest {
        showScreen { CanvasEditor(state = CanvasUiState(), onIntent = {}, onBack = {}, canProject = true) }
        assertFalse(exists(CanvasTags.LIVE_NOTE))
    }
}
