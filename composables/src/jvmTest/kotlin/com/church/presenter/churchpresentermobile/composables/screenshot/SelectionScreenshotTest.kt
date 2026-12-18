package com.church.presenter.churchpresentermobile.composables.screenshot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.ui.state.ToggleableState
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
import com.church.presenter.churchpresentermobile.icons.ic_cast
import com.church.presenter.churchpresentermobile.icons.ic_computer_outlined
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import org.jetbrains.compose.resources.vectorResource
import kotlin.test.Test

/** Switches, checkboxes, radios, choice cards and sliders, each in each state. */
class SelectionScreenshotTest {

    @Test
    fun switches() {
        stateSheets("switch", listOf(false, true)) { checked, source, enabled ->
            Switch(checked, {}, interactionSource = source, enabled = enabled)
        }
        stateSheets("toggle-row", listOf(false, true), width = PHONE) { checked, source, enabled ->
            ToggleRow(
                "Keep screen on",
                checked,
                {},
                description = "While a service runs",
                enabled = enabled,
                interactionSource = source,
            )
        }
    }

    @Test
    fun checkboxes() {
        val states = listOf(
            ToggleableState.Off to false,
            ToggleableState.On to false,
            ToggleableState.Indeterminate to false,
            ToggleableState.Off to true,
        )
        stateSheets("checkbox", states, width = PHONE) { (state, error), source, enabled ->
            TriStateCheckbox(
                state,
                {},
                interactionSource = source,
                label = "Show chords",
                enabled = enabled,
                error = error,
            )
        }
        screenshot("checkbox__bare") {
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08)) {
                Checkbox(false, {})
                Checkbox(true, {})
            }
        }
    }

    @Test
    fun radios() {
        stateSheets("radio-button", listOf(false, true), width = PHONE) { selected, source, enabled ->
            RadioButton(selected, {}, interactionSource = source, label = "Hymns", enabled = enabled)
        }
    }

    @Test
    fun choices() {
        val variants = listOf(false to false, true to false, true to true)
        stateSheets("choice-card", variants, width = PHONE) { (selected, multi), source, enabled ->
            ChoiceCard(
                "Remote control",
                selected,
                {},
                description = "Drive the desktop app from here",
                icon = vectorResource(IconsRes.drawable.ic_cast),
                multi = multi,
                enabled = enabled,
                interactionSource = source,
            )
        }
        stateSheets("option-tile", listOf(false, true), width = PHONE) { selected, source, enabled ->
            OptionTile(
                "Standalone",
                selected,
                {},
                description = "This phone is the presenter",
                icon = vectorResource(IconsRes.drawable.ic_computer_outlined),
                enabled = enabled,
                interactionSource = source,
            )
        }
    }

    @Test
    fun sliders() {
        stateSheets("slider", listOf(0.3f, 0.75f), width = PHONE) { value, source, enabled ->
            Slider(value, {}, interactionSource = source, enabled = enabled, valueLabel = { "${(it * 100).toInt()}%" })
        }
        screenshot("slider__stepped", width = PHONE) {
            Sheet {
                Slider(0.5f, {}, steps = 3)
                SliderRow("Text size", 0.6f, {}, "60%")
                SliderRow("Text size", 0.6f, {}, "60%", enabled = false)
            }
        }
    }
}
