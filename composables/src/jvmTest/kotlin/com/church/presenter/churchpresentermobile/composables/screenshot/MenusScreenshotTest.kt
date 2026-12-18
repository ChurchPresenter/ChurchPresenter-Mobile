package com.church.presenter.churchpresentermobile.composables.screenshot

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.menu.Dropdown
import com.church.presenter.churchpresentermobile.composables.menu.MenuItem
import com.church.presenter.churchpresentermobile.composables.menu.OverflowMenu
import com.church.presenter.churchpresentermobile.composables.model.MenuEntry
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_ios_share
import org.jetbrains.compose.resources.vectorResource
import kotlin.test.Test

/** Menus open over their anchors, and the menu's lines in each state. */
class MenusScreenshotTest {

    private val entries = listOf(
        MenuEntry.Header("Songbook"),
        MenuEntry.Item("hymns", "Hymns"),
        MenuEntry.Item("psalms", "Psalms"),
        MenuEntry.Item("youth", "Youth", enabled = false),
        MenuEntry.Divider,
        MenuEntry.Item("delete", "Delete", danger = true),
    )

    @Test
    fun openMenus() {
        screenshot("dropdown__open", width = PHONE, surface = WINDOW, popup = true, prepare = {
            onNodeWithText("Hymns").performClick()
        }) { Dropdown("hymns", entries, {}, "Songbook", modifier = Modifier.fillMaxWidth()) }
        screenshot("overflow-menu__open", surface = WINDOW, popup = true, prepare = {
            onNodeWithContentDescription("More actions").performClick()
        }) { OverflowMenu(entries, {}, "More actions") }
    }

    @Test
    fun menuItems() {
        val variants = listOf(0, 1, 2, 3)
        stateSheets("menu-item", variants, width = MENU) { kind, source, enabled ->
            when (kind) {
                0 -> MenuItem("Rename", {}, enabled = enabled, interactionSource = source)
                1 -> MenuItem("Hymns", {}, selected = true, enabled = enabled, interactionSource = source)
                2 -> MenuItem(
                    "Share",
                    {},
                    icon = vectorResource(IconsRes.drawable.ic_ios_share),
                    enabled = enabled,
                    interactionSource = source,
                )
                else -> MenuItem("Delete", {}, danger = true, enabled = enabled, interactionSource = source)
            }
        }
    }

    private companion object {
        val WINDOW = DpSize(400.dp, 480.dp)
        val MENU = 240.dp
    }
}
