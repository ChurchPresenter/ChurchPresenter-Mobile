package com.church.presenter.churchpresentermobile.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The pencil on a card opens the editor for that question, and what the editor does reaches the board. */
@OptIn(ExperimentalTestApi::class)
class QAEditFromBoardTest {

    private val board = adminState(
        listOf(question("q1", text = "First question"), question("q2", text = "Second question", timestamp = 2_000L)),
    )

    private fun ComposeUiTest.openEditor(id: String, actions: QaActions) {
        showQaBoard(board, actions)
        click(UiTags.qaEdit(id))
        awaitThat { exists(UiTags.QA_EDIT_SAVE) }
    }

    @Test
    fun savingReportsTheQuestionThatWasOpenedAndClosesTheEditor() = runComposeUiTest {
        val actions = QaActions()
        openEditor("q2", actions)

        type(UiTags.QA_EDIT_TEXT, "Second, reworded")
        click(UiTags.QA_EDIT_SAVE)

        assertEquals(listOf("q2" to "Second, reworded"), actions.edited)
        awaitThat { !exists(UiTags.QA_EDIT_SAVE) }
    }

    @Test
    fun deletingInTheEditorReportsTheQuestionAndClosesTheEditor() = runComposeUiTest {
        val actions = QaActions()
        openEditor("q2", actions)

        click(UiTags.QA_EDIT_DELETE)

        assertEquals(listOf("q2"), actions.deleted)
        awaitThat { !exists(UiTags.QA_EDIT_SAVE) }
    }

    @Test
    fun cancellingClosesTheEditorAndChangesNothing() = runComposeUiTest {
        val actions = QaActions()
        openEditor("q1", actions)

        click(UiTags.QA_EDIT_CANCEL)

        awaitThat { !exists(UiTags.QA_EDIT_SAVE) }
        assertTrue(actions.edited.isEmpty())
        assertTrue(actions.deleted.isEmpty())
    }
}
