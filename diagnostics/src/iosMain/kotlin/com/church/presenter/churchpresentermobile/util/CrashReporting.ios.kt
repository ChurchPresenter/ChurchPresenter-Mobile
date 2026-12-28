package com.church.presenter.churchpresentermobile.util

/**
 * iOS actual — delegates to [IosCrashlyticsReporterBridge.reporter] which is
 * set from Swift (AppDelegate) using the native FirebaseCrashlytics SDK.
 *
 * When the bridge is not yet set (e.g. during unit tests) all calls fall back
 * to [Logger] so nothing crashes.
 *
 * Firebase Crashlytics is auto-started by FirebaseApp.configure() in iOSApp.swift,
 * so no explicit init() call is needed on this side.
 */
actual object CrashReporting {

    private const val TAG = "Crashlytics"

    /** Longest stack trace handed to the Swift bridge, in characters. */
    private const val MAX_STACK_TRACE_CHARS = 4_000

    actual fun init() {
        // Crashlytics auto-starts after FirebaseApp.configure() in iOSApp.swift
    }

    actual fun setEnabled(enabled: Boolean) {
        IosCrashlyticsReporterBridge.reporter?.setEnabled(enabled)
    }

    actual fun log(message: String) {
        IosCrashlyticsReporterBridge.reporter?.log(message)
            ?: Logger.d(TAG, message)
    }

    actual fun recordException(throwable: Throwable) {
        val bridge = IosCrashlyticsReporterBridge.reporter
        if (bridge != null) {
            bridge.recordError(
                message = throwable.message ?: "Unknown error",
                type = throwable::class.simpleName ?: "Throwable",
                stackTrace = throwable.stackTraceToString().take(MAX_STACK_TRACE_CHARS),
            )
        } else {
            Logger.e(TAG, "Non-fatal: ${throwable.message}", throwable)
        }
    }

    actual fun setUserId(userId: String) {
        IosCrashlyticsReporterBridge.reporter?.setUserId(userId)
            ?: Logger.d(TAG, "userId=$userId")
    }

    actual fun setCustomKey(key: String, value: String) {
        IosCrashlyticsReporterBridge.reporter?.setCustomKey(key, value)
    }
}
