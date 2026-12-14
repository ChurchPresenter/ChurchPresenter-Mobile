@file:OptIn(ExperimentalTestApi::class)

package com.church.presenter.churchpresentermobile.composables

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.click
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.selection.Checkbox
import com.church.presenter.churchpresentermobile.composables.selection.ChoiceCard
import com.church.presenter.churchpresentermobile.composables.selection.OptionTile
import com.church.presenter.churchpresentermobile.composables.selection.RadioButton
import com.church.presenter.churchpresentermobile.composables.selection.Slider
import com.church.presenter.churchpresentermobile.composables.selection.SliderRow
import com.church.presenter.churchpresentermobile.composables.selection.Switch
import com.church.presenter.churchpresentermobile.composables.selection.ToggleRow
import com.church.presenter.churchpresentermobile.composables.selection.TriStateCheckbox
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_music_note
import org.jetbrains.compose.resources.vectorResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SelectionTest {

    @Test
    fun aSwitchFlipsAndADisabledOneDoesNot() = runComposeUiTest {
        var on by mutableStateOf(false)
        themed {
            Column {
                Switch(on, { on = it }, Modifier.testTag("live"))
                Switch(true, {}, Modifier.testTag("locked"), enabled = false)
            }
        }
        onNodeWithTag("live").assertIsOff().performClick()
        assertEquals(true, on)
        onNodeWithTag("live").assertIsOn().performMouseInput { enter(center) }
        onNodeWithTag("locked").assertIsOn().assertIsNotEnabled()
        waitForIdle()
    }

    @Test
    fun theWholeToggleRowIsTheTarget() = runComposeUiTest {
        var on by mutableStateOf(true)
        themed(dark = true) {
            Column {
                ToggleRow("Stage display", on, { on = it }, description = "Shows the next slide")
                ToggleRow("Remote", false, {}, enabled = false, description = "Needs a connection")
            }
        }
        onNodeWithText("Shows the next slide").assertExists()
        onNodeWithText("Stage display").performClick()
        assertEquals(false, on)
        onNodeWithText("Remote").assertIsNotEnabled()
    }

    @Test
    fun aCheckboxsLabelTicksItToo() = runComposeUiTest {
        var ticked by mutableStateOf(false)
        themed {
            Column {
                Checkbox(ticked, { ticked = it }, label = "Include chorus")
                Checkbox(false, {}, label = "Broken", error = true)
                Checkbox(true, {}, label = "Locked", enabled = false)
            }
        }
        onNodeWithText("Include chorus").performClick()
        assertEquals(true, ticked)
        onNodeWithText("Include chorus").assertIsOn()
        onNodeWithText("Locked").assertIsNotEnabled()
    }

    @Test
    fun aTriStateCheckboxReportsItsPartState() = runComposeUiTest {
        var state by mutableStateOf(ToggleableState.Indeterminate)
        themed {
            TriStateCheckbox(
                state = state,
                onClick = { state = if (state == ToggleableState.On) ToggleableState.Off else ToggleableState.On },
                label = "All",
            )
        }
        onNodeWithText("All")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.Indeterminate))
        onNodeWithText("All").performClick()
        assertEquals(ToggleableState.On, state)
        onNodeWithText("All").performClick()
        assertEquals(ToggleableState.Off, state)
    }

    @Test
    fun radiosPickOne() = runComposeUiTest {
        var picked by mutableStateOf("a")
        themed(dark = true) {
            Column {
                RadioButton(picked == "a", { picked = "a" }, label = "Above")
                RadioButton(picked == "b", { picked = "b" }, label = "Below")
                RadioButton(false, {}, label = "Off", enabled = false)
            }
        }
        onNodeWithText("Above").assertIsSelected()
        onNodeWithText("Below").assertIsNotSelected().performClick()
        assertEquals("b", picked)
        onNodeWithText("Below").assertIsSelected()
        onNodeWithText("Off").assertIsNotEnabled()
    }

    @Test
    fun choiceCardsAreRadiosOrCheckboxes() = runComposeUiTest {
        var single by mutableStateOf("fade")
        var multi by mutableStateOf(false)
        themed {
            Column {
                ChoiceCard(
                    "Fade",
                    single == "fade",
                    { single = "fade" },
                    description = "Soft",
                    icon = vectorResource(IconsRes.drawable.ic_music_note),
                )
                ChoiceCard("Cut", single == "cut", { single = "cut" })
                ChoiceCard("Loop", multi, { multi = !multi }, multi = true)
                ChoiceCard("Gone", false, {}, enabled = false, description = "Not on this device")
                OptionTile(
                    "Large",
                    true,
                    {},
                    description = "Big text",
                    icon = vectorResource(IconsRes.drawable.ic_music_note),
                )
                OptionTile("Many", false, {}, multi = true)
            }
        }
        onNodeWithText("Fade").assertIsSelected()
        onNodeWithText("Cut").performClick()
        assertEquals("cut", single)
        onNodeWithText("Loop").assertIsOff().performClick()
        assertEquals(true, multi)
        onNodeWithText("Loop").assertIsOn()
        onNodeWithText("Gone").assertIsNotEnabled()
        onNodeWithText("Large").assertIsSelected()
        onNodeWithText("Many").assertIsOff()
    }

    @Test
    fun aSliderReportsItsRangeAndSnapsWhatItIsGiven() = runComposeUiTest {
        var value by mutableFloatStateOf(25f)
        themed {
            Slider(value, { value = it }, Modifier.testTag("slider"), valueRange = 0f..100f, steps = 3)
        }
        onNodeWithTag("slider").assert(hasProgressBarRangeInfo(ProgressBarRangeInfo(25f, 0f..100f, 3)))
        onNodeWithTag("slider").performSemanticsAction(SemanticsActions.SetProgress) { it(60f) }
        assertEquals(50f, value)
        onNodeWithTag("slider").performTouchInput { swipeRight(startX = centerX, endX = right - 1f) }
        assertEquals(100f, value)
        // Material's slider takes no tap on its very edge; a finger lands just inside.
        onNodeWithTag("slider").performTouchInput { click(Offset(width * 0.05f, centerY)) }
        assertEquals(0f, value)
    }

    @Test
    fun arrowAndPageKeysMoveAFocusedSlider() = runComposeUiTest {
        var value by mutableFloatStateOf(50f)
        themed { Slider(value, { value = it }, Modifier.testTag("slider").width(300.dp), valueRange = 0f..100f) }
        onNodeWithTag("slider").requestFocus()
        onNodeWithTag("slider").performKeyInput { pressKey(Key.DirectionRight) }
        assertEquals(51f, value)
        onNodeWithTag("slider").performKeyInput { pressKey(Key.PageDown) }
        assertEquals(41f, value, 0.01f)
        onNodeWithTag("slider").performKeyInput { pressKey(Key.A) }
        assertEquals(41f, value, 0.01f)
    }

    @Test
    fun aDraggedSliderShowsItsValueBubble() = runComposeUiTest {
        var value by mutableFloatStateOf(0.2f)
        var finished = 0
        themed {
            Slider(
                value = value,
                onValueChange = { value = it },
                modifier = Modifier.testTag("slider").width(300.dp),
                valueLabel = { "${(it * 100).toInt()}%" },
                onValueChangeFinished = { finished++ },
            )
        }
        onNodeWithTag("slider").performTouchInput {
            down(Offset(width * 0.2f, centerY))
            moveTo(center)
        }
        // Material's slider applies the drag on the next frame.
        mainClock.advanceTimeByFrame()
        // Near the middle: the track is inset by half a thumb at each end.
        assertEquals(0.5f, value, 0.1f)
        onNodeWithText("${(value * 100).toInt()}%").assertExists()
        onNodeWithTag("slider").performTouchInput { up() }
        mainClock.advanceTimeByFrame()
        assertEquals(1, finished)
        onNodeWithText("%", substring = true).assertDoesNotExist()
    }

    @Test
    fun aSliderRowShowsItsLabelAndValueAndADisabledOneIgnoresInput() = runComposeUiTest {
        var value by mutableFloatStateOf(0.8f)
        themed(dark = true) {
            Column {
                SliderRow("Volume", value, { value = it }, valueText = "80%")
                Slider(0.5f, { value = it }, Modifier.testTag("off"), enabled = false)
            }
        }
        onNodeWithText("Volume").assertExists()
        onNodeWithText("80%").assertExists()
        onNodeWithTag("off").assertIsNotEnabled().performTouchInput { click(centerLeft) }
        assertTrue(value > 0.5f)
    }
}
