package com.church.presenter.churchpresentermobile.ui.standalone

/** Names the TV picker's controls for a UI test; see the "tag it" section of AGENT.md. */
internal object TvPickerTags {
    const val TVS_EMPTY = "display:tvs:empty"
    const val TVS_NEED_SOURCE = "display:tvs:needSource"

    /** One TV on the network. */
    fun tv(name: String) = "display:tv:$name"

    fun tvStop(name: String) = "display:tv:$name:stop"

    fun tvFailed(name: String) = "display:tv:$name:failed"
}
