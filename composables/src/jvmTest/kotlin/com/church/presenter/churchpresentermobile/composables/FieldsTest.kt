@file:OptIn(ExperimentalTestApi::class)

package com.church.presenter.churchpresentermobile.composables

import kotlin.test.assertTrue
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.input.KeyboardType
import com.church.presenter.churchpresentermobile.composables.dialog.ColorPickerDialog
import com.church.presenter.churchpresentermobile.composables.dialog.toHex
import com.church.presenter.churchpresentermobile.composables.field.ColorField
import com.church.presenter.churchpresentermobile.composables.field.FieldIconButton
import com.church.presenter.churchpresentermobile.composables.field.PasswordField
import com.church.presenter.churchpresentermobile.composables.field.SearchField
import com.church.presenter.churchpresentermobile.composables.field.TextField
import com.church.presenter.churchpresentermobile.composables.model.ColorPickerLabels
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_close
import com.church.presenter.churchpresentermobile.icons.ic_search_outlined
import org.jetbrains.compose.resources.vectorResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FieldsTest {

    @Test
    fun theLabelSitsAboveAndTypingReachesTheCaller() = runComposeUiTest {
        var text by mutableStateOf("")
        themed {
            TextField(text, { text = it }, label = "Title", placeholder = "Song title", helper = "Shown on screen")
        }
        onNodeWithText("Title").assertExists()
        onNodeWithText("Song title").assertExists()
        onNodeWithText("Shown on screen").assertExists()
        onNode(hasSetTextAction()).performTextInput("Amazing Grace")
        assertEquals("Amazing Grace", text)
        onNodeWithText("Song title").assertDoesNotExist()
    }

    @Test
    fun anErrorReplacesTheWarningWhichReplacesTheHelper() = runComposeUiTest {
        var error by mutableStateOf<String?>("Required")
        var warning by mutableStateOf<String?>("Very long")
        themed { TextField("", {}, label = "Title", helper = "Help", error = error, warning = warning) }
        onNodeWithText("Required").assertExists()
        onNodeWithText("Very long").assertDoesNotExist()
        onNodeWithText("Help").assertDoesNotExist()
        error = null
        waitForIdle()
        onNodeWithText("Very long").assertExists()
        warning = null
        waitForIdle()
        onNodeWithText("Help").assertExists()
    }

    @Test
    fun anErrorIsReadOutWithTheField() = runComposeUiTest {
        var error by mutableStateOf<String?>("Required")
        themed { TextField("", {}, label = "Title", error = error) }
        onNode(hasSetTextAction()).assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "Required"))
        error = null
        waitForIdle()
        onNode(hasSetTextAction()).assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))
    }

    @Test
    fun theKeyboardActionKeyReachesTheCaller() = runComposeUiTest {
        var went = false
        themed {
            TextField(
                "example.com",
                {},
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { went = true }),
            )
        }
        onNode(hasSetTextAction()).performImeAction()
        assertTrue(went)
    }

    @Test
    fun aParagraphSeparatorNeitherShowsNorReachesTheCaller() = runComposeUiTest {
        var text by mutableStateOf("Amazing\u2029Grace")
        themed { TextField(text, { text = it }) }
        onNode(hasSetTextAction()).assert(hasText("Amazing\nGrace"))
        onNode(hasSetTextAction()).performTextReplacement("How\u2029Great")
        assertEquals("How\nGreat", text)
    }

    @Test
    fun aDisabledFieldTakesNoInput() = runComposeUiTest {
        themed(dark = true) { TextField("Locked", {}, label = "Name", enabled = false) }
        onNodeWithText("Locked").assertIsNotEnabled()
    }

    @Test
    fun aReadOnlyFieldKeepsItsValue() = runComposeUiTest {
        var changes = 0
        themed { TextField("192.168.1.4", { changes++ }, label = "Address", readOnly = true) }
        onNodeWithText("192.168.1.4").assertExists()
        assertEquals(0, changes)
    }

    @Test
    fun multilineFieldsAndTheirSlotsDraw() = runComposeUiTest {
        themed {
            Column {
                TextField(
                    value = "Line one\nLine two",
                    onValueChange = {},
                    multiline = true,
                    leadingIcon = vectorResource(IconsRes.drawable.ic_search_outlined),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    trailing = { FieldIconButton(vectorResource(IconsRes.drawable.ic_close), "Clear", {}) },
                )
            }
        }
        onNodeWithContentDescription("Clear").assertExists()
        onNode(hasSetTextAction()).performMouseInput { enter(center) }
        waitForIdle()
    }

    @Test
    fun searchShowsClearOnlyOnceThereIsText() = runComposeUiTest {
        var query by mutableStateOf("")
        themed {
            SearchField(query, { query = it }, placeholder = "Search songs", clearContentDescription = "Clear search")
        }
        onNodeWithText("Search songs").assertExists()
        onNodeWithContentDescription("Clear search").assertDoesNotExist()
        onNode(hasSetTextAction()).performTextInput("grace")
        onNodeWithContentDescription("Clear search").performClick()
        assertEquals("", query)
        onNodeWithContentDescription("Clear search").assertDoesNotExist()
    }

    @Test
    fun theEyeShowsAndHidesThePassword() = runComposeUiTest {
        var password by mutableStateOf("hunter2")
        themed {
            PasswordField(password, { password = it }, "API key", "Show password", "Hide password", error = null)
        }
        onNode(hasSetTextAction()).assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password))
        onNodeWithContentDescription("Show password").performClick()
        onNodeWithContentDescription("Hide password").performClick()
        onNodeWithContentDescription("Show password").assertExists()
        onNode(hasSetTextAction()).performTextReplacement("letmein")
        assertEquals("letmein", password)
    }

    @Test
    fun aColorFieldShowsItsHexAndPicksThroughTheDialog() = runComposeUiTest {
        var color by mutableStateOf<Color?>(Color(0xFF107636))
        themed { ColorField(color, { color = it }, "Background", LABELS, presets = listOf(Color.Black)) }
        onNode(hasSetTextAction()).assert(hasText("#107636"))
        onNodeWithContentDescription("Background color").performClick()
        onNodeWithText("Background color").assertExists()
        onNodeWithContentDescription("#000000").performClick()
        onNodeWithText("Save").performClick()
        assertEquals("#000000", color?.toHex())
        onNodeWithText("Background color").assertDoesNotExist()
    }

    @Test
    fun cancellingTheColorDialogChangesNothing() = runComposeUiTest {
        var color by mutableStateOf<Color?>(null)
        themed(dark = true) { ColorField(color, { color = it }, "Background", LABELS) }
        onNodeWithContentDescription("Background color").performClick()
        onNodeWithText("Cancel").performClick()
        assertNull(color)
        onNodeWithText("Background color").assertDoesNotExist()
    }

    @Test
    fun aColorFieldTakesATypedHexAndFlagsABadOne() = runComposeUiTest {
        var color by mutableStateOf<Color?>(Color.White)
        themed { ColorField(color, { color = it }, "Background", LABELS) }
        onNode(hasSetTextAction()).performTextReplacement("#12")
        onNodeWithText("Not a color").assertExists()
        assertEquals("#FFFFFF", color?.toHex())
        onNode(hasSetTextAction()).performTextReplacement("#ff0000")
        onNodeWithText("Not a color").assertDoesNotExist()
        assertEquals("#FF0000", color?.toHex())
    }

    @Test
    fun aBadHexIsAnErrorAndCannotBeSaved() = runComposeUiTest {
        var saved: Color? = null
        themed {
            ColorPickerDialog(Color.White, { saved = it }, {}, LABELS)
        }
        onNode(hasSetTextAction()).performTextReplacement("#12")
        onNodeWithText("Not a color").assertExists()
        onNodeWithText("Save").assertIsNotEnabled()
        onNode(hasSetTextAction()).performTextReplacement("#FF0000")
        onNodeWithText("Not a color").assertDoesNotExist()
        onNodeWithText("255").assertExists()
        onNodeWithText("Save").performClick()
        assertEquals("#FF0000", saved?.toHex())
    }

    @Test
    fun aTapOnAChannelSetsIt() = runComposeUiTest {
        var saved: Color? = null
        themed {
            ColorPickerDialog(Color.Black, { saved = it }, {}, LABELS)
        }
        onNodeWithContentDescription("Red").performTouchInput { click(centerRight.copy(x = width - 1f)) }
        onNodeWithContentDescription("Green").performTouchInput { swipe(centerLeft, center) }
        onNodeWithText("Save").performClick()
        val picked = requireNotNull(saved)
        assertEquals(1f, picked.red, 0.02f)
        assertEquals(0.5f, picked.green, 0.05f)
        onNode(hasSetTextAction()).assert(hasText(picked.toHex()))
    }

    private companion object {
        val LABELS = ColorPickerLabels(
            title = "Background color",
            red = "Red",
            green = "Green",
            blue = "Blue",
            hex = "Hex",
            invalidHex = "Not a color",
            save = "Save",
            cancel = "Cancel",
        )
    }
}
