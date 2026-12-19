package com.church.presenter.churchpresentermobile.ui.calendar

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.calendar.sync.SyncStatus
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.calendar_sync_line_failed
import com.church.presenter.churchpresentermobile.strings.calendar_sync_line_stopped
import com.church.presenter.churchpresentermobile.strings.calendar_sync_next_in
import com.church.presenter.churchpresentermobile.strings.calendar_sync_next_soon
import com.church.presenter.churchpresentermobile.strings.calendar_sync_retry_in
import com.church.presenter.churchpresentermobile.strings.calendar_sync_retry_soon
import com.church.presenter.churchpresentermobile.strings.calendar_sync_status_syncing
import com.church.presenter.churchpresentermobile.strings.sync_days_ago
import com.church.presenter.churchpresentermobile.strings.sync_hours_ago
import com.church.presenter.churchpresentermobile.strings.sync_just_now
import com.church.presenter.churchpresentermobile.strings.sync_minutes_ago
import com.church.presenter.churchpresentermobile.strings.sync_never
import com.church.presenter.churchpresentermobile.ui.showScreen
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * The words the calendar headers' sync line puts together, for every state it can be
 * in. `SyncStatusLineTest` checks the arithmetic; this checks what the operator reads.
 * On the JVM because the line's words are string resources, which the wasm runtime leaves empty.
 */
@OptIn(ExperimentalTestApi::class)
class SyncStatusLineWordsTest {

    private val now = Instant.parse("2026-03-25T10:00:00Z")

    private fun words(resource: StringResource, vararg args: Any) = runBlocking { getString(resource, *args) }

    private fun synced(ago: Duration) = SyncStatus.Synced((now - ago).toString(), 0, 0)

    private fun lineFor(status: SyncStatus, nextIn: Duration? = null): String? {
        var shown: String? = null
        runComposeUiTest {
            showScreen { SyncStatusLine(CalendarSyncView(status, nextIn?.let { now + it }, now)) }
            shown = onAllNodes(hasTestTag(CalendarTags.SYNC_LINE)).fetchSemanticsNodes().singleOrNull()
                ?.let { node -> node.config.getOrNull(SemanticsProperties.Text) }
                ?.joinToString("")
        }
        return shown
    }

    @Test
    fun aRoundUnderWaySaysSoAndNothingMore() {
        assertEquals(words(Res.string.calendar_sync_status_syncing), lineFor(SyncStatus.Syncing, nextIn = 5.minutes))
    }

    @Test
    fun eachAgeOfTheLastRoundReadsInItsOwnUnit() {
        assertEquals(words(Res.string.sync_just_now), lineFor(synced(10.seconds)))
        assertEquals(words(Res.string.sync_minutes_ago, "5"), lineFor(synced(5.minutes)))
        assertEquals(words(Res.string.sync_hours_ago, "3"), lineFor(synced(3.hours)))
        assertEquals(words(Res.string.sync_days_ago, "2"), lineFor(synced(2.days)))
        assertEquals(
            words(Res.string.sync_never),
            lineFor(SyncStatus.Synced("1970-01-01T00:00:00Z", 0, 0)),
            "a stamp of nothing reads as never synced",
        )
    }

    @Test
    fun theNextRoundFollowsTheAge() {
        val ago = words(Res.string.sync_minutes_ago, "5")
        assertEquals("$ago · ${words(Res.string.calendar_sync_next_in, "10")}", lineFor(synced(5.minutes), 10.minutes))
        assertEquals("$ago · ${words(Res.string.calendar_sync_next_soon)}", lineFor(synced(5.minutes), 20.seconds))
    }

    @Test
    fun aFailedRoundSaysWhenItTriesAgain() {
        val failed = words(Res.string.calendar_sync_line_failed)
        val retryIn = words(Res.string.calendar_sync_retry_in, "4")
        val retrySoon = words(Res.string.calendar_sync_retry_soon)
        assertEquals("$failed · $retryIn", lineFor(SyncStatus.Failed("x"), 4.minutes))
        assertEquals("$failed · $retrySoon", lineFor(SyncStatus.Failed("x"), 5.seconds))
        assertEquals(failed, lineFor(SyncStatus.Failed("x")))
    }

    @Test
    fun aPhoneTheRelayRefusesSaysSyncHasStopped() {
        assertEquals(words(Res.string.calendar_sync_line_stopped), lineFor(SyncStatus.Unauthorized))
        assertEquals(words(Res.string.calendar_sync_line_stopped), lineFor(SyncStatus.CodeExpired))
    }

    @Test
    fun withNothingToSayThereIsNoLine() {
        assertEquals(null, lineFor(SyncStatus.NotEnrolled))
        assertEquals(null, lineFor(SyncStatus.Synced("not a time", 0, 0)))
    }

    @Test
    fun pressingTheLineOpensTheSyncSheet() = runComposeUiTest {
        var opened = 0
        showScreen { SyncStatusLine(CalendarSyncView(SyncStatus.Syncing, null, now), onClick = { opened++ }) }
        val syncing = words(Res.string.calendar_sync_status_syncing)
        onNode(hasTestTag(CalendarTags.SYNC_LINE) and hasText(syncing)).performClick()
        assertEquals(1, opened)
    }
}
