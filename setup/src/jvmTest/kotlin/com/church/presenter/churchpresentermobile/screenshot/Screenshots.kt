package com.church.presenter.churchpresentermobile.screenshot

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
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

/** A phone's whole window, for a screen that fills its height. */
internal val PHONE_SURFACE: DpSize = DpSize(393.dp, 852.dp)

/** A 12.9" tablet in landscape, the size the two-pane layouts were drawn at. */
internal val TABLET_SURFACE: DpSize = DpSize(1366.dp, 900.dp)

private const val CONTENT_TIMEOUT_MS = 5_000L

/**
 * The setup screens' one way of taking a picture: a copy of :composeApp's `screenshot()`
 * (composeApp/src/jvmTest/.../screenshot/Screenshots.kt), cut down to what the setup
 * screens' goldens use. The frame is the app's, so a golden only moves when the screen does.
 * Change both together.
 *
 * ```
 * ./gradlew :setup:screenshotTest -Precord   # (re)write the goldens
 * ./gradlew :setup:screenshotTest            # verify against them
 * ```
 *
 * @param name `<subject>__<state>`: the subject is the folder under `screenshots/`, the state the file.
 * @param width How wide the subject is laid out, or null to fill [surface].
 * @param surface The window to render into, for a subject the default one would clip.
 * @param until Waited for before the capture, for a screen whose data arrives from a view model.
 */
@OptIn(ExperimentalTestApi::class)
internal fun screenshot(
    name: String,
    width: Dp? = PHONE_WIDTH,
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
            onRoot().captureRoboImage(goldenPath(name, theme))
        }
        if (surface == null) {
            runComposeUiTest { capture() }
        } else {
            runDesktopComposeUiTest(
                width = surface.width.value.toInt(),
                height = surface.height.value.toInt(),
            ) { capture() }
        }
    }
}

/** `screenshots/<subject>/<state>__<theme>.png`: the subject is the part of the name before `__`. */
private fun goldenPath(name: String, theme: ThemeMode): String {
    val parts = name.split("__", limit = 2)
    require(parts.size == 2 && parts.all { it.isNotBlank() }) {
        "screenshot name must be \"<subject>__<state>\", was \"$name\"."
    }
    return "screenshots/${parts[0]}/${parts[1]}__${theme.name.lowercase()}.png"
}
