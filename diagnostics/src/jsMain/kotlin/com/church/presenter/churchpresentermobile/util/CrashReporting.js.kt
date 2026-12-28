package com.church.presenter.churchpresentermobile.util

/**
 * The browser build has no Crashlytics: logs and exceptions go to [Logger],
 * and the calls that only shape a crash report (user id, custom keys) have
 * nothing to attach to, so they do nothing.
 */
actual object CrashReporting {
    actual fun init() = Unit
    actual fun setEnabled(enabled: Boolean) = Unit
    actual fun log(message: String) = Logger.d("CrashReporting", message)
    actual fun recordException(throwable: Throwable) =
        Logger.e("CrashReporting", "Non-fatal: ${throwable.message}", throwable)
    actual fun setUserId(userId: String) = Unit
    actual fun setCustomKey(key: String, value: String) = Unit
}
