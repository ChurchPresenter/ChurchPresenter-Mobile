package com.church.presenter.churchpresentermobile.screenshot

import com.church.presenter.churchpresentermobile.present.SinkState
import com.church.presenter.churchpresentermobile.present.SinkStatus
import com.church.presenter.churchpresentermobile.ui.standalone.OutputTargetsContent
import kotlin.test.Test

/** Every output the phone can drive, in each state it can be in. */
class OutputTargetsScreenshotTest {

    @Test
    fun outputTargets() = screenshot("output-targets__mixed") {
        OutputTargetsContent(
            sinks = listOf(
                SinkStatus("web", "Web page", SinkState.ATTACHED, detail = "2 viewers", clientCount = 2),
                SinkStatus("cast", "Living room TV", SinkState.ATTACHING),
                SinkStatus("hdmi", "HDMI display", SinkState.DETACHED),
            ),
        )
    }

    @Test
    fun outputTargetsNoneAttached() = screenshot("output-targets__none-attached") {
        OutputTargetsContent(
            sinks = listOf(
                SinkStatus("web", "Web page", SinkState.DETACHED),
                SinkStatus("hdmi", "HDMI display", SinkState.DETACHED),
            ),
        )
    }

    @Test
    fun outputTargetsEmpty() = screenshot("output-targets__none-available") {
        OutputTargetsContent(sinks = emptyList())
    }
}
