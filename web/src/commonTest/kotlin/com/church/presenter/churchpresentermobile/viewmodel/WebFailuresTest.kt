package com.church.presenter.churchpresentermobile.viewmodel

import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.network.WsSender
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.runVmTestUnconfined
import com.church.presenter.churchpresentermobile.testutil.tearDown
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What the operator is told when the desktop is slow or fails without saying why. */
class WebFailuresTest {

    private class Silent : Exception()

    private val settings = AppSettings(InMemorySettingsStorage())
    private val approval = CompletableDeferred<Result<Unit>>()
    private val slowDesktop = object : WsSender {
        override suspend fun sendAction(type: String, payloadJson: String, fireAndForget: Boolean) = approval.await()
    }

    @Test
    fun anActionThatFailsWithoutAReasonStillSaysSo() = runVmTestUnconfined {
        val vm = WebViewModel(settings, FakeWsSender().apply { failWith(Silent()) })
        try {
            vm.setUrl("example.org")

            vm.projectPage()
            assertEquals("Failed to project page", vm.message.first { it != null })
            vm.clearMessage()
            vm.addToSchedule()
            assertEquals("Failed to add to schedule", vm.message.first { it != null })
            vm.clearMessage()
            vm.clearScreen()
            assertEquals("Failed to clear", vm.message.first { it != null })
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun aPageIsNotLiveUntilTheDesktopApproves() = runVmTestUnconfined {
        val vm = WebViewModel(settings, slowDesktop)
        try {
            vm.setUrl("example.org")
            vm.projectPage()
            assertNull(vm.liveUrl.value)
            assertNull(vm.message.value)

            approval.complete(Result.success(Unit))

            assertEquals("https://example.org", vm.liveUrl.first { it != null })
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun addingIsNotConfirmedUntilTheDesktopApproves() = runVmTestUnconfined {
        val vm = WebViewModel(settings, slowDesktop)
        try {
            vm.setUrl("example.org")
            vm.addToSchedule()
            assertNull(vm.message.value)

            approval.complete(Result.success(Unit))

            assertEquals("Added to schedule", vm.message.first { it != null })
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun clearingIsNotConfirmedUntilTheDesktopAnswers() = runVmTestUnconfined {
        val vm = WebViewModel(settings, slowDesktop)
        try {
            vm.clearScreen()
            assertNull(vm.message.value)

            approval.complete(Result.success(Unit))

            assertEquals("Cleared", vm.message.first { it != null })
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun savedPagesThatCannotBeReadLeaveTheListEmpty() {
        settings.savedBookmarksJson = "not json"

        assertTrue(WebViewModel(settings, FakeWsSender()).bookmarks.value.isEmpty())
    }

    @Test
    fun aPageWithNoHostIsTitledByItsWholeAddress() = runVmTestUnconfined {
        val sender = FakeWsSender()
        val vm = WebViewModel(settings, sender)
        try {
            vm.setUrl("file:///notes.html")
            vm.addBookmark()
            vm.projectPage()

            assertEquals("file:///notes.html", vm.bookmarks.value.single().title)
            assertTrue("\"websiteTitle\":\"file:///notes.html\"" in sender.lastPayload, sender.lastPayload)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun openingAPageThatIsNotSavedChangesNothing() {
        val vm = WebViewModel(settings, FakeWsSender())
        vm.setUrl("example.org")

        vm.loadBookmark("missing")

        assertEquals("example.org", vm.url.value)
    }
}
