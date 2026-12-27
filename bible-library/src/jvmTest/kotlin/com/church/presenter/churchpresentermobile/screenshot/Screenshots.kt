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
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.screenshot.fonts.PinnedFonts
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import io.github.takahirom.roborazzi.captureRoboImage

/** The width the phone screens are photographed at, the app's own. */
private val PHONE_WIDTH: Dp = 360.dp

/** A 12.9" tablet in landscape, for the three panes. A capture is clipped to its window, so they need their own. */
internal val TABLET_SURFACE: DpSize = DpSize(1366.dp, 900.dp)

/** How long a capture waits for a screen's data before giving up. */
private const val CONTENT_TIMEOUT_MS = 5_000L

/**
 * The Bible screens' one way of taking a picture: a copy of :composeApp's `screenshot()`
 * (composeApp/src/jvmTest/.../screenshot/Screenshots.kt), cut down to what the Bible
 * screens' goldens use. The frame is the app's, so a golden only moves when the screen does.
 * Change both together.
 *
 * ```
 * ./gradlew :bible-library:screenshotTest -Precord   # (re)write the goldens
 * ./gradlew :bible-library:screenshotTest            # verify against them
 * ```
 *
 * @param name `<subject>__<state>`: the subject is the folder under `screenshots/`, the state the file.
 * @param width How wide the subject is laid out, or null to let it fill [surface].
 * @param dialog Photograph the sheet or dialog the subject opens, which is a window of its own.
 * @param surface The window to render into, for a subject wider than the default one.
 * @param until Held until this is true, for a screen whose content arrives from a view model.
 */
@OptIn(ExperimentalTestApi::class)
internal fun screenshot(
    name: String,
    width: Dp? = PHONE_WIDTH,
    dialog: Boolean = false,
    surface: DpSize? = null,
    until: (ComposeUiTest.() -> Boolean)? = null,
    content: @Composable () -> Unit,
) {
    listOf(ThemeMode.LIGHT, ThemeMode.DARK).forEach { theme ->
        val capture: ComposeUiTest.() -> Unit = {
            setContent {
                PinnedFonts {
                    AppTheme(themeMode = theme) {
                        // An explicit surface: a transparent background would leave the PNG's alpha deciding.
                        Surface(color = MaterialTheme.colorScheme.background) {
                            Box(if (width != null) Modifier.width(width) else Modifier) { content() }
                        }
                    }
                }
            }
            until?.let { waitUntil(timeoutMillis = CONTENT_TIMEOUT_MS) { it() } }
            drawnRoot(dialog).captureRoboImage(goldenPath(name, theme))
        }
        if (surface == null) {
            runComposeUiTest { capture() }
        } else {
            runDesktopComposeUiTest(surface.width.value.toInt(), surface.height.value.toInt()) { capture() }
        }
    }
}

/**
 * The root to photograph. A sheet composes into a window of its own, so there are two roots and the
 * parent is left with no height: take the one that drew something, and fail if that is not one.
 */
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
