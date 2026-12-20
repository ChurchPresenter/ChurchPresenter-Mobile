package com.church.presenter.churchpresentermobile.ui.tv

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.Slide
import com.church.presenter.churchpresentermobile.model.SlideBackdrop
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.tv.LiveState
import com.church.presenter.churchpresentermobile.tv.SourceKind
import com.church.presenter.churchpresentermobile.tv.TvSource
import com.church.presenter.churchpresentermobile.ui.awaitThat
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.ui.exists
import com.church.presenter.churchpresentermobile.ui.isShowing
import com.church.presenter.churchpresentermobile.ui.showScreen
import com.church.presenter.churchpresentermobile.ui.textField
import com.church.presenter.churchpresentermobile.ui.type
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * ChurchPresenter on a TV, driven with a remote.
 *
 * What matters on a screen nobody touches during a service: it never goes
 * black for a blip, it says plainly when it is waiting, and it comes back to
 * the same phone after a restart.
 */
@OptIn(ExperimentalTestApi::class)
class TvScreensTest {

    private fun settings() = AppSettings(InMemorySettingsStorage())

    // ── Live ─────────────────────────────────────────────────────────────

    @Test
    fun aBriefDropShowsNoNoticeOverTheSlide() = runComposeUiTest {
        // A phone that blinks off Wi-Fi for a second must not put a message
        // over the sermon slide.
        mainClock.autoAdvance = false
        showScreen { TvLiveContent(LiveState.Lost(Slide(body = "Verse one")), "Pixel", slideWords) }
        mainClock.advanceTimeBy(1_000)

        assertFalse(exists(TvTags.STATUS))
    }

    @Test
    fun aLongerDropSaysItIsReconnecting() = runComposeUiTest {
        mainClock.autoAdvance = false
        showScreen { TvLiveContent(LiveState.Lost(Slide(body = "Verse one")), "Pixel", slideWords) }
        mainClock.advanceTimeBy(3_500)

        assertTrue(exists(TvTags.STATUS))
    }

    @Test
    fun theLiveScreenIsDrawnForEveryState() = runComposeUiTest {
        // No state leaves the TV without its screen — the black backdrop is
        // always there, with the slide or a message on it.
        var current by mutableStateOf<LiveState>(LiveState.Connecting)
        showScreen { TvLiveContent(current, "Pixel", slideWords) }

        listOf(
            LiveState.Connecting,
            LiveState.Showing(Slide(body = "Verse one")),
            LiveState.Ended,
            LiveState.TooNew,
        ).forEach { state ->
            current = state
            waitForIdle()
            assertTrue(exists(TvTags.LIVE), "$state")
        }
    }

    @Test
    fun aTvDrawsTheGradientRatherThanItsOwnCamera() {
        val camera = Slide(body = "Amazing grace", backdrop = SlideBackdrop.CAMERA)
        val black = camera.copy(backdrop = SlideBackdrop.BLACK)

        assertEquals(SlideBackdrop.GRADIENT, camera.withoutCamera().backdrop)
        assertEquals(black, black.withoutCamera())
    }

    // ── Getting to a phone ───────────────────────────────────────────────

    @Test
    fun aFreshTvOpensOnItsHomeScreen() = runComposeUiTest {
        showScreen { TestTvApp(settings()) }

        assertTrue(exists(TvTags.HOME_LIVE))
    }

    @Test
    fun aTvThatWasShowingAPhoneGoesStraightBackToIt() = runComposeUiTest {
        // A lobby TV after a power cut, with nobody there to choose again.
        val settings = settings()
        settings.tvLastSource = TvSource("Pixel", "192.168.1.20", 8766)

        showScreen { TestTvApp(settings) }

        assertTrue(exists(TvTags.LIVE))
        assertFalse(exists(TvTags.HOME_LIVE))
    }

    @Test
    fun aMistypedAddressIsRefusedOnTheSpot() = runComposeUiTest {
        val settings = settings()
        showScreen { TestTvApp(settings) }
        click(TvTags.HOME_LIVE)
        awaitThat { exists(TvTags.ADDRESS) }

        type(TvTags.ADDRESS, "192.168.1.20:port")
        click(TvTags.CONNECT)

        awaitThat { SemanticsProperties.Error in textField(TvTags.ADDRESS).fetchSemanticsNode().config }
        assertNull(settings.tvLastSource)
    }

    @Test
    fun aTypedAddressConnectsAndIsRemembered() = runComposeUiTest {
        val settings = settings()
        showScreen { TestTvApp(settings) }
        click(TvTags.HOME_LIVE)
        awaitThat { exists(TvTags.ADDRESS) }

        type(TvTags.ADDRESS, "192.168.1.20")
        click(TvTags.CONNECT)

        awaitThat { exists(TvTags.LIVE) }
        assertEquals("192.168.1.20", settings.tvLastSource?.host)
    }

    @Test
    fun signageIsShownButCannotBeChosenYet() = runComposeUiTest {
        showScreen { TestTvApp(settings()) }

        assertTrue(exists(TvTags.HOME_SIGNAGE))
    }

    @Test
    fun aDesktopsAddressLeadsToItsOutputsAndIsNotRememberedYet() = runComposeUiTest {
        val settings = settings()
        showScreen { TestTvApp(settings) }
        click(TvTags.HOME_LIVE)
        awaitThat { exists(TvTags.ADDRESS) }

        type(TvTags.ADDRESS, "127.0.0.1:8765")
        click(TvTags.CONNECT)

        awaitThat { !exists(TvTags.ADDRESS) }
        assertFalse(exists(TvTags.LIVE), "an output has to be picked first")
        assertNull(settings.tvLastSource)
    }

    @Test
    fun startingOnBootIsSwitchedOnAndOffFromHome() = runComposeUiTest {
        val settings = settings()
        val before = settings.tvStartOnBoot
        showScreen { TestTvApp(settings) }

        click(TvTags.HOME_BOOT)
        waitForIdle()
        assertEquals(!before, settings.tvStartOnBoot)
        click(TvTags.HOME_BOOT)
        waitForIdle()
        assertEquals(before, settings.tvStartOnBoot)
    }

    @Test
    fun whatTheNetworkHasIsListedAndTheOneChosenIsTheOnePicked() = runComposeUiTest {
        val desktop = TvSource("Main hall", "192.168.1.10", 8765, SourceKind.DESKTOP)
        val phone = TvSource("Pixel", "192.168.1.20", 8766)
        val picked = mutableListOf<TvSource>()
        showScreen { SourceList(listOf(desktop, phone), last = phone, onPick = { picked += it }) }

        click(TvTags.source("Pixel"))
        click(TvTags.source("Main hall"))

        assertEquals(listOf(phone, desktop), picked)
        assertTrue(isShowing("192.168.1.20:8766"), "the last address is ready to connect to again")
    }

    @Test
    fun goOnTheKeyboardConnectsAsTheButtonDoes() = runComposeUiTest {
        val settings = settings()
        showScreen { TestTvApp(settings) }
        click(TvTags.HOME_LIVE)
        awaitThat { exists(TvTags.ADDRESS) }

        type(TvTags.ADDRESS, "127.0.0.1:1")
        textField(TvTags.ADDRESS).performImeAction()

        awaitThat { exists(TvTags.LIVE) }
        assertEquals(1, settings.tvLastSource?.port)
    }
}
