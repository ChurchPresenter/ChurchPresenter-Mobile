package com.church.presenter.churchpresentermobile.composables.screenshot

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
import com.church.presenter.churchpresentermobile.composables.button.FloatingActionButton
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.button.SegmentedButton
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.model.IconButtonSize
import com.church.presenter.churchpresentermobile.composables.model.IconButtonStyle
import com.church.presenter.churchpresentermobile.composables.model.SegmentedOption
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_add
import com.church.presenter.churchpresentermobile.icons.ic_settings_outlined
import org.jetbrains.compose.resources.vectorResource
import kotlin.test.Test

/**
 * The Buttons page: each control family in each state, every variant on one sheet.
 * `./gradlew :composables:screenshotTest -Precord` writes them; CI records the goldens.
 */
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
        stateSheets("standard-button", looks) { (hierarchy, intent), source, enabled ->
            StandardButton(
                "Go live",
                {},
                interactionSource = source,
                hierarchy = hierarchy,
                intent = intent,
                enabled = enabled,
            )
        }
        screenshot("standard-button__loading", prepare = spinning) {
            Sheet {
                looks.forEach { (hierarchy, intent) ->
                    StandardButton("Saving", {}, hierarchy = hierarchy, intent = intent, loading = true)
                }
            }
        }
        screenshot("standard-button__content", width = PHONE, prepare = spinning) {
            Sheet {
                StandardButton("Add song", {}, icon = vectorResource(IconsRes.drawable.ic_add))
                StandardButton("Upload", {}, icon = vectorResource(IconsRes.drawable.ic_add), loading = true)
                StandardButton("Connect", {}, fullWidth = true)
            }
        }
    }

    @Test
    fun iconButtons() {
        // Every style at Material's default size, then the other two sizes.
        val variants = IconButtonStyle.entries.map { it to IconButtonSize.Small } + listOf(
            IconButtonStyle.Plain to IconButtonSize.ExtraSmall,
            IconButtonStyle.Tile to IconButtonSize.ExtraSmall,
            IconButtonStyle.Plain to IconButtonSize.Medium,
            IconButtonStyle.Tile to IconButtonSize.Medium,
        )
        stateSheets("icon-button", variants) { (style, size), source, enabled ->
            IconButton(
                vectorResource(IconsRes.drawable.ic_settings_outlined),
                "Settings",
                {},
                interactionSource = source,
                style = style,
                size = size,
                enabled = enabled,
            )
        }
    }

    @Test
    fun floatingButtons() {
        val intents = listOf(ButtonIntent.Success, ButtonIntent.Warning, ButtonIntent.Critical, ButtonIntent.Neutral)
        stateSheets("floating-action-button", intents) { intent, source, enabled ->
            FloatingActionButton(
                vectorResource(IconsRes.drawable.ic_add),
                "Add",
                {},
                interactionSource = source,
                intent = intent,
                enabled = enabled,
            )
        }
        screenshot("floating-action-button__badge") {
            FloatingActionButton(vectorResource(IconsRes.drawable.ic_add), "Add", {}, badge = 3)
        }
        // Waiting on the desktop: each intent keeps its colors, the spinner in the icon's place.
        screenshot("floating-action-button__loading", prepare = spinning) {
            Sheet {
                intents.forEach { intent ->
                    FloatingActionButton(
                        vectorResource(IconsRes.drawable.ic_add),
                        "Add",
                        {},
                        intent = intent,
                        loading = true,
                    )
                }
            }
        }
    }

    @Test
    fun segmentedButtons() {
        val options = listOf(SegmentedOption("Day"), SegmentedOption("Week"), SegmentedOption("Month"))
        val icon = @Composable { vectorResource(IconsRes.drawable.ic_settings_outlined) }
        screenshot("segmented-button__rest", width = PHONE) {
            Sheet {
                SegmentedButton(options, 0, {})
                SegmentedButton(options.map { SegmentedOption(it.label, icon()) }, 1, {})
                SegmentedButton(
                    listOf(SegmentedOption("Day"), SegmentedOption("Week", enabled = false), SegmentedOption("Month")),
                    2,
                    {},
                )
            }
        }
        screenshot(
            "segmented-button__hovered",
            width = PHONE,
            prepare = { onNodeWithText("Week").performMouseInput { enter(center) } },
        ) { SegmentedButton(options, 0, {}) }
        screenshot("segmented-button__disabled", width = PHONE) { SegmentedButton(options, 0, {}, enabled = false) }
    }
}
