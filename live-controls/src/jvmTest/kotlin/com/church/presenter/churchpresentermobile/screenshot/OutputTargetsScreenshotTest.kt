package com.church.presenter.churchpresentermobile.screenshot

import androidx.compose.runtime.Composable
import com.church.presenter.churchpresentermobile.model.MirroringRoute
import com.church.presenter.churchpresentermobile.present.SinkState
import com.church.presenter.churchpresentermobile.present.SinkStatus
import com.church.presenter.churchpresentermobile.present.sink.CAST_SINK_ID
import com.church.presenter.churchpresentermobile.present.sink.EXTERNAL_DISPLAY_SINK_ID
import com.church.presenter.churchpresentermobile.present.sink.WEB_PAGE_SINK_ID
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
    fun outputTargetsReadyToCast() = screenshot("output-targets__cast-ready") { withCast(SinkState.DETACHED, "Google Cast") }

    @Test
    fun outputTargetsCasting() = screenshot("output-targets__casting") { withCast(SinkState.ATTACHED, "Living room TV") }

    @Test
    fun outputTargetsCastFailed() = screenshot("output-targets__cast-failed") { withCast(SinkState.ERROR, "Google Cast") }

    @Composable
    private fun withCast(state: SinkState, name: String) = OutputTargetsContent(
        sinks = listOf(
            SinkStatus(EXTERNAL_DISPLAY_SINK_ID, "External display", SinkState.ATTACHING),
            SinkStatus(CAST_SINK_ID, name, state),
            SinkStatus(WEB_PAGE_SINK_ID, "Browser screen", SinkState.ATTACHED, detail = "http://192.168.1.50:8080/"),
        ),
        route = MirroringRoute.CAST,
        tvApp = {},
    )

    @Test
    fun outputTargetsEmpty() = screenshot("output-targets__none-available") {
        OutputTargetsContent(sinks = emptyList())
    }
}
