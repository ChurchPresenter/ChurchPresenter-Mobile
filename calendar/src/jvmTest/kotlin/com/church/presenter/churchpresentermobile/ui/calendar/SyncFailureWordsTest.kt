package com.church.presenter.churchpresentermobile.ui.calendar

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.calendar.sync.SyncFailReason
import com.church.presenter.churchpresentermobile.calendar.sync.SyncStatus
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.calendar_sync_failed_blocked
import com.church.presenter.churchpresentermobile.strings.calendar_sync_failed_connection
import com.church.presenter.churchpresentermobile.strings.calendar_sync_failed_service
import com.church.presenter.churchpresentermobile.strings.calendar_sync_failed_too_many
import com.church.presenter.churchpresentermobile.strings.calendar_sync_status_failed
import com.church.presenter.churchpresentermobile.ui.showScreen
import com.church.presenter.churchpresentermobile.viewmodel.EnrollFlow
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import kotlin.test.Test

/**
 * What the sync sheet tells the person holding the phone when a round failed: what
 * they can do about it, by why it failed. On the JVM, where the words resolve.
 */
@OptIn(ExperimentalTestApi::class)
class SyncFailureWordsTest {

    private fun words(resource: StringResource, vararg args: Any) = runBlocking { getString(resource, *args) }

    private val noActions = SyncActions(onEnroll = {}, onScanned = {}, onReset = {}, onSyncNow = {}, onLeave = {})

    private fun sheetSays(status: SyncStatus.Failed, expected: String) = runComposeUiTest {
        showScreen { CalendarSyncSheetContent(status, EnrollFlow.Idle, true, noActions, { _, _ -> }) {} }
        onNodeWithText(expected).assertExists("${status.reason}")
    }

    @Test
    fun eachReasonSaysWhatToDoAboutIt() {
        mapOf(
            SyncFailReason.CONNECTION to Res.string.calendar_sync_failed_connection,
            SyncFailReason.TOO_MANY to Res.string.calendar_sync_failed_too_many,
            SyncFailReason.BLOCKED to Res.string.calendar_sync_failed_blocked,
            SyncFailReason.SERVICE to Res.string.calendar_sync_failed_service,
        ).forEach { (reason, advice) -> sheetSays(SyncStatus.Failed("ignored", reason), words(advice)) }
    }

    @Test
    fun anyOtherFailureQuotesTheRelaysOwnWords() {
        sheetSays(SyncStatus.Failed("relay said no"), words(Res.string.calendar_sync_status_failed, "relay said no"))
    }
}
