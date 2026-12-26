package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A phone's settings header stays on one line, whatever the language, text size or phone. */
@OptIn(ExperimentalTestApi::class)
class SettingsHeaderTest {

    private fun ComposeUiTest.header(
        back: String,
        title: String,
        action: String,
        fontScale: Float = 1f,
        width: Int = 360,
        onBack: () -> Unit = {},
        onAction: () -> Unit = {},
    ) = showScreen {
        CompositionLocalProvider(LocalDensity provides Density(1f, fontScale)) {
            Box(Modifier.width(width.dp)) {
                PhoneHeader(title, back, action = { HeaderAction(action, onAction) }, onBack = onBack)
            }
        }
    }

    private fun ComposeUiTest.drawn(text: String): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        onNodeWithText(text, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        return results.single()
    }

    private fun ComposeUiTest.assertWholeOnOneLine(text: String) {
        val drawn = drawn(text)
        assertEquals(1, drawn.lineCount, text)
        assertFalse(drawn.isLineEllipsized(0), "$text is cut short")
    }

    @Test
    fun bothButtonsAreWholeOnOneLine() = runComposeUiTest {
        header("Settings", "Display", "Save")

        listOf("Settings", "Display", "Save").forEach { assertWholeOnOneLine(it) }
    }

    @Test
    fun longerWordsInAnotherLanguageStayWhole() = runComposeUiTest {
        header("Einstellungen", "Anzeige", "Speichern")

        listOf("Einstellungen", "Speichern").forEach { assertWholeOnOneLine(it) }
    }

    /** Whether they also fit whole here depends on the phone's font; that they never wrap does not. */
    @Test
    fun longerWordsNeverWrapOnTheSmallestPhone() = runComposeUiTest {
        header("Einstellungen", "Anzeige", "Speichern", fontScale = 1.5f, width = 320)

        listOf("Einstellungen", "Anzeige", "Speichern").forEach { assertEquals(1, drawn(it).lineCount, it) }
    }

    @Test
    fun largeTextStaysOnOneLine() = runComposeUiTest {
        header("Settings", "Display", "Save", fontScale = 1.5f)

        listOf("Settings", "Save").forEach { assertWholeOnOneLine(it) }
        assertEquals(1, drawn("Display").lineCount)
    }

    @Test
    fun aLongTitleIsCutShortBeforeTheButtonsAre() = runComposeUiTest {
        val title = "A page whose name is far too long for a phone"
        header("Settings", title, "Save")

        listOf("Settings", "Save").forEach { assertWholeOnOneLine(it) }
        assertEquals(1, drawn(title).lineCount)
        assertTrue(drawn(title).isLineEllipsized(0))
    }

    @Test
    fun eachButtonDoesItsOwnThing() = runComposeUiTest {
        val pressed = mutableListOf<String>()
        header("Settings", "Display", "Save", onBack = { pressed += "back" }, onAction = { pressed += "save" })

        click(UiTags.SETTINGS_BACK)
        onNodeWithText("Save").performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(listOf("back", "save"), pressed)
    }
}
