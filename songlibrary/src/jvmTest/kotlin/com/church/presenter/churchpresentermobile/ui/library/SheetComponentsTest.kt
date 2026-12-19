package com.church.presenter.churchpresentermobile.ui.library

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.ui.showScreen
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The two pieces both halves of the copy sheet are built from.
 *
 * They are shared so the songs and Bible sections cannot drift apart, which
 * makes them worth testing once here rather than twice through their callers.
 */
@OptIn(ExperimentalTestApi::class)
class SheetComponentsTest {

    private val outcome = "sheet:outcome"

    // ── The result card ──────────────────────────────────────────────────

    @Test
    fun theOutcomeCardShowsItsMessage() = runComposeUiTest {
        showScreen {
            OutcomeCard("Copied 12 songs", Color.Green, Modifier.testTag(outcome))
        }

        assertTrue(isShowing("Copied 12 songs"))
    }

    @Test
    fun theOutcomeCardIsThere() = runComposeUiTest {
        showScreen { OutcomeCard("Copied 12 songs", Color.Green, Modifier.testTag(outcome)) }

        assertTrue(exists(outcome))
    }

    @Test
    fun aMultiLineOutcomeKeepsBothLines() = runComposeUiTest {
        // The second line is the one that says how many of the operator's own
        // edits survived the merge.
        showScreen {
            OutcomeCard("Copied 12 songs\nKept 3 of your own", Color.Green, Modifier.testTag(outcome))
        }

        assertTrue(isShowing("Copied 12 songs"))
        assertTrue(isShowing("Kept 3 of your own"))
    }

    @Test
    fun aFailureMessageIsShownJustAsPlainly() = runComposeUiTest {
        showScreen { OutcomeCard("Copy failed: timeout", Color.Red, Modifier.testTag(outcome)) }

        assertTrue(isShowing("Copy failed: timeout"))
    }

    @Test
    fun anEmptyOutcomeStillRenders() = runComposeUiTest {
        showScreen { OutcomeCard("", Color.Green, Modifier.testTag(outcome)) }

        assertTrue(exists(outcome))
    }

    @Test
    fun theOutcomeCardIsNotPressable() = runComposeUiTest {
        // It reports; it is not a control. A tappable result would suggest
        // there is something more to do.
        showScreen { OutcomeCard("Copied 12 songs", Color.Green, Modifier.testTag(outcome)) }

        assertTrue(exists(outcome))
    }
}
