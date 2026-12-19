package com.church.presenter.churchpresentermobile.screenshot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.library.LibraryRepository
import com.church.presenter.churchpresentermobile.library.LocalBibleRepository
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemoryFileStorage
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.ui.library.ClearContentSheet
import com.church.presenter.churchpresentermobile.ui.library.DiscardDialog
import com.church.presenter.churchpresentermobile.ui.library.EditorActions
import com.church.presenter.churchpresentermobile.ui.library.OutcomeCard
import com.church.presenter.churchpresentermobile.ui.library.ProblemText
import com.church.presenter.churchpresentermobile.ui.library.ShareSheet
import com.church.presenter.churchpresentermobile.ui.library.libraryOf
import com.church.presenter.churchpresentermobile.ui.library.song
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import kotlin.test.Test

/** The share and clear sheets in their scaffold, and the small parts the sheets and editors share. */
class LibraryPartsScreenshotTest {

    private fun settings() = AppSettings(InMemorySettingsStorage())
    private fun repository(): LibraryRepository =
        libraryOf(songs = listOf(song("s1", "1", "Amazing Grace"), song("s2", "104", "How Great Thou Art")))

    private fun bibles() = LocalBibleRepository(InMemoryFileStorage())

    @Composable
    private fun Padded(content: @Composable () -> Unit) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) { content() }
    }

    @Test
    fun shareSheet() = screenshot("share-sheet__opened", dialog = true) {
        ShareSheet(repository = repository(), onDismiss = {}, onMessage = {})
    }

    @Test
    fun clearContentSheet() = screenshot("clear-content-sheet__opened", dialog = true) {
        ClearContentSheet(
            repository = repository(),
            bibles = bibles(),
            settings = settings(),
            sender = FakeWsSender(),
            onDismiss = {},
        )
    }

    @Test
    fun outcomeCardSuccess() = screenshot("outcome-card__success") {
        Padded { OutcomeCard(message = "412 songs copied from your computer.", tint = LocalAppColors.current.accent) }
    }

    @Test
    fun outcomeCardFailure() = screenshot("outcome-card__failure") {
        Padded {
            OutcomeCard(
                message = "Could not reach your computer. Check that both devices are on the same Wi-Fi network.",
                tint = LocalAppColors.current.danger,
            )
        }
    }

    @Test
    fun problemTextError() = screenshot("problem-text__error") {
        Padded { ProblemText(message = "A song needs a number", isError = true) }
    }

    @Test
    fun problemTextWarning() = screenshot("problem-text__warning") {
        Padded { ProblemText(message = "Another song already uses this number", isError = false) }
    }

    @Test
    fun editorActionsSavable() = screenshot("editor-actions__can-save") {
        EditorActions(canSave = true, onCancel = {}, onSave = {})
    }

    @Test
    fun editorActionsNotSavable() = screenshot("editor-actions__cannot-save") {
        EditorActions(canSave = false, onCancel = {}, onSave = {})
    }

    @Test
    fun discardDialog() = screenshot("discard-dialog__open", dialog = true) {
        DiscardDialog(onDiscard = {}, onKeepEditing = {})
    }
}
