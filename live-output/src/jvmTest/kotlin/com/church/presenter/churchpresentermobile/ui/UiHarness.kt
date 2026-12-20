package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.hasText
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode

private const val AWAIT_TIMEOUT_MS = 5_000L

/** A copy of what these tests use of :composeApp's UiHarness.kt; change both together. */
internal fun ComposeUiTest.showScreen(content: @Composable () -> Unit) {
    setContent { AppTheme(themeMode = ThemeMode.DARK) { content() } }
}

/** Whether [text] is anywhere on screen. */
internal fun ComposeUiTest.isShowing(text: String): Boolean =
    onAllNodes(hasText(text, substring = true), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

/** Waits until [condition] holds, or fails the test. */
internal fun ComposeUiTest.awaitThat(condition: () -> Boolean) =
    waitUntil(timeoutMillis = AWAIT_TIMEOUT_MS) { condition() }
