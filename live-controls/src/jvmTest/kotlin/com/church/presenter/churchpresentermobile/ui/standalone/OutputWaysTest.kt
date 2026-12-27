package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.MirroringRoute
import com.church.presenter.churchpresentermobile.present.SinkState
import com.church.presenter.churchpresentermobile.present.SinkStatus
import com.church.presenter.churchpresentermobile.present.sink.CAST_SINK_ID
import com.church.presenter.churchpresentermobile.present.sink.EXTERNAL_DISPLAY_SINK_ID
import com.church.presenter.churchpresentermobile.present.sink.WEB_PAGE_SINK_ID
import com.church.presenter.churchpresentermobile.ui.awaitThat
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.ui.exists
import com.church.presenter.churchpresentermobile.ui.isShowing
import com.church.presenter.churchpresentermobile.ui.showScreen
import com.church.presenter.churchpresentermobile.ui.tagged
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The screens where the phone can cast: one button for the TV, and every other way a line that opens. */
@OptIn(ExperimentalTestApi::class)
class OutputWaysTest {

    private val address = "http://192.168.1.50:8080/"

    private fun cast(state: SinkState, name: String = "Google Cast") = SinkStatus(CAST_SINK_ID, name, state)

    private fun cable(
        state: SinkState = SinkState.ATTACHING,
        name: String = "External display",
        detail: String? = null,
    ) = SinkStatus(EXTERNAL_DISPLAY_SINK_ID, name, state, detail = detail)

    private fun page(state: SinkState = SinkState.ATTACHED, detail: String? = address, viewers: Int = 0) =
        SinkStatus(WEB_PAGE_SINK_ID, "Browser screen", state, detail = detail, clientCount = viewers)

    private fun ComposeUiTest.showWays(
        vararg sinks: SinkStatus,
        route: MirroringRoute = MirroringRoute.CAST,
        tvApp: (@Composable () -> Unit)? = null,
    ) = showScreen { OutputTargetsContent(sinks.toList(), route = route, foregroundOnly = false, tvApp = tvApp) }

    @Test
    fun theOneButtonChoosesATvAndThenStops() = runComposeUiTest {
        val pressed = mutableListOf<String>()
        showScreen { CastTvCard(cast(SinkState.DETACHED), { pressed += "choose" }, { pressed += "stop" }) }

        click(StandaloneTags.CAST_BUTTON)

        assertEquals(listOf("choose"), pressed)
    }

    @Test
    fun whileCastingItNamesTheTvAndTheButtonStopsIt() = runComposeUiTest {
        val pressed = mutableListOf<String>()
        showScreen {
            CastTvCard(cast(SinkState.ATTACHED, "Living room TV"), { pressed += "choose" }, { pressed += "stop" })
        }

        click(StandaloneTags.CAST_BUTTON)

        assertTrue(isShowing("Living room TV"))
        assertEquals(listOf("stop"), pressed)
    }

    @Test
    fun whileItConnectsTheButtonWaits() = runComposeUiTest {
        showScreen { CastTvCard(cast(SinkState.ATTACHING), {}, {}) }

        tagged(StandaloneTags.CAST_BUTTON).assertIsNotEnabled()
    }

    @Test
    fun aFailureKeepsGooglesOwnWordForItOffTheScreen() = runComposeUiTest {
        showWays(cast(SinkState.ERROR).copy(detail = "TIMEOUT"))

        assertFalse(isShowing("TIMEOUT"))
        assertTrue(exists(StandaloneTags.CAST_BUTTON), "it can be tried again")
    }

    @Test
    fun theAddressOpensUnderItsLineAndClosesAgain() = runComposeUiTest {
        showWays(cast(SinkState.DETACHED), page())
        assertFalse(exists(StandaloneTags.sinkUrl(WEB_PAGE_SINK_ID)))

        click(StandaloneTags.sink(WEB_PAGE_SINK_ID))
        awaitThat { exists(StandaloneTags.sinkUrl(WEB_PAGE_SINK_ID)) && isShowing(address) }

        click(StandaloneTags.sink(WEB_PAGE_SINK_ID))
        awaitThat { !exists(StandaloneTags.sinkUrl(WEB_PAGE_SINK_ID)) }
    }

    @Test
    fun someoneWatchingInABrowserStillLeavesTheAddressToOpen() = runComposeUiTest {
        showWays(cast(SinkState.DETACHED), page(viewers = 2))

        click(StandaloneTags.sink(WEB_PAGE_SINK_ID))

        awaitThat { isShowing(address) }
    }

    @Test
    fun aPageThatIsNotServedHasNothingToOpenAndSaysWhatWentWrong() = runComposeUiTest {
        showWays(cast(SinkState.DETACHED), page(SinkState.ERROR, detail = "No free port"))

        assertTrue(isShowing("No free port"))
        assertFalse(exists(StandaloneTags.sinkUrl(WEB_PAGE_SINK_ID)))
    }

    @Test
    fun theMirroringStepsOpenUnderTvNotListed() = runComposeUiTest {
        showWays(cast(SinkState.DETACHED), cable())
        assertFalse(exists(StandaloneTags.OUTPUTS_GUIDANCE))

        click(StandaloneTags.OUTPUTS_NOT_LISTED)

        awaitThat { exists(StandaloneTags.OUTPUTS_GUIDANCE) }
    }

    @Test
    fun aPhoneThatCannotMirrorIsNotOfferedIt() = runComposeUiTest {
        showWays(cast(SinkState.DETACHED), cable(), route = MirroringRoute.NONE)

        assertFalse(exists(StandaloneTags.OUTPUTS_NOT_LISTED))
    }

    @Test
    fun theTvAppOpensUnderItsLine() = runComposeUiTest {
        showWays(cast(SinkState.DETACHED), tvApp = { Text("Lobby TV") })
        assertFalse(isShowing("Lobby TV"))

        click(StandaloneTags.OUTPUTS_TV_APP)

        awaitThat { isShowing("Lobby TV") }
    }

    @Test
    fun aScreenOnTheCableIsNamed() = runComposeUiTest {
        showWays(cast(SinkState.DETACHED), cable(SinkState.ATTACHED, name = "Projector"))

        assertTrue(isShowing("Projector"))
    }

    @Test
    fun aCableThatFailedSaysWhy() = runComposeUiTest {
        showWays(cast(SinkState.DETACHED), cable(SinkState.ERROR, detail = "Display refused"))

        assertTrue(isShowing("Display refused"))
    }

    @Test
    fun withNoCastTheTvAppIsShownOutrightAndTheStepsAreOpen() = runComposeUiTest {
        showWays(page(), cable(), tvApp = { Text("Lobby TV") })

        assertTrue(isShowing("Lobby TV"))
        assertTrue(exists(StandaloneTags.OUTPUTS_GUIDANCE))
        assertTrue(exists(StandaloneTags.sinkUrl(WEB_PAGE_SINK_ID)))
        assertFalse(exists(StandaloneTags.CAST_BUTTON))
    }
}
