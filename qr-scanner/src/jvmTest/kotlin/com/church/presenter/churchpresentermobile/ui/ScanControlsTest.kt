package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.action_cancel
import com.church.presenter.churchpresentermobile.strings.cd_close
import com.church.presenter.churchpresentermobile.strings.qr_camera_denied_body
import com.church.presenter.churchpresentermobile.strings.qr_camera_open_settings
import com.church.presenter.churchpresentermobile.strings.qr_scan_button
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The scan button and what it opens, with a drawn stand-in for the camera. */
class ScanControlsTest {

    private val state = ScanState()
    private val scanned = mutableListOf<String>()
    private var launches = 0
    private var settingsOpened = 0
    private var theme by mutableStateOf(ThemeMode.DARK)

    private fun words(text: StringResource): String = runBlocking { getString(text) }

    private fun ComposeUiTest.isShowing(text: String) =
        onAllNodes(hasText(text), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.press(text: StringResource) =
        onNode(hasText(words(text)) and hasClickAction()).performClick()

    private fun ComposeUiTest.show(ownButton: Boolean = false) = setContent {
        AppTheme(themeMode = theme) {
            ScanControls(
                state = state,
                onLaunch = { launches++ },
                onOpenSettings = { settingsOpened++ },
                onScanned = { scanned += it },
                modifier = Modifier.padding(1.dp).testTag(BUTTON),
                button = if (ownButton) ({ launch -> OwnButton(launch) }) else null,
                camera = { onFound -> Camera(onFound) },
            )
        }
    }

    @Composable
    private fun OwnButton(launch: () -> Unit) = TextButton(launch) { Text(OWN) }

    @Composable
    private fun Camera(onFound: (String) -> Unit) =
        TextButton({ onFound(LINK) }) { Text(CAMERA) }

    @Test
    fun theButtonAsksForTheCameraAndOpensNothingItself() = runComposeUiTest {
        show()

        press(Res.string.qr_scan_button)

        assertEquals(1, launches)
        assertFalse(isShowing(CAMERA))
        onNodeWithTag(BUTTON).assertExists()
    }

    @Test
    fun aScreenCanDrawItsOwnButton() = runComposeUiTest {
        show(ownButton = true)

        onNode(hasText(OWN) and hasClickAction()).performClick()

        assertEquals(1, launches)
        assertFalse(isShowing(words(Res.string.qr_scan_button)))
    }

    @Test
    fun aCodeThatIsReadClosesTheCameraAndIsHandedOver() = runComposeUiTest {
        show()
        state.onPermission(granted = true)
        waitForIdle()
        assertFalse(isShowing(words(Res.string.qr_camera_denied_body)))

        onNode(hasText(CAMERA) and hasClickAction()).performClick()
        waitForIdle()

        assertEquals(listOf(LINK), scanned)
        assertFalse(isShowing(CAMERA))
    }

    @Test
    fun theCameraCanBeClosedWithoutReadingAnything() = runComposeUiTest {
        show()
        state.onPermission(granted = true)
        waitForIdle()
        theme = ThemeMode.LIGHT
        waitForIdle()
        assertTrue(isShowing(CAMERA))

        onNode(hasContentDescription(words(Res.string.cd_close)) and hasClickAction()).performClick()
        waitForIdle()

        assertFalse(isShowing(CAMERA))
        assertTrue(scanned.isEmpty())
    }

    @Test
    fun aRefusedCameraIsExplainedAndLeadsToTheSettings() = runComposeUiTest {
        show()
        state.onPermission(granted = false)
        waitForIdle()
        assertTrue(isShowing(words(Res.string.qr_camera_denied_body)))
        assertFalse(isShowing(CAMERA))

        press(Res.string.qr_camera_open_settings)
        waitForIdle()

        assertEquals(1, settingsOpened)
        assertFalse(isShowing(words(Res.string.qr_camera_denied_body)))
    }

    @Test
    fun theExplanationCanBeCancelled() = runComposeUiTest {
        show()
        state.onPermission(granted = false)
        waitForIdle()
        theme = ThemeMode.LIGHT

        press(Res.string.action_cancel)
        waitForIdle()

        assertEquals(0, settingsOpened)
        assertFalse(isShowing(words(Res.string.qr_camera_denied_body)))
    }

    @Test
    fun aComputerHasNoScannerToOffer() = runComposeUiTest {
        var answers by mutableStateOf(emptyList<Boolean>())
        var asked by mutableStateOf(0)
        val tagged = Modifier.testTag(BUTTON)
        setContent {
            Text("asked $asked")
            answers = listOf(hasCameraAvailable())
            QrScanButton(onScanned = {}, modifier = tagged)
        }
        asked++
        waitForIdle()

        assertEquals(listOf(false), answers)
        onNodeWithTag(BUTTON).assertDoesNotExist()
    }

    private companion object {
        const val BUTTON = "button"
        const val CAMERA = "camera"
        const val LINK = "churchpresenter://connect?host=192.168.1.10&port=8765"
        const val OWN = "own button"
    }
}
