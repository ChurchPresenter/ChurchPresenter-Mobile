package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The JVM's pickers, exporters and back handler.
 *
 * The JVM target has no file or photo picker of its own, so every picker answers
 * "cancelled" and every exporter does nothing. What matters is that a screen
 * built on them still works there: its button is drawn, pressing it reaches the
 * caller's cancel path rather than hanging, and nothing is reported as an error.
 */
@OptIn(ExperimentalTestApi::class)
class PlatformPickersTest {

    @Composable
    private fun Launcher(launch: () -> Unit) {
        Box(Modifier.size(48.dp).testTag(LAUNCH).clickable(onClick = launch))
    }

    private fun ComposeUiTest.press() = onNodeWithTag(LAUNCH).performSemanticsAction(SemanticsActions.OnClick)

    private val errors = mutableListOf<String>()

    @Test
    fun `the text picker answers cancelled`() = runComposeUiTest {
        val answers = mutableListOf<PickedTextFile?>()
        showScreen { TextDocumentPicker(onPicked = { answers += it }, onError = { errors += it }) { Launcher(it) } }

        press()

        assertEquals(listOf<PickedTextFile?>(null), answers)
        assertTrue(errors.isEmpty())
    }

    @Test
    fun `the binary picker answers cancelled`() = runComposeUiTest {
        val answers = mutableListOf<PickedBinaryFile?>()
        showScreen { BinaryDocumentPicker(onPicked = { answers += it }, onError = { errors += it }) { Launcher(it) } }

        press()

        assertEquals(1, answers.size)
        assertNull(answers.single())
        assertTrue(errors.isEmpty())
    }

    @Test
    fun `the multi picker answers with no files`() = runComposeUiTest {
        val answers = mutableListOf<List<PickedBinaryFile>>()
        showScreen { MultiDocumentPicker(onPicked = { answers += it }, onError = { errors += it }) { Launcher(it) } }

        press()

        assertEquals(listOf(emptyList()), answers)
        assertTrue(errors.isEmpty())
    }

    @Test
    fun `the image picker answers cancelled`() = runComposeUiTest {
        val answers = mutableListOf<PickedBinaryFile?>()
        showScreen { ImageFilePicker(onPicked = { answers += it }, onError = { errors += it }) { Launcher(it) } }

        press()

        assertEquals(1, answers.size)
        assertNull(answers.single())
        assertTrue(errors.isEmpty())
    }

    @Test
    fun `the text exporter never runs the writer`() = runComposeUiTest {
        var written = 0
        showScreen {
            TextDocumentExporter(onError = { errors += it }) { share ->
                Launcher { share({ emit -> written++; emit("data") }, "Sunday.cpset") }
            }
        }

        press()

        assertEquals(0, written)
        assertTrue(errors.isEmpty())
    }

    @Test
    fun `the binary exporter accepts a file and reports nothing`() = runComposeUiTest {
        var shared = 0
        showScreen {
            BinaryDocumentExporter(onError = { errors += it }) { share ->
                Launcher { share(byteArrayOf(1, 2), "report.csv", "text/csv"); shared++ }
            }
        }

        press()

        assertEquals(1, shared)
        assertTrue(errors.isEmpty())
    }

    @Test
    fun `the photo picker's launch does nothing — no answer and no crash`() = runComposeUiTest {
        val answers = mutableListOf<List<PickedPhoto>>()
        var launched = 0
        showScreen {
            PhotoPickerLauncher(onPhotoPicked = { answers += it }) { launch -> Launcher { launch(); launched++ } }
        }

        press()

        assertEquals(1, launched)
        assertTrue(answers.isEmpty())
    }

    @Test
    fun `the back handler leaves its content composed and never calls back`() = runComposeUiTest {
        var backs = 0
        showScreen {
            AppBackHandler { backs++ }
            AppBackHandler(enabled = false) { backs++ }
            Launcher { }
        }

        onNodeWithTag(LAUNCH).assertExists()
        assertEquals(0, backs)
    }

    private companion object {
        const val LAUNCH = "launch"
    }
}
