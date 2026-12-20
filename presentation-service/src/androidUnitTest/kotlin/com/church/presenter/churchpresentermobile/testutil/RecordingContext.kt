package com.church.presenter.churchpresentermobile.testutil

import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent

/**
 * A [Context] that remembers which services it was asked to start and stop. The part of the app's own
 * test `RecordingContext` this module needs.
 *
 * @param failStarts When true, every attempt to start or stop a service is refused, the way Android 12+
 *   refuses a background foreground-service start.
 */
class RecordingContext(private val failStarts: Boolean = false) : ContextWrapper(null) {

    /** Services asked to start, in order, and how they were asked. */
    val startedServices: MutableList<String> = mutableListOf()

    /** How many times a service was asked to stop. */
    var stopCount: Int = 0
        private set

    override fun getApplicationContext(): Context = this

    override fun startService(service: Intent?): ComponentName? = record("startService")

    override fun startForegroundService(service: Intent?): ComponentName? = record("startForegroundService")

    override fun stopService(name: Intent?): Boolean {
        if (failStarts) error("service not allowed to stop")
        stopCount += 1
        return true
    }

    private fun record(how: String): ComponentName? {
        if (failStarts) error("ForegroundServiceStartNotAllowed")
        startedServices += how
        return null
    }
}
