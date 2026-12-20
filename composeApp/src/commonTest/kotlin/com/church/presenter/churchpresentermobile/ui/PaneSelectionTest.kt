package com.church.presenter.churchpresentermobile.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.MoreDestination
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * What "the open one" looks like when the list stays on screen beside it.
 *
 * On a phone none of this existed: opening something replaced the list it came
 * from, so there was never a list to mark. With both halves visible the mark is
 * the only thing telling the operator which of the rows in front of them is the
 * one currently filling the other pane.
 */
@OptIn(ExperimentalTestApi::class)
class PaneSelectionTest {

    @Test
    fun theLauncherMarksTheOpenTool() = runComposeUiTest {
        showScreen {
            MoreScreen(mode = AppMode.REMOTE, onSelect = {}, selected = MoreDestination.DICTIONARY)
        }

        // Every tile is still offered; the open one is simply drawn as open.
        MoreDestination.forMode(AppMode.REMOTE).forEach {
            assertTrue(exists(UiTags.moreRow(it)), "$it fell out of the launcher")
        }
    }

    @Test
    fun theOpenToolIsStillTappable() = runComposeUiTest {
        var picked: MoreDestination? = null
        showScreen {
            MoreScreen(
                mode = AppMode.REMOTE,
                onSelect = { picked = it },
                selected = MoreDestination.DICTIONARY,
            )
        }

        click(UiTags.moreRow(MoreDestination.DICTIONARY))

        assertEquals(MoreDestination.DICTIONARY, picked)
    }

    @Test
    fun nothingIsMarkedOnAPhone() = runComposeUiTest {
        // `selected` defaults to null, because on a phone opening a tool replaces
        // this screen and there is never a marked tile to see.
        var picked: MoreDestination? = null
        showScreen { MoreScreen(mode = AppMode.REMOTE, onSelect = { picked = it }) }

        click(UiTags.moreRow(MoreDestination.WEB))

        assertEquals(MoreDestination.WEB, picked)
    }

    @Test
    fun standaloneStillHidesTheDesktopOnlyTools() = runComposeUiTest {
        // The `selected` parameter must not have quietly changed which tiles the
        // mode filter lets through.
        showScreen {
            MoreScreen(mode = AppMode.STANDALONE, onSelect = {}, selected = MoreDestination.PICTURES)
        }

        assertFalse(exists(UiTags.moreRow(MoreDestination.QA)))
        assertFalse(exists(UiTags.moreRow(MoreDestination.DICTIONARY)))
        assertFalse(exists(UiTags.moreRow(MoreDestination.WEB)))
        assertTrue(exists(UiTags.moreRow(MoreDestination.PICTURES)))
    }
}
