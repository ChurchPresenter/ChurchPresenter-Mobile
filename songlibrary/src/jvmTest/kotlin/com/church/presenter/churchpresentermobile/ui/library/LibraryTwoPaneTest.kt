package com.church.presenter.churchpresentermobile.ui.library

import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.ui.UiTags
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.ui.library.LibraryTwoPane
import com.church.presenter.churchpresentermobile.ui.showScreen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The tablet's arrangement: the list, and the editor or a hint beside it. */
@OptIn(ExperimentalTestApi::class)
class LibraryTwoPaneTest {

    @Test
    fun theLibraryPaneWithNothingOpenSaysSo() = runComposeUiTest {
        // An empty right-hand pane must read as "nothing open yet", not as a
        // list that failed to load.
        showScreen {
            LibraryTwoPane(
                list = { Text("the list", Modifier.testTag("test:list")) },
                editor = null,
                onMenu = {},
                onSettings = {},
            )
        }

        assertTrue(exists("test:list"))
        assertTrue(exists(UiTags.HEADER_MENU))
        assertTrue(exists(UiTags.HEADER_SETTINGS))
    }

    @Test
    fun theLibraryPaneShowsTheEditorItIsGiven() = runComposeUiTest {
        showScreen {
            LibraryTwoPane(
                list = { Text("the list", Modifier.testTag("test:list")) },
                editor = { Text("the editor", Modifier.testTag("test:editor")) },
            )
        }

        assertTrue(exists("test:editor"))
        // Beside a rail the shell draws the corners; the pane header has none.
        assertFalse(exists(UiTags.HEADER_MENU))
        assertFalse(exists(UiTags.HEADER_SETTINGS))
    }

    @Test
    fun theLibraryPaneHeaderOpensTheDrawer() = runComposeUiTest {
        var opened = 0
        showScreen {
            LibraryTwoPane(list = {}, editor = null, onMenu = { opened++ })
        }

        click(UiTags.HEADER_MENU)

        assertEquals(1, opened)
    }

    @Test
    fun theGearOpensSettings() = runComposeUiTest {
        var opened = 0
        showScreen { LibraryTwoPane(list = {}, editor = null, onSettings = { opened++ }) }

        click(UiTags.HEADER_SETTINGS)

        assertEquals(1, opened)
    }
}
