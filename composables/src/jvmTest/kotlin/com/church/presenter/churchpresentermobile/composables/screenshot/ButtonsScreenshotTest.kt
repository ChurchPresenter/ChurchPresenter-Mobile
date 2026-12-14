package com.church.presenter.churchpresentermobile.composables.screenshot

import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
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

/** Icon and floating buttons, standard buttons and the segmented button, in every state. */
class ButtonsScreenshotTest {

    /** The seven hierarchy and intent pairs the Standard button board draws. */
    private val looks = listOf(
        ButtonHierarchy.Primary to ButtonIntent.Default,
        ButtonHierarchy.Primary to ButtonIntent.Critical,
        ButtonHierarchy.Secondary to ButtonIntent.Neutral,
        ButtonHierarchy.Secondary to ButtonIntent.Critical,
        ButtonHierarchy.Tertiary to ButtonIntent.Default,
        ButtonHierarchy.Tertiary to ButtonIntent.Critical,
        ButtonHierarchy.Tertiary to ButtonIntent.Neutral,
    )

    @Test
    fun standardButtons() {
        looks.forEach { (hierarchy, intent) ->
            val variant = "${hierarchy.name.lowercase()}-${intent.name.lowercase()}"
            interactions("standard-button", variant) { source, enabled ->
                StandardButton("Go live", {}, interactionSource = source, hierarchy = hierarchy, intent = intent, enabled = enabled)
            }
        }
    }

    @Test
    fun standardButtonContent() {
        screenshot("standard-button__with-icon") {
            StandardButton("Add song", {}, icon = vectorResource(IconsRes.drawable.ic_add))
        }
        screenshot("standard-button__full-width", width = PHONE) {
            StandardButton("Connect", {}, fullWidth = true)
        }
        looks.forEach { (hierarchy, intent) ->
            screenshot("standard-button__${hierarchy.name.lowercase()}-${intent.name.lowercase()}-loading", prepare = spinning) {
                StandardButton("Saving", {}, hierarchy = hierarchy, intent = intent, loading = true)
            }
        }
        screenshot("standard-button__loading-with-icon", prepare = spinning) {
            StandardButton("Upload", {}, icon = vectorResource(IconsRes.drawable.ic_add), loading = true)
        }
    }

    @Test
    fun iconButtons() {
        IconButtonStyle.entries.forEach { style ->
            interactions("icon-button", style.name.lowercase()) { source, enabled ->
                IconButton(vectorResource(IconsRes.drawable.ic_settings_outlined), "Settings", {}, interactionSource = source, style = style, enabled = enabled)
            }
        }
    }

    @Test
    fun floatingButtons() {
        listOf(ButtonIntent.Success, ButtonIntent.Warning, ButtonIntent.Critical, ButtonIntent.Neutral).forEach { intent ->
            interactions("floating-action-button", intent.name.lowercase()) { source, enabled ->
                FloatingActionButton(vectorResource(IconsRes.drawable.ic_add), "Add", {}, interactionSource = source, intent = intent, enabled = enabled)
            }
        }
        screenshot("floating-action-button__badge") {
            FloatingActionButton(vectorResource(IconsRes.drawable.ic_add), "Add", {}, badge = 3)
        }
    }

    @Test
    fun segmentedButtons() {
        val options = listOf(SegmentedOption("Day"), SegmentedOption("Week"), SegmentedOption("Month"))
        screenshot("segmented-button__rest", width = PHONE) { SegmentedButton(options, 0, {}) }
        screenshot("segmented-button__hovered", width = PHONE, prepare = {
            onNodeWithText("Week").performMouseInput { enter(center) }
        }) { SegmentedButton(options, 0, {}) }
        screenshot("segmented-button__with-icons", width = PHONE) {
            SegmentedButton(options.map { SegmentedOption(it.label, vectorResource(IconsRes.drawable.ic_settings_outlined)) }, 1, {})
        }
        screenshot("segmented-button__option-disabled", width = PHONE) {
            SegmentedButton(listOf(SegmentedOption("Day"), SegmentedOption("Week", enabled = false), SegmentedOption("Month")), 2, {})
        }
        screenshot("segmented-button__disabled", width = PHONE) { SegmentedButton(options, 0, {}, enabled = false) }
    }
}
