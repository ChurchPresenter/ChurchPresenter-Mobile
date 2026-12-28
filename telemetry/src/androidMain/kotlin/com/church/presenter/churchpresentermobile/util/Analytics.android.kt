package com.church.presenter.churchpresentermobile.util

import android.os.Bundle
import com.google.firebase.Firebase
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.analytics
import com.google.firebase.inappmessaging.FirebaseInAppMessaging

actual object Analytics {

    /** Firebase's default session timeout — 30 minutes. */
    private const val SESSION_TIMEOUT_MS = 1_800_000L

    /** Longest event-parameter value Firebase Analytics accepts. */
    private const val MAX_PARAM_VALUE_LENGTH = 100

    private var handle: FirebaseAnalytics? = null
    private var resolved = false

    // Nullable + guarded: Firebase isn't available on a bare JVM (unit tests) or before
    // FirebaseApp is initialised — analytics must never crash the caller. Resolved
    // once, then remembered, however it turned out.
    private val fa: FirebaseAnalytics?
        get() {
            if (!resolved) {
                handle = runCatching { Firebase.analytics }.getOrNull()
                resolved = true
            }
            return handle
        }

    /**
     * Supplies the handle directly instead of looking Firebase up.
     *
     * `internal` purely so the calls below can be checked without an emulator —
     * see the seam guidance in AGENT.md. Passing null puts it back to unresolved,
     * so the ordinary Firebase lookup happens again on the next call — which is
     * what every test that is not about analytics should leave behind.
     */
    internal fun useHandle(analytics: FirebaseAnalytics?) {
        handle = analytics
        resolved = analytics != null
    }

    /** Leaves collection as it is: whether to collect is the operator's choice, through [setEnabled]. */
    actual fun init() {
        runCatching {
            // Disable automatic Activity-class screen reporting so only our
            // manual logScreenView() calls appear in "Pages and screens".
            fa?.setSessionTimeoutDuration(SESSION_TIMEOUT_MS)
            fa?.setDefaultEventParameters(null)
        }
    }

    actual fun setEnabled(enabled: Boolean) {
        runCatching { fa?.setAnalyticsCollectionEnabled(enabled) }
        runCatching { setInAppMessagingEnabled(enabled) }
    }

    /**
     * In-app messaging collects on its own, whatever analytics is told: it sends the installation id
     * to fetch campaigns, and reports the ones it shows. Both calls are needed, as a campaign fetched
     * earlier is still shown when only collection is off.
     */
    private fun setInAppMessagingEnabled(enabled: Boolean) {
        val messaging = FirebaseInAppMessaging.getInstance()
        messaging.setAutomaticDataCollectionEnabled(enabled)
        messaging.setMessagesSuppressed(!enabled)
    }

    actual fun logEvent(name: String, params: Map<String, String>) {
        runCatching {
            val bundle = Bundle()
            params.forEach { (k, v) -> bundle.putString(k, v.take(MAX_PARAM_VALUE_LENGTH)) }
            fa?.logEvent(name, bundle)
        }
        Logger.d("Analytics", "logEvent: $name $params")
    }

    actual fun logScreenView(screenName: String) {
        runCatching {
            val bundle = Bundle().apply {
                putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
                putString(FirebaseAnalytics.Param.SCREEN_CLASS, screenName)
            }
            fa?.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle)
        }
        Logger.d("Analytics", "screenView: $screenName")
    }
}
