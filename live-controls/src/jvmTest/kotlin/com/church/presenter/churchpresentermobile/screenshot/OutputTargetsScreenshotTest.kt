package com.church.presenter.churchpresentermobile.screenshot

import androidx.compose.runtime.Composable
import com.church.presenter.churchpresentermobile.model.MirroringRoute
import com.church.presenter.churchpresentermobile.present.SinkState
import com.church.presenter.churchpresentermobile.present.SinkStatus
import com.church.presenter.churchpresentermobile.present.sink.CAST_SINK_ID
import com.church.presenter.churchpresentermobile.present.sink.EXTERNAL_DISPLAY_SINK_ID
import com.church.presenter.churchpresentermobile.present.sink.WEB_PAGE_SINK_ID
import com.church.presenter.churchpresentermobile.ui.standalone.OtherWays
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
    fun outputTargetsReadyToCast() = screenshot("output-targets__cast-ready") {
        withCast(SinkState.DETACHED, "Google Cast")
    }

    @Test
    fun outputTargetsCasting() = screenshot("output-targets__casting") {
        withCast(SinkState.ATTACHED, "Living room TV")
    }

    @Test
    fun outputTargetsCastFailed() = screenshot("output-targets__cast-failed") {
        withCast(SinkState.ERROR, "Google Cast")
    }

    @Test
    fun outputTargetsConnecting() = screenshot("output-targets__cast-connecting") {
        withCast(SinkState.ATTACHING, "Google Cast")
    }

    @Test
    fun otherWaysOpen() = screenshot("other-ways__open") {
        OtherWays(
            sinks = listOf(
                SinkStatus(EXTERNAL_DISPLAY_SINK_ID, "Projector", SinkState.ATTACHED),
                SinkStatus(
                    id = WEB_PAGE_SINK_ID,
                    displayName = "Browser",
                    state = SinkState.ATTACHED,
                    detail = "http://192.168.1.50:8080/",
                    clientCount = 1,
                ),
            ),
            route = MirroringRoute.CAST,
            foregroundOnly = false,
            tvApp = null,
            opened = true,
        )
    }

    @Test
    fun otherWaysFailed() = screenshot("other-ways__failed") {
        OtherWays(
            sinks = listOf(
                SinkStatus(EXTERNAL_DISPLAY_SINK_ID, "External display", SinkState.ERROR, "Display refused"),
                SinkStatus(WEB_PAGE_SINK_ID, "Browser screen", SinkState.ERROR, "No free port"),
            ),
            route = MirroringRoute.CAST,
            foregroundOnly = false,
            tvApp = null,
        )
    }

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
