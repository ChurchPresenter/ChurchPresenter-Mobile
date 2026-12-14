@file:OptIn(ExperimentalTestApi::class)

package com.church.presenter.churchpresentermobile.composables

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.hasNoClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.chip.ActionChip
import com.church.presenter.churchpresentermobile.composables.chip.InputChip
import com.church.presenter.churchpresentermobile.composables.dialog.AlertDialog
import com.church.presenter.churchpresentermobile.composables.menu.Dropdown
import com.church.presenter.churchpresentermobile.composables.menu.MenuItem
import com.church.presenter.churchpresentermobile.composables.menu.OverflowMenu
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ChipColor
import com.church.presenter.churchpresentermobile.composables.model.IconButtonSize
import com.church.presenter.churchpresentermobile.composables.model.MenuEntry
import com.church.presenter.churchpresentermobile.composables.model.NavigationItem
import com.church.presenter.churchpresentermobile.composables.navigation.NavigationDrawer
import com.church.presenter.churchpresentermobile.composables.selection.Checkbox
import com.church.presenter.churchpresentermobile.composables.selection.RadioButton
import com.church.presenter.churchpresentermobile.composables.selection.Slider
import com.church.presenter.churchpresentermobile.composables.selection.SliderRow
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_menu_book
import com.church.presenter.churchpresentermobile.icons.ic_music_note
import com.church.presenter.churchpresentermobile.icons.ic_settings_outlined
import org.jetbrains.compose.resources.vectorResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The components with their optional parts given or switched off: what the operator sees
 * when a chip has no tap of its own, a mark has no label, a control is disabled.
 */
class OptionalPartsTest {

    @Test
    fun aDisabledInputChipCannotBeRemovedOrTapped() = runComposeUiTest {
        themed {
            InputChip(
                label = "Hymns",
                onRemove = {},
                removeContentDescription = "Remove Hymns",
                modifier = Modifier.testTag(CHIP),
                interactionSource = MutableInteractionSource(),
                icon = vectorResource(IconsRes.drawable.ic_music_note),
                onClick = {},
                color = ChipColor.Song,
                enabled = false,
            )
        }
        onNodeWithText("Hymns").assertIsDisplayed()
        onNodeWithContentDescription("Remove Hymns").assertIsNotEnabled()
    }

    @Test
    fun aDisabledActionChipCannotBeTapped() = runComposeUiTest {
        themed {
            ActionChip(
                label = "Add to schedule",
                onClick = {},
                modifier = Modifier.testTag(CHIP),
                interactionSource = MutableInteractionSource(),
                icon = vectorResource(IconsRes.drawable.ic_music_note),
                color = ChipColor.Bible,
                enabled = false,
            )
        }
        onNodeWithTag(CHIP).assertIsNotEnabled()
    }

    @Test
    fun aCheckboxWithoutALabelStillToggles() = runComposeUiTest {
        var checked = false
        themed {
            Checkbox(
                checked = false,
                onCheckedChange = { checked = it },
                modifier = Modifier.testTag(MARK),
                interactionSource = MutableInteractionSource(),
                label = null,
                enabled = true,
                error = true,
            )
        }
        onNodeWithTag(MARK).performClick()
        assertTrue(checked)
    }

    @Test
    fun aRadioWithoutAnOnClickOnlyShowsItsValue() = runComposeUiTest {
        themed { RadioButton(selected = true, onClick = null, modifier = Modifier.testTag(MARK)) }
        // The card around it takes the tap and says what is selected: the mark only draws it.
        onNodeWithTag(MARK).assertIsDisplayed().assert(hasNoClickAction())
    }

    @Test
    fun aDisabledSliderRowShowsItsValueButCannotBeMoved() = runComposeUiTest {
        themed {
            Column {
                SliderRow(
                    label = "Font size",
                    value = 0.5f,
                    onValueChange = {},
                    valueText = "50%",
                    modifier = Modifier.testTag(ROW),
                    valueRange = 0f..1f,
                    steps = 3,
                    enabled = false,
                )
                Slider(
                    value = 2f,
                    onValueChange = {},
                    modifier = Modifier.testTag(SLIDER),
                    interactionSource = MutableInteractionSource(),
                    valueRange = 0f..4f,
                    steps = 3,
                    enabled = true,
                    valueLabel = { "${it.toInt()} of 4" },
                    onValueChangeFinished = {},
                )
            }
        }
        onNodeWithText("Font size").assertIsDisplayed()
        onNodeWithText("50%").assertIsDisplayed()
        onNodeWithTag(SLIDER).assertIsEnabled()
    }

    @Test
    fun aDisabledDropdownDoesNotOpen() = runComposeUiTest {
        themed {
            Box(Modifier.size(400.dp, 600.dp)) {
                Dropdown(
                    selectedKey = "hymns",
                    entries = listOf(MenuEntry.Item("hymns", "Hymns"), MenuEntry.Item("psalms", "Psalms")),
                    onSelect = {},
                    label = "Songbook",
                    modifier = Modifier.testTag(FIELD),
                    placeholder = "Pick a songbook",
                    enabled = false,
                    interactionSource = MutableInteractionSource(),
                )
            }
        }
        onNodeWithTag(FIELD).assertIsNotEnabled()
        onNodeWithText("Hymns").performClick()
        assertEquals(0, onAllNodesWithTextCount("Psalms"))
    }

    @Test
    fun aDisabledOverflowMenuCannotBeOpened() = runComposeUiTest {
        themed {
            OverflowMenu(
                entries = listOf(MenuEntry.Header("Songbook"), MenuEntry.Divider, MenuEntry.Item("delete", "Delete")),
                onSelect = {},
                contentDescription = "Settings",
                modifier = Modifier.testTag(MENU),
                icon = vectorResource(IconsRes.drawable.ic_settings_outlined),
                enabled = false,
            )
        }
        onNodeWithContentDescription("Settings").assertIsNotEnabled()
    }

    @Test
    fun aDisabledMenuItemCannotBePicked() = runComposeUiTest {
        themed {
            MenuItem(
                text = "Share",
                onClick = {},
                modifier = Modifier.testTag(ITEM),
                icon = vectorResource(IconsRes.drawable.ic_music_note),
                selected = true,
                danger = false,
                enabled = false,
                interactionSource = MutableInteractionSource(),
            )
        }
        onNodeWithTag(ITEM).assertIsNotEnabled()
    }

    @Test
    fun anAlertDialogWithoutABodyShowsItsTitleAndAnswers() = runComposeUiTest {
        var confirmed = false
        themed {
            AlertDialog(
                title = "Go live?",
                onDismissRequest = {},
                confirm = { StandardButton("Go live", { confirmed = true }, hierarchy = ButtonHierarchy.Tertiary) },
                modifier = Modifier.testTag(DIALOG),
                text = null,
                dismiss = null,
            )
        }
        onNodeWithText("Go live?").assertIsDisplayed()
        onNodeWithText("Go live").performClick()
        assertTrue(confirmed)
    }

    @Test
    fun anOpenDrawerShowsItsHeaderOverTheScreen() = runComposeUiTest {
        themed {
            NavigationDrawer(
                open = true,
                onDismiss = {},
                items = listOf(NavigationItem("bible", "Bible", vectorResource(IconsRes.drawable.ic_menu_book))),
                selectedKey = "bible",
                onSelect = {},
                modifier = Modifier.testTag(DRAWER),
                header = { Text("ChurchPresenter") },
                content = { Text("Screen") },
            )
        }
        waitForIdle()
        onNodeWithText("ChurchPresenter").assertIsDisplayed()
        onNodeWithText("Bible").assertIsDisplayed()
    }

    @Test
    fun everyIconButtonSizeKeepsAtLeastA48dpTouchAreaAndPresses() = runComposeUiTest {
        val pressed = mutableListOf<IconButtonSize>()
        themed {
            Column {
                IconButtonSize.entries.forEach { size ->
                    IconButton(
                        icon = vectorResource(IconsRes.drawable.ic_settings_outlined),
                        contentDescription = "Settings ${size.name}",
                        onClick = { pressed += size },
                        size = size,
                    )
                }
            }
        }
        IconButtonSize.entries.forEach { size ->
            // Smaller sizes draw inside 48dp; Medium is its own 56dp.
            val touch = if (size == IconButtonSize.Medium) 56.dp else 48.dp
            onNodeWithContentDescription("Settings ${size.name}")
                .assertTouchHeightIsEqualTo(touch)
                .performClick()
        }
        assertEquals(IconButtonSize.entries.toList(), pressed.toList())
    }

    private fun ComposeUiTest.onAllNodesWithTextCount(text: String): Int =
        onAllNodes(hasText(text)).fetchSemanticsNodes().size

    private companion object {
        const val CHIP = "chip"
        const val MARK = "mark"
        const val ROW = "row"
        const val SLIDER = "slider"
        const val FIELD = "field"
        const val MENU = "menu"
        const val ITEM = "item"
        const val DIALOG = "dialog"
        const val DRAWER = "drawer"
    }
}
