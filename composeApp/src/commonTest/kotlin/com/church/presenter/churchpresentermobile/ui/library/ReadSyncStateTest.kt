package com.church.presenter.churchpresentermobile.ui.library

import com.church.presenter.churchpresentermobile.model.LibrarySyncState
import kotlin.test.Test
import kotlin.test.assertEquals

/** The stored sync state: read back, or "never synced" when it cannot be. */
class ReadSyncStateTest {

    private val day = 86_400_000L

    @Test
    fun aStoredStateIsReadBack() {
        val state = readSyncState("""{"lastSyncEpochMs":1700000000000,"songCount":42}""")

        assertEquals(1_700_000_000_000L, state.lastSyncEpochMs)
    }

    @Test
    fun aStoredStateKeepsItsCount() {
        val state = readSyncState("""{"lastSyncEpochMs":1700000000000,"songCount":42}""")

        assertEquals(42, state.songCount)
    }

    @Test
    fun aTruncatedBlobReadsAsNeverSynced() {
        // Killed mid-write. The tab has to open either way.
        assertEquals(LibrarySyncState.NEVER, readSyncState("{ truncated"))
    }

    @Test
    fun anEmptyBlobReadsAsNeverSynced() {
        assertEquals(LibrarySyncState.NEVER, readSyncState(""))
    }

    @Test
    fun aBlobOfSomethingElseEntirelyReadsAsNeverSynced() {
        assertEquals(LibrarySyncState.NEVER, readSyncState("""["not","a","state"]"""))
    }

    @Test
    fun aBlobFromALaterVersionKeepsWhatItRecognises() {
        // Unknown fields are ignored rather than making the whole thing unreadable.
        val state = readSyncState("""{"lastSyncEpochMs":1700000000000,"somethingNew":true}""")

        assertEquals(1_700_000_000_000L, state.lastSyncEpochMs)
    }

    @Test
    fun aPartialSyncIsRecordedAsPartial() {
        val state = readSyncState("""{"lastSyncEpochMs":1700000000000,"failedCount":3}""")

        assertEquals(true, state.wasPartial)
    }

    @Test
    fun aCleanSyncIsNotPartial() {
        val state = readSyncState("""{"lastSyncEpochMs":1700000000000,"failedCount":0}""")

        assertEquals(false, state.wasPartial)
    }

    @Test
    fun aReadStateFeedsTheBucketDirectly() {
        // The two halves are used together, and a state that reads back wrong
        // would report the wrong age with no other symptom.
        val state = readSyncState("""{"lastSyncEpochMs":$day}""")

        assertEquals(SyncAge.Bucket.DAYS, syncAgeFor(state, day + 3 * day).bucket)
    }
}
