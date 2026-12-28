package com.church.presenter.churchpresentermobile.util

/**
 * The browser build has no Firebase, so there is nothing to start or switch
 * off — events go to [Logger] instead, whose console output is where a developer
 * running the web target will look for them.
 */
actual object Analytics {
    actual fun init() = Unit
    actual fun setEnabled(enabled: Boolean) = Unit
    actual fun logEvent(name: String, params: Map<String, String>) {
        Logger.d("Analytics", "$name $params")
    }
    actual fun logScreenView(screenName: String) {
        Logger.d("Analytics", "screenView: $screenName")
    }
}
