@file:OptIn(ExperimentalTestApi::class)

package com.church.presenter.churchpresentermobile.composables

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.menu.Dropdown
import com.church.presenter.churchpresentermobile.composables.menu.Menu
import com.church.presenter.churchpresentermobile.composables.menu.MenuItem
import com.church.presenter.churchpresentermobile.composables.menu.OverflowMenu
import com.church.presenter.churchpresentermobile.composables.model.MenuEntry
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_delete
import org.jetbrains.compose.resources.vectorResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MenusTest {

    private val books = listOf(
        MenuEntry.Header("Songbooks"),
        MenuEntry.Item("hymns", "Hymns"),
        MenuEntry.Item("psalms", "Psalms"),
        MenuEntry.Divider,
        MenuEntry.Item("old", "Old book", enabled = false),
    )

    @Test
    fun aDropdownShowsThePickAndReportsANewOne() = runComposeUiTest {
        var picked by mutableStateOf<String?>("hymns")
        themed {
            Box(Modifier.size(400.dp, 600.dp)) { Dropdown(picked, books, { picked = it }, label = "Songbook") }
        }
        onNodeWithText("Songbook").assertExists()
        onNodeWithText("Hymns").performClick()
        onNodeWithText("SONGBOOKS").assertExists()
        onAllNodesWithText("Hymns").assertCountEquals(2)
        onAllNodes(isSelected()).assertCountEquals(1)
        onNodeWithText("Old book").assertIsNotEnabled()
        onNodeWithText("Psalms").performMouseInput { enter(center) }
        onNodeWithText("Psalms").performClick()
        assertEquals("psalms", picked)
        onNodeWithText("SONGBOOKS").assertDoesNotExist()
        onNodeWithText("Psalms").assertExists()
    }

    @Test
    fun aDropdownLineCarriesItsTestTag() = runComposeUiTest {
        var picked by mutableStateOf<String?>(null)
        val tagged = listOf(MenuEntry.Item("fade", "Fade", testTag = "anim:fade"), MenuEntry.Item("none", "None"))
        themed {
            Box(Modifier.size(400.dp, 600.dp)) {
                Dropdown(picked, tagged, { picked = it }, label = null, placeholder = "Pick")
            }
        }
        onNodeWithText("Pick").performClick()
        // A caller whose labels do not resolve in its test runtime picks by tag instead.
        onNodeWithTag("anim:fade").performClick()
        assertEquals("fade", picked)
    }

    @Test
    fun anEmptyDropdownShowsItsPlaceholder() = runComposeUiTest {
        themed(dark = true) {
            Dropdown(null, books, {}, label = null, placeholder = "Pick a book", enabled = false)
        }
        onNodeWithText("Pick a book").assertIsNotEnabled()
    }

    @Test
    fun theOverflowMenuOpensFromItsButton() = runComposeUiTest {
        var action: String? = null
        val entries = listOf(
            MenuEntry.Item("rename", "Rename"),
            MenuEntry.Divider,
            MenuEntry.Item("delete", "Delete", danger = true),
        )
        themed {
            Box(Modifier.size(400.dp, 600.dp)) {
                OverflowMenu(entries, { action = it }, "More actions")
            }
        }
        onNodeWithText("Rename").assertDoesNotExist()
        onNodeWithContentDescription("More actions").performClick()
        onNodeWithText("Delete").performClick()
        assertEquals("delete", action)
        onNodeWithText("Rename").assertDoesNotExist()
    }

    @Test
    fun aMenuMarksTheSelectedLineAndClosesOnDismiss() = runComposeUiTest {
        var open by mutableStateOf(true)
        var clicked: String? = null
        themed {
            Box(Modifier.size(400.dp, 600.dp)) {
                Menu(open, { open = false }) {
                    MenuItem(
                        "Large",
                        { clicked = "large" },
                        selected = true,
                        icon = vectorResource(IconsRes.drawable.ic_delete),
                    )
                    MenuItem("Small", { clicked = "small" })
                }
            }
        }
        onNodeWithText("Large").assertIsSelected()
        open = false
        waitForIdle()
        onNodeWithText("Large").assertDoesNotExist()
        assertNull(clicked)
    }
}
