package com.church.presenter.churchpresentermobile.util

import android.content.Context

private var applicationContext: Context? = null

/**
 * Stores the application [Context] for the code that has no other way to reach one: crash
 * reporting, the device name, opening a URL, the settings store. Called once from
 * `MainActivity.onCreate` (through `initSettingsContext`), before anything reads it.
 */
fun initAppContext(context: Context) {
    applicationContext = context.applicationContext
}

/** The application [Context], or null before [initAppContext] has been called. */
fun appContext(): Context? = applicationContext
