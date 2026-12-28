package com.church.presenter.churchpresentermobile.util

import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings

actual object RemoteConfig {

    private const val TAG = "RemoteConfig"

    /** Keeps a failure breadcrumb short — Crashlytics logs are size-limited. */
    private const val BREADCRUMB_MAX = 200

    /**
     * Null when the default FirebaseApp was never initialised in this process.
     * `FirebaseInitProvider` normally does that before any Activity, but it can
     * be skipped — a process started in restricted backup/restore mode runs no
     * content providers — and `getInstance()` then throws IllegalStateException
     * from MainActivity.onCreate. Remote Config is optional: without it the app
     * runs on its compiled-in defaults, exactly as it does offline. Analytics
     * and CrashReporting guard their Firebase handles the same way.
     */
    private val rc: FirebaseRemoteConfig? by lazy {
        runCatching { FirebaseRemoteConfig.getInstance() }
            .onFailure { Logger.e(TAG, "Firebase unavailable — using defaults", it) }
            .getOrNull()
    }

    actual fun init(defaults: Map<String, Any>, fetchIntervalSeconds: Long) {
        val config = rc ?: return
        val settings = FirebaseRemoteConfigSettings.Builder()
            .setMinimumFetchIntervalInSeconds(fetchIntervalSeconds)
            .build()
        config.setConfigSettingsAsync(settings)
        if (defaults.isNotEmpty()) {
            config.setDefaultsAsync(defaults)
        }
    }

    actual fun fetchAndActivate(onComplete: (activated: Boolean) -> Unit) {
        val config = rc ?: return onComplete(false)
        config.fetchAndActivate()
            .addOnSuccessListener { activated ->
                Logger.d(TAG, "fetchAndActivate — activated=$activated")
                onComplete(activated)
            }
            .addOnFailureListener { e ->
                // A fetch failure is an expected transient condition (server 504,
                // throttled, device offline). Firebase falls back to cached/default
                // values and the app keeps working, so log a breadcrumb but don't
                // report it as a non-fatal — it would be pure noise.
                Logger.e("RemoteConfig", "fetchAndActivate failed", e)
                CrashReporting.log(
                    "RemoteConfig fetchAndActivate failed (${e::class.simpleName}): ${e.message?.take(BREADCRUMB_MAX)}",
                )
                onComplete(false)
            }
    }

    actual fun getString(key: String, default: String): String =
        rc?.getString(key).orEmpty().ifEmpty { default }

    actual fun getBoolean(key: String, default: Boolean): Boolean =
        rc?.getBoolean(key) ?: default

    actual fun getLong(key: String, default: Long): Long =
        rc?.getLong(key) ?: default
}
