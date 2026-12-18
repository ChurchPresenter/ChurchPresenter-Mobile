package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode

// The part of :composeApp's UiHarness (composeApp/src/commonTest/.../ui/UiHarness.kt) this module's
// tests use: a test source set cannot see another module's tests. Change both together.

@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.showScreen(content: @Composable () -> Unit) {
    setContent { AppTheme(themeMode = ThemeMode.DARK) { content() } }
}

/** Whether [text] is anywhere on screen, searching the unmerged tree (see the app's copy). */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.isShowing(text: String): Boolean =
    onAllNodes(hasText(text, substring = true), useUnmergedTree = true)
        .fetchSemanticsNodes().isNotEmpty()

/** Waits until [condition] holds, or fails the test. */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.awaitThat(condition: () -> Boolean) =
    waitUntil(timeoutMillis = AWAIT_TIMEOUT_MS) { condition() }

private const val AWAIT_TIMEOUT_MS = 5_000L
