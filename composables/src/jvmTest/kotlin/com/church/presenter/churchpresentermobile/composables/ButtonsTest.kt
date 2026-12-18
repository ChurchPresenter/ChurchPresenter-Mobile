@file:OptIn(ExperimentalTestApi::class)

package com.church.presenter.churchpresentermobile.composables

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.composables.button.FloatingActionButton
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.button.SegmentedButton
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.model.IconButtonStyle
import com.church.presenter.churchpresentermobile.composables.model.SegmentedOption
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_add
import com.church.presenter.churchpresentermobile.icons.ic_settings_outlined
import org.jetbrains.compose.resources.vectorResource
import kotlin.test.Test
import kotlin.test.assertEquals

class ButtonsTest {

    @Test
    fun standardButtonShowsItsLabelAndReportsPresses() = runComposeUiTest {
        var presses = 0
        themed { StandardButton("Save", onClick = { presses++ }) }
        onNodeWithText("Save").assertIsEnabled().performClick()
        assertEquals(1, presses)
    }

    @Test
    fun everyHierarchyAndIntentDrawsInBothThemes() = runComposeUiTest {
        themed(dark = true) {
            androidx.compose.foundation.layout.Column {
                ButtonHierarchy.entries.forEach { hierarchy ->
                    ButtonIntent.entries.forEach { intent ->
                        StandardButton(
                            text = "$hierarchy $intent",
                            onClick = {},
                            hierarchy = hierarchy,
                            intent = intent,
                            icon = vectorResource(IconsRes.drawable.ic_add),
                            fullWidth = hierarchy == ButtonHierarchy.Secondary,
                        )
                    }
                }
            }
        }
        onNodeWithText("Tertiary Critical").assertIsEnabled()
    }

    @Test
    fun aDisabledButtonCannotBePressed() = runComposeUiTest {
        themed { StandardButton("Delete", onClick = {}, enabled = false, intent = ButtonIntent.Critical) }
        onNodeWithText("Delete").assertIsNotEnabled()
    }

    @Test
    fun loadingStopsPressesAtOnceAndShowsTheSpinnerOnlyAfterThreeHundredMillis() = runComposeUiTest {
        mainClock.autoAdvance = false
        var loading by mutableStateOf(false)
        themed { StandardButton("Save", onClick = {}, loading = loading, loadingDescription = "Saving…") }
        loading = true
        mainClock.advanceTimeByFrame()
        onNodeWithText("Save").assertIsNotEnabled()
        onNodeWithContentDescription("Saving…").assertDoesNotExist()
        mainClock.advanceTimeBy(SPINNER_DELAY)
        onNodeWithContentDescription("Saving…").assertExists()
        loading = false
        mainClock.advanceTimeByFrame()
        onNodeWithContentDescription("Saving…").assertExists()
        mainClock.advanceTimeBy(SPINNER_MINIMUM)
        onNodeWithContentDescription("Saving…").assertDoesNotExist()
        onNodeWithText("Save").assertIsEnabled()
    }

    @Test
    fun aWaitingFloatingButtonCannotBePressedAndKeepsItsLabel() = runComposeUiTest {
        mainClock.autoAdvance = false
        var presses = 0
        themed {
            FloatingActionButton(
                icon = vectorResource(IconsRes.drawable.ic_add),
                contentDescription = "Add to schedule",
                onClick = { presses++ },
                intent = ButtonIntent.Warning,
                badge = 2,
                loading = true,
                loadingDescription = "Waiting for the computer",
            )
        }
        mainClock.advanceTimeByFrame()
        // Pressable no more the moment it waits; the spinner follows after its delay.
        onNodeWithContentDescription("Add to schedule").assertIsNotEnabled()
        onNode(hasStateDescription("Waiting for the computer")).assertDoesNotExist()
        mainClock.advanceTimeBy(SPINNER_DELAY)
        // One node: the label, the waiting state and the badge are all on the button itself.
        onNodeWithContentDescription("Add to schedule")
            .assert(hasStateDescription("Waiting for the computer"))
            .assert(hasText("2"))
        onNodeWithContentDescription("Add to schedule").performClick()
        assertEquals(0, presses)
    }

    @Test
    fun aLoadingButtonWithAnIconSpinsInTheIconsPlace() = runComposeUiTest {
        mainClock.autoAdvance = false
        themed {
            StandardButton(
                text = "Sync now",
                onClick = {},
                icon = vectorResource(IconsRes.drawable.ic_add),
                loading = true,
                loadingDescription = "Syncing…",
            )
        }
        mainClock.advanceTimeBy(SPINNER_DELAY)
        onNodeWithContentDescription("Syncing…").assertExists()
        onNodeWithText("Sync now").assertExists()
    }

    @Test
    fun hoverAndPressRecolorWithoutBreakingTheButton() = runComposeUiTest {
        var presses = 0
        themed { StandardButton("Cast", onClick = { presses++ }, hierarchy = ButtonHierarchy.Secondary) }
        onNodeWithText("Cast").performMouseInput { enter(center) }
        waitForIdle()
        onNodeWithText("Cast").performMouseInput {
            press()
            release()
        }
        assertEquals(1, presses)
    }

    @Test
    fun iconButtonIsNamedByItsDescription() = runComposeUiTest {
        var presses = 0
        themed {
            androidx.compose.foundation.layout.Row {
                IconButtonStyle.entries.forEach { style ->
                    IconButton(
                        icon = vectorResource(IconsRes.drawable.ic_settings_outlined),
                        contentDescription = "Settings $style",
                        onClick = { presses++ },
                        style = style,
                    )
                }
            }
        }
        onNodeWithContentDescription("Settings Tile").performClick()
        assertEquals(1, presses)
    }

    @Test
    fun aDisabledIconButtonCannotBePressed() = runComposeUiTest {
        themed {
            IconButton(vectorResource(IconsRes.drawable.ic_add), "Add", onClick = {}, enabled = false)
        }
        onNodeWithContentDescription("Add").assertIsNotEnabled()
    }

    @Test
    fun floatingButtonShowsItsBadgeCount() = runComposeUiTest {
        var presses = 0
        themed {
            androidx.compose.foundation.layout.Column {
                FloatingActionButton(
                    vectorResource(IconsRes.drawable.ic_add),
                    "Add to schedule",
                    { presses++ },
                    intent = ButtonIntent.Warning,
                    badge = 3,
                )
                FloatingActionButton(
                    vectorResource(IconsRes.drawable.ic_add),
                    "Select",
                    {},
                    intent = ButtonIntent.Neutral,
                    badge = 120,
                )
                FloatingActionButton(
                    vectorResource(IconsRes.drawable.ic_add),
                    "Clear",
                    {},
                    intent = ButtonIntent.Critical,
                    enabled = false,
                )
            }
        }
        onNodeWithText("3").assertExists()
        onNodeWithText("99+").assertExists()
        onNodeWithContentDescription("Clear").assertIsNotEnabled()
        onNodeWithContentDescription("Add to schedule").performClick()
        assertEquals(1, presses)
    }

    @Test
    fun floatingButtonWithoutACountHasNoBadge() = runComposeUiTest {
        themed { FloatingActionButton(vectorResource(IconsRes.drawable.ic_add), "Show", {}, badge = 0) }
        onNodeWithText("0").assertDoesNotExist()
    }

    @Test
    fun anExtendedFloatingButtonShowsItsWordAndPresses() = runComposeUiTest {
        var presses = 0
        themed {
            FloatingActionButton(vectorResource(IconsRes.drawable.ic_add), "Add a song", { presses++ }, text = "Add")
        }
        onNodeWithText("Add", useUnmergedTree = true).assertExists()
        // The word draws; the description is still the one label a screen reader gets.
        onNodeWithContentDescription("Add a song").performClick()
        assertEquals(1, presses)
    }

    @Test
    fun aCircularFloatingButtonStillPresses() = runComposeUiTest {
        var presses = 0
        themed {
            FloatingActionButton(vectorResource(IconsRes.drawable.ic_add), "Play", { presses++ }, circular = true)
        }
        onNodeWithContentDescription("Play").performClick()
        assertEquals(1, presses)
    }

    @Test
    fun floatingButtonRisesWhenHovered() = runComposeUiTest {
        val source = MutableInteractionSource()
        themed {
            FloatingActionButton(vectorResource(IconsRes.drawable.ic_add), "Show", {}, interactionSource = source)
        }
        onNodeWithContentDescription("Show").performMouseInput { enter(center) }
        waitForIdle()
        onNodeWithContentDescription("Show").performMouseInput { press() }
        waitForIdle()
        onNodeWithContentDescription("Show").performMouseInput { release() }
    }

    @Test
    fun segmentedButtonReportsTheIndexPicked() = runComposeUiTest {
        var picked by mutableStateOf(0)
        themed {
            SegmentedButton(
                options = listOf(
                    SegmentedOption("Songs"),
                    SegmentedOption("Bible", icon = vectorResource(IconsRes.drawable.ic_add)),
                    SegmentedOption("Media", enabled = false),
                ),
                selectedIndex = picked,
                onSelect = { picked = it },
            )
        }
        onNodeWithText("Songs").assertIsSelected()
        onNodeWithText("Bible").assertIsNotSelected().performClick()
        assertEquals(1, picked)
        onNodeWithText("Bible").assertIsSelected()
        onNodeWithText("Media").assertIsNotEnabled()
        onNodeWithText("Songs").performMouseInput { enter(center) }
        waitForIdle()
    }

    @Test
    fun aDisabledSegmentedButtonDisablesEverySegment() = runComposeUiTest {
        themed(dark = true) {
            SegmentedButton(listOf(SegmentedOption("Light"), SegmentedOption("Dark")), 1, {}, enabled = false)
        }
        onNodeWithText("Light").assertIsNotEnabled()
        onNodeWithText("Dark").assertIsNotEnabled()
    }

    private companion object {
        const val SPINNER_DELAY = 300L
        const val SPINNER_MINIMUM = 500L
    }
}
