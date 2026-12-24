package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.action_clear
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The tab as the app shows it, making its own view model. */
@OptIn(ExperimentalTestApi::class)
class WebTabTest {

    private val settings = AppSettings(InMemorySettingsStorage())
    private val sender = FakeWsSender()
    private var pendingUrl by mutableStateOf<String?>(null)

    private fun ComposeUiTest.showTab() = showScreen {
        WebScreen(
            appSettings = settings,
            eventService = sender,
            pendingUrl = pendingUrl,
            onPendingUrlTaken = { pendingUrl = null },
        )
    }

    @Test
    fun aPageTappedInTheScheduleFillsTheAddressButIsNotSent() = runComposeUiTest {
        pendingUrl = "https://example.org/giving"
        showTab()

        awaitThat { isShowing("https://example.org/giving") }
        assertNull(pendingUrl, "the caller is told the address was taken")
        assertTrue(sender.calls.isEmpty(), "opening a page must not put it on the screen")
    }

    @Test
    fun aSecondPageTappedInTheScheduleReplacesTheFirst() = runComposeUiTest {
        pendingUrl = "https://example.org/giving"
        showTab()
        awaitThat { pendingUrl == null }

        pendingUrl = "https://example.org/notes"

        awaitThat { isShowing("https://example.org/notes") }
        assertFalse(isShowing("https://example.org/giving"))
    }

    @Test
    fun theAddressIsClearedFromInsideTheFieldAndTheScreenIsLeftAlone() = runComposeUiTest {
        val clear = hasContentDescription(runBlocking { getString(Res.string.action_clear) })
        showTab()
        onNode(clear).assertDoesNotExist()
        type(UiTags.WEB_URL, "grace.org/giving")

        onNode(clear).performSemanticsAction(SemanticsActions.OnClick)

        awaitThat { !isShowing("grace.org/giving") }
        onNode(clear).assertDoesNotExist()
        assertTrue(sender.calls.isEmpty(), "the desktop is told nothing")
    }

    @Test
    fun aRefusalIsShownAndThenGoes() = runComposeUiTest {
        sender.failWith(IllegalStateException("denied by the operator"))
        showTab()
        type(UiTags.WEB_URL, "example.org")
        click(UiTags.WEB_GO_LIVE)

        awaitThat { isShowing("denied by the operator") }
        awaitThat { !isShowing("denied by the operator") }
    }

    @Test
    fun savedPagesAreThereWhenTheTabOpens() = runComposeUiTest {
        settings.savedBookmarksJson = """[{"id":"b1","title":"Giving","url":"https://example.org/giving"}]"""
        showTab()

        assertTrue(exists(UiTags.bookmark("b1")))
        assertTrue(isShowing("Giving"))
    }

    @Test
    fun aSavedPageWithNoHostShowsItsWholeAddress() = runComposeUiTest {
        settings.savedBookmarksJson = """[{"id":"b1","title":"Notes","url":"file:///notes.html"}]"""
        showTab()

        assertTrue(isShowing("file:///notes.html"))
    }
}
