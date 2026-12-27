package com.church.presenter.churchpresentermobile.present.sink

import com.church.presenter.churchpresentermobile.present.OutputSink

/** Stable id of the Google Cast sink within a registry. */
const val CAST_SINK_ID = "google_cast"

/** The channel slides travel on. `cast-receiver/cast.js` listens on the same name. */
const val CAST_SLIDE_CHANNEL = "urn:x-cast:com.church.presenter.slide"

/**
 * Creates the Google Cast sink, or `null` where there is none.
 *
 * Android and iOS, and only in a build that was given a Cast app ID: a TV opens the page registered under
 * that ID, so without one there is nothing to open. It is `cast.app.id` in local.properties, `CAST_APP_ID`
 * in iosApp/Configuration/Cast.xcconfig, or the secret of that name in a store build.
 */
expect fun createCastSink(): OutputSink?

/** Opens the system's list of Cast TVs. The operator's tap asks for it; the sink never does. */
expect fun chooseCastTv()

/** Ends the Cast session and closes the page on the TV. */
expect fun stopCasting()
