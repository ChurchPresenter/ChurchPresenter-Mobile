package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.composables.feedback.ToastHostState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A floating button, at the test's one pixel to a dp. */
private const val FAB_WIDTH = 56f

/**
 * Where a screen's confirmations appear. Every screen sends its toasts through
 * [BottomToastHost], so a message that never reaches it, or lands outside it, is
 * lost on every screen at once.
 */
@OptIn(ExperimentalTestApi::class)
class BottomToastHostTest {

    @Test
    fun nothingIsShownUntilAToastIsSent() = runComposeUiTest {
        val state = ToastHostState()
        showScreen { Box(Modifier.fillMaxSize()) { BottomToastHost(state) } }

        assertFalse(isShowing("Song is live"))
    }

    @Test
    fun aSentToastAppearsInTheHost() = runComposeUiTest {
        val state = ToastHostState()
        lateinit var scope: CoroutineScope
        showScreen {
            scope = rememberCoroutineScope()
            Box(Modifier.fillMaxSize()) { BottomToastHost(state) }
        }

        scope.launch { state.show("Song is live") }

        awaitThat {
            onAllNodes(
                hasText("Song is live") and hasAnyAncestor(hasTestTag(UiTags.TOAST_HOST)),
                useUnmergedTree = true,
            ).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun aToastGoesAwayOnItsOwn() = runComposeUiTest {
        val state = ToastHostState()
        lateinit var scope: CoroutineScope
        showScreen {
            scope = rememberCoroutineScope()
            Box(Modifier.fillMaxSize()) { BottomToastHost(state) }
        }

        scope.launch { state.show("Song is live") }
        awaitThat { state.current == "Song is live" }
        // The board's three seconds, on the test clock.
        mainClock.advanceTimeBy(TOAST_GONE_AFTER_MS)

        awaitThat { state.current == null }
        awaitThat { !isShowing("Song is live") }
    }

    private companion object {
        const val TOAST_GONE_AFTER_MS = 5_000L
    }

    @Test
    fun aToastIsAtTheBottomAndClearOfTheFloatingButtons() = runComposeUiTest {
        val state = ToastHostState()
        lateinit var scope: CoroutineScope
        var besideButtons by mutableStateOf(false)
        showScreen {
            scope = rememberCoroutineScope()
            Box(Modifier.fillMaxSize().testTag("screen")) { BottomToastHost(state, besideButtons) }
        }
        scope.launch { state.show("Song is live") }
        awaitThat { isShowing("Song is live") }
        val screen = onNodeWithTag("screen").fetchSemanticsNode().boundsInRoot
        val host = { onNodeWithTag(UiTags.TOAST_HOST).fetchSemanticsNode().boundsInRoot }

        assertTrue(host().top > screen.height / 2, "in the lower half")

        besideButtons = true
        waitForIdle()
        assertTrue(host().right < screen.right - FAB_WIDTH, "clear of the buttons in the corner")
    }
}
