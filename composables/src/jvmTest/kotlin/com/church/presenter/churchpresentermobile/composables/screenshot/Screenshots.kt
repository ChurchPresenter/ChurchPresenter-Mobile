@file:OptIn(ExperimentalTestApi::class)

package com.church.presenter.churchpresentermobile.composables.screenshot

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import io.github.takahirom.roborazzi.captureRoboImage

/** A phone's width: what fills its width (fields, rows, bars) is laid out at this. */
internal val PHONE: Dp = 360.dp

/**
 * The pointer and keyboard states a control can be put in without a pointer, by
 * feeding its interaction source what a real one would emit. Disabled is the
 * control's own parameter, so it is not here.
 */
internal enum class Interaction(val slug: String) {
    Rest("rest"),
    Hovered("hovered"),
    Pressed("pressed"),

    /** Keyboard focus: a focus with no press in the same frame, so the ring shows. */
    Focused("focused"),
}

/** An interaction source already holding [interaction], for the control under the camera. */
@Composable
internal fun sourceIn(interaction: Interaction): MutableInteractionSource {
    val source = remember(interaction) { MutableInteractionSource() }
    LaunchedEffect(source) {
        // The control starts listening in this same frame; an interaction emitted
        // before it does is dropped, so wait for the next one.
        withFrameNanos {}
        withFrameNanos {}
        when (interaction) {
            Interaction.Rest -> Unit
            Interaction.Hovered -> source.emit(HoverInteraction.Enter())
            Interaction.Pressed -> source.emit(PressInteraction.Press(Offset.Zero))
            Interaction.Focused -> source.emit(FocusInteraction.Focus())
        }
    }
    return source
}

/**
 * Renders [content] in the app theme, once light and once dark, and writes
 * `screenshots/<subject>/<state>__light.png` and `__dark.png`.
 *
 * The subject sits on the page color with 16dp around it, so a focus ring, a
 * shadow or a halo that reaches past the control's bounds is in the picture.
 *
 * @param name `<subject>__<state>`: the subject is the folder, the state the file.
 * @param width the subject's width, or null to wrap it (a button, a chip).
 * @param surface the window, for a subject that fills it (a scaffold, an overlay).
 * @param popup photograph the menu open over the subject, not the subject.
 * @param prepare run on the composed subject before the shutter: a press, a drag.
 */
internal fun screenshot(
    name: String,
    width: Dp? = null,
    surface: DpSize? = null,
    popup: Boolean = false,
    prepare: (ComposeUiTest.() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val path = goldenPath(name)
    listOf(ThemeMode.LIGHT, ThemeMode.DARK).forEach { theme ->
        val capture: ComposeUiTest.() -> Unit = {
            setContent {
                AppTheme(theme) {
                    Box(Modifier.background(AppTheme.colors.background).padding(AppTheme.spacing.spacing16)) {
                        Box(if (width != null) Modifier.width(width) else Modifier) { content() }
                    }
                }
            }
            waitForIdle()
            prepare?.let {
                it()
                waitForIdle()
            }
            val root = if (popup) topmostRoot() else onRoot()
            root.captureRoboImage("${path}__${if (theme == ThemeMode.DARK) "dark" else "light"}.png")
        }
        if (surface == null) {
            runComposeUiTest { capture() }
        } else {
            runDesktopComposeUiTest(surface.width.value.toInt(), surface.height.value.toInt()) { capture() }
        }
    }
}

/**
 * One golden per state, each holding every variant: `<subject>__rest`, `__hovered`,
 * `__pressed`, `__focused` and `__disabled`, so a reviewer compares a whole family in
 * one state at once. [item] draws one variant, given its own source in that state and
 * whether to enable it.
 */
internal fun <T> stateSheets(
    subject: String,
    variants: List<T>,
    width: Dp? = null,
    disabled: Boolean = true,
    item: @Composable (variant: T, source: MutableInteractionSource, enabled: Boolean) -> Unit,
) {
    Interaction.entries.forEach { interaction ->
        screenshot("${subject}__${interaction.slug}", width) {
            Sheet { variants.forEach { item(it, sourceIn(interaction), true) } }
        }
    }
    if (disabled) {
        screenshot("${subject}__disabled", width) {
            Sheet { variants.forEach { item(it, remember { MutableInteractionSource() }, false) } }
        }
    }
}

/** Variants stacked 12dp apart, the layout of every sheet. */
@Composable
internal fun Sheet(content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12), content = content)
}

/** Lets a spinner past its 300ms wait, for a loading state. */
internal val spinning: ComposeUiTest.() -> Unit = { mainClock.advanceTimeBy(SPINNER_WAIT_MS) }

private const val SPINNER_WAIT_MS = 400L

/** The most recently opened window: a menu open over the subject. */
private fun ComposeUiTest.topmostRoot(): SemanticsNodeInteraction {
    val roots = onAllNodes(isRoot())
    val count = roots.fetchSemanticsNodes().size
    check(count > 1) { "popup = true expects a menu open over the subject, found $count root(s)." }
    return roots[count - 1]
}

private fun goldenPath(name: String): String {
    val parts = name.split("__", limit = 2)
    require(parts.size == 2 && parts.all { it.isNotBlank() }) {
        "screenshot name must be \"<subject>__<state>\", was \"$name\"."
    }
    return "screenshots/${parts[0]}/${parts[1]}"
}
