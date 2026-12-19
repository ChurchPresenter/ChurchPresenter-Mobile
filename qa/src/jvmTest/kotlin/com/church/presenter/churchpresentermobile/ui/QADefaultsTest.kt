package com.church.presenter.churchpresentermobile.ui

import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** What the Q&A pieces do when the caller leaves the optional parts out. */
@OptIn(ExperimentalTestApi::class)
class QADefaultsTest {

    private fun ComposeUiTest.showBoardWithoutOptions(added: MutableList<Pair<String, String>> = mutableListOf()) =
        showScreen {
            QAAdminContent(
                state = adminState(listOf(question("q1", upvotes = 7))),
                onApprove = {},
                onDeny = {},
                onEdit = { _, _ -> },
                onDisplay = {},
                onApproveAndDisplay = {},
                onDelete = {},
                onAddQuestion = { text, name -> added += text to name },
                onClearDisplay = {},
            )
        }

    @Test
    fun aBoardNotToldAboutVotingShowsNoVotes() = runComposeUiTest {
        showBoardWithoutOptions()

        assertTrue(exists(UiTags.qaCard("q1")))
        assertFalse(exists(UiTags.qaVotes("q1")))
    }

    @Test
    fun aBoardNotToldToAskForANameAddsTheQuestionWithoutOne() = runComposeUiTest {
        val added = mutableListOf<Pair<String, String>>()
        showBoardWithoutOptions(added)

        click(UiTags.QA_ADD)
        awaitThat { exists(UiTags.QA_ADD_TEXT) }
        assertFalse(exists(UiTags.QA_ADD_NAME))
        type(UiTags.QA_ADD_TEXT, "Why?")
        click(UiTags.QA_ADD_CONFIRM)

        assertEquals(listOf("Why?" to ""), added)
    }

    @Test
    fun aCardNotToldAboutVotingShowsNoVotes() = runComposeUiTest {
        showScreen {
            QuestionCard(
                question = question("q1", upvotes = 7),
                isDisplayed = false,
                onApprove = {},
                onDeny = {},
                onStartEdit = {},
                onDisplay = {},
                onApproveAndDisplay = {},
                onDelete = {},
                onStop = {},
            )
        }

        assertTrue(exists(UiTags.qaCard("q1")))
        assertFalse(exists(UiTags.qaVotes("q1")))
    }

    @Test
    fun aDialogBodyNeedsOnlyItsContent() = runComposeUiTest {
        showScreen { ScrollingDialogBody { Text("Line", Modifier.testTag("line")) } }

        assertTrue(exists("line"))
    }
}
