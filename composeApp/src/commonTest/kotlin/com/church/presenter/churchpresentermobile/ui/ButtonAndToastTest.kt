package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import kotlin.test.Test

/**
 * Tests the reusable building blocks every screen is assembled from.
 *
 * They read colors from `LocalAppColors`, so each case wraps its content in
 * [AppTheme] — a bare `setContent` would take the composition-local default and
 * test a configuration the app never renders.
 */
/**
 * Tests [LiveToast] — the live toast.
 *
 * It reads colors from `LocalAppColors`, so every case renders inside [AppTheme]:
 * a bare `setContent` would take the composition-local default and test a
 * configuration the app never shows.
 */
@OptIn(ExperimentalTestApi::class)
class ButtonAndToastTest {

    private fun themed(content: @Composable () -> Unit): @Composable () -> Unit = {
        AppTheme(themeMode = ThemeMode.DARK) { content() }
    }

    @Test
    fun aToastShowsItsMessage() = runComposeUiTest {
        setContent(themed { LiveToast(message = "Song is live") })

        onNodeWithText("Song is live").assertExists()
    }

    @Test
    fun aToastRendersAnEmptyMessageWithoutCrashing() = runComposeUiTest {
        setContent(themed { LiveToast(message = "") })

        onNodeWithText("Song is live").assertDoesNotExist()
    }

    @Test
    fun aToastRendersALongMessage() = runComposeUiTest {
        val long = "Failed to project song: Server not reachable. Check the IP address and port."
        setContent(themed { LiveToast(message = long) })

        onNodeWithText(long).assertExists()
    }
}
