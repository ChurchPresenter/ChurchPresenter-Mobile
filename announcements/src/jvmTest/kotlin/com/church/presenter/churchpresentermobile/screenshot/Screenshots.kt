package com.church.presenter.churchpresentermobile.screenshot

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.screenshot.fonts.PinnedFonts
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import io.github.takahirom.roborazzi.captureRoboImage

/** The width the Announcements tab is photographed at, the app's own. */
private val PHONE_WIDTH: Dp = 360.dp

private const val CONTENT_TIMEOUT_MS = 5_000L

/**
 * The Announcements tab's one way of taking a picture: a copy of :composeApp's `screenshot()`
 * (composeApp/src/jvmTest/.../screenshot/Screenshots.kt), cut down to what the Announcements tab's
 * goldens use. The frame is the app's, so a golden only moves when the tab does.
 * Change both together.
 *
 * ```
 * ./gradlew :announcements:screenshotTest -Precord   # (re)write the goldens
 * ./gradlew :announcements:screenshotTest            # verify against them
 * ```
 *
 * @param name `<subject>__<state>`: the subject is the folder under `screenshots/`, the state the file.
 * @param dialog The subject opens a dialog, which is a window of its own: photograph that one.
 * @param until Waited for before the capture, for a screen whose data arrives from a view model.
 */
@OptIn(ExperimentalTestApi::class)
internal fun screenshot(
    name: String,
    dialog: Boolean = false,
    until: (ComposeUiTest.() -> Boolean)? = null,
    content: @Composable () -> Unit,
) {
    listOf(ThemeMode.LIGHT, ThemeMode.DARK).forEach { theme ->
        runComposeUiTest {
            setContent {
                PinnedFonts {
                    AppTheme(themeMode = theme) {
                        // An explicit surface: a transparent background would leave the PNG's alpha deciding.
                        Surface(color = MaterialTheme.colorScheme.background) {
                            Box(Modifier.width(PHONE_WIDTH)) { content() }
                        }
                    }
                }
            }
            until?.let { waitUntil(timeoutMillis = CONTENT_TIMEOUT_MS) { it() } }
            drawnRoot(dialog).captureRoboImage(goldenPath(name, theme))
        }
    }
}

/** The one root that drew something: a dialog leaves its parent's root with no height. */
@OptIn(ExperimentalTestApi::class)
private fun ComposeUiTest.drawnRoot(dialog: Boolean): SemanticsNodeInteraction {
    if (!dialog) return onRoot()
    val roots = onAllNodes(isRoot())
    val drawn = roots.fetchSemanticsNodes().withIndex().filter { (_, node) -> node.size.height > 0 }
    check(drawn.size == 1) { "dialog = true expects exactly one root with content, found ${drawn.size}." }
    return roots[drawn.single().index]
}

/** `screenshots/<subject>/<state>__<theme>.png`: the subject is the part of the name before `__`. */
private fun goldenPath(name: String, theme: ThemeMode): String {
    val parts = name.split("__", limit = 2)
    require(parts.size == 2 && parts.all { it.isNotBlank() }) {
        "screenshot name must be \"<subject>__<state>\", was \"$name\"."
    }
    return "screenshots/${parts[0]}/${parts[1]}__${theme.name.lowercase()}.png"
}
