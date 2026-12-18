package com.church.presenter.churchpresentermobile.util

/**
 * All Firebase Remote Config parameter keys.
 * Use these constants everywhere instead of raw strings so typos are caught at compile time.
 */
object RemoteConfigKeys {
    const val MAINTENANCE_MODE              = "maintenance_mode"
    const val MIN_APP_VERSION               = "min_app_version"
    const val ANNOUNCEMENT_BANNER           = "announcement_banner"
    const val FEATURE_BIBLE_ENABLED         = "feature_bible_enabled"
    const val FEATURE_SONGS_ENABLED         = "feature_songs_enabled"
    const val FEATURE_PICTURES_ENABLED      = "feature_pictures_enabled"
    const val FEATURE_PRESENTATION_ENABLED  = "feature_presentation_enabled"

    /** Offers Signage on a TV. Turn on once a desktop release knows an Android TV player. */
    const val FEATURE_TV_SIGNAGE            = "feature_tv_signage"

    /** When true the app displays pre-built demo content without making any API calls. */
    const val IS_DEMO_MODE                  = "is_demo_mode"

    /** Where the calendar relay's client key is fetched. Not in the source: set in the Firebase console. */
    const val RELAY_CONFIG_URL              = "relay_config_url"
}

/**
 * Default values for every Remote Config key.
 * Used in [RemoteConfig.init] so the app works before the first successful fetch.
 */
object RemoteConfigDefaults {
    const val MAINTENANCE_MODE              = false
    const val MIN_APP_VERSION               = 1L
    const val ANNOUNCEMENT_BANNER           = ""
    const val FEATURE_BIBLE_ENABLED         = true
    const val FEATURE_SONGS_ENABLED         = true
    const val FEATURE_PICTURES_ENABLED      = true
    const val FEATURE_PRESENTATION_ENABLED  = true
    const val FEATURE_TV_SIGNAGE            = false

    /** Demo mode is off by default. */
    const val IS_DEMO_MODE                  = false

    /** Empty: without the console's value there is no key to fetch, and calendar sync says so. */
    // The relay-config route, built in from the CALENDAR_RELAY_CONFIG_URL secret (generateRelayConfig),
    // so a phone can link before Remote Config has ever arrived -- a fresh install, scanned at once --
    // or on a platform that never delivers it. Remote Config can still point it elsewhere.
    const val RELAY_CONFIG_URL              = BuildRelay.CALENDAR_RELAY_CONFIG_URL

    /** Minimum fetch interval for production builds (seconds). */
    const val FETCH_INTERVAL_PRODUCTION = 3600L

    /** Minimum fetch interval for debug / development builds (seconds). */
    const val FETCH_INTERVAL_DEBUG      = 0L
}
