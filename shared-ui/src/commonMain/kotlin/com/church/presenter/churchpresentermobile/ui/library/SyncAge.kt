package com.church.presenter.churchpresentermobile.ui.library

import com.church.presenter.churchpresentermobile.model.LibrarySyncState

/** How long ago the last sync was, in the terms the library chip and the calendar report. */
data class SyncAge(val bucket: Bucket, val count: Long) {
    enum class Bucket { NEVER, JUST_NOW, MINUTES, HOURS, DAYS }
}

/**
 * Which bucket [state]'s last sync falls into as of [nowMs], and the number to
 * show with it.
 *
 * Coarse on purpose: the operator wants "this morning" or "last week", not a
 * timestamp. A clock that has gone backwards — a device correcting its time, or
 * a sync recorded on another phone — reads as "just now" rather than as a
 * negative age.
 */
fun syncAgeFor(state: LibrarySyncState, nowMs: Long): SyncAge {
    if (!state.hasEverSynced) return SyncAge(SyncAge.Bucket.NEVER, 0L)
    val elapsedMs = (nowMs - state.lastSyncEpochMs).coerceAtLeast(0L)
    return when {
        elapsedMs < MINUTE_MS -> SyncAge(SyncAge.Bucket.JUST_NOW, 0L)
        elapsedMs < HOUR_MS -> SyncAge(SyncAge.Bucket.MINUTES, elapsedMs / MINUTE_MS)
        elapsedMs < DAY_MS -> SyncAge(SyncAge.Bucket.HOURS, elapsedMs / HOUR_MS)
        else -> SyncAge(SyncAge.Bucket.DAYS, elapsedMs / DAY_MS)
    }
}

private const val MINUTE_MS = 60_000L
private const val HOUR_MS = 3_600_000L
private const val DAY_MS = 86_400_000L
