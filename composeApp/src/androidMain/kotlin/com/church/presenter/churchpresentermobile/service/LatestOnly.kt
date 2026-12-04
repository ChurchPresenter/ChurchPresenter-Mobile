package com.church.presenter.churchpresentermobile.service

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Runs slow work on [scope] and hands the result back through [onMain], keeping
 * only the newest request.
 *
 * Built for the presenting notification: drawing a slide as its picture lays the
 * words out several times over to auto-fit them, and done on the main thread for
 * every slide change it froze the app into an ANR. Flipping through a song asks
 * for many pictures in quick succession, and only the last one matters — so a
 * request still drawing when a newer one arrives is cancelled, and a result that
 * finished anyway is dropped on delivery rather than posted over the newer one.
 *
 * [submit] and [cancel] must be called from the thread [onMain] delivers on; the
 * generation count is not otherwise guarded. `internal` so the ordering can be
 * tested on virtual time.
 */
internal class LatestOnly(
    private val scope: CoroutineScope,
    private val onMain: (() -> Unit) -> Unit,
) {
    private var generation = 0
    private var pending: Job? = null

    fun <T> submit(work: () -> T, deliver: (T) -> Unit) {
        val mine = ++generation
        pending?.cancel()
        pending = scope.launch {
            val result = work()
            onMain { if (mine == generation) deliver(result) }
        }
    }

    /** Drops whatever is drawing or waiting to be delivered. */
    fun cancel() {
        generation++
        pending?.cancel()
        pending = null
    }
}
