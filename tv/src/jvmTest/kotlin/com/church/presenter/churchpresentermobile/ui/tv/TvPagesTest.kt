package com.church.presenter.churchpresentermobile.ui.tv

import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.tv.SourceKind
import com.church.presenter.churchpresentermobile.tv.TvSource
import com.church.presenter.churchpresentermobile.ui.awaitThat
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.ui.exists
import com.church.presenter.churchpresentermobile.ui.isShowing
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Which page the TV is on, as a phone asks things of it and signage is or is not to be had. */
@OptIn(ExperimentalTestApi::class)
class TvPagesTest {

    private val settings = AppSettings(InMemorySettingsStorage())
    private val phone = TvSource("Pixel", "127.0.0.1", 1)
    private val desktop = TvSource("Main hall", "127.0.0.1", 2, SourceKind.DESKTOP)
    private var requested by mutableStateOf<TvSource?>(null)
    private var homeRequests by mutableStateOf(0)
    private var offersSignage by mutableStateOf(true)
    private var version by mutableStateOf("1.0")
    private var exit by mutableStateOf<(() -> Unit)?>(null)
    private var taken = 0

    private fun ComposeUiTest.showPages() = setContent {
        TvPages(
            appVersion = version,
            offersSignage = offersSignage,
            slideOutput = slideWords,
            settings = settings,
            requested = requested,
            homeRequests = homeRequests,
            onTaken = {
                taken++
                requested = null
            },
            onExit = exit,
        )
    }

    @Test
    fun aPhoneThatAsksIsShownAtOnceAndRememberedUntilItSaysStop() = runComposeUiTest {
        showPages()

        requested = phone
        awaitThat { exists(TvTags.LIVE) }
        assertEquals(phone, settings.tvLastSource)
        assertEquals(1, taken, "acted on once")

        homeRequests = 1
        awaitThat { exists(TvTags.HOME_LIVE) }
        assertNull(settings.tvLastSource)
    }

    @Test
    fun aComputerThatIsSentHasAnOutputPickedFirst() = runComposeUiTest {
        showPages()

        requested = desktop
        awaitThat { exists(TvTags.NO_OUTPUTS) }

        assertFalse(exists(TvTags.LIVE))
        assertNull(settings.tvLastSource)
    }

    @Test
    fun signageChosenIsRememberedAndAPhoneStillTakesOver() = runComposeUiTest {
        showPages()

        click(TvTags.HOME_SIGNAGE)
        awaitThat { !exists(TvTags.HOME_SIGNAGE) }
        assertTrue(settings.tvSignageOn)
        version = "1.1"
        waitForIdle()

        requested = phone
        awaitThat { exists(TvTags.LIVE) }
        assertFalse(settings.tvSignageOn)
    }

    @Test
    fun aTvThatWasPlayingSignageGoesStraightBackToIt() = runComposeUiTest {
        settings.tvSignageOn = true

        showPages()

        assertFalse(exists(TvTags.HOME_LIVE))
    }

    @Test
    fun withoutSignageTheHomeScreenComesUpInstead() = runComposeUiTest {
        settings.tvSignageOn = true
        offersSignage = false

        showPages()
        assertTrue(exists(TvTags.HOME_LIVE))

        offersSignage = true
        exit = {}
        waitForIdle()
        click(TvTags.HOME_SIGNAGE)
        awaitThat { !exists(TvTags.HOME_SIGNAGE) }
    }

    @Test
    fun theAppStartsOnItsOwnSettingsWhenGivenNone() = runComposeUiTest {
        var version by mutableStateOf("1.0")
        setContent { TvApp(version, isDebugBuild = false, slideOutput = slideWords) }
        assertTrue(exists(TvTags.HOME_LIVE))

        version = "1.1"
        waitForIdle()
        assertTrue(exists(TvTags.HOME_LIVE))
    }

    @Test
    fun signageIsOfferedOnlyWhereItCanPlayAndHasBeenSwitchedOn() {
        assertFalse(signageOffered(supported = false, isDebugBuild = true, flag = true))
        assertFalse(signageOffered(supported = true, isDebugBuild = false, flag = false))
        assertTrue(signageOffered(supported = true, isDebugBuild = true, flag = false))
        assertTrue(signageOffered(supported = true, isDebugBuild = false, flag = true))
    }

    // ── On a phone or tablet used as the screen ──────────────────────────

    @Test
    fun aTelevisionHasNoHeader() = runComposeUiTest {
        showPages()

        assertFalse(exists(TvTags.BACK))
    }

    @Test
    fun theHeadersBackGoesOneStepOutAndFromHomeLeaves() = runComposeUiTest {
        var exits = 0
        exit = { exits++ }
        showPages()

        click(TvTags.HOME_LIVE)
        awaitThat { exists(TvTags.ADDRESS) }
        click(TvTags.BACK)
        awaitThat { exists(TvTags.HOME_LIVE) }
        assertEquals(0, exits)

        click(TvTags.BACK)
        assertEquals(1, exits)
    }

    @Test
    fun backFromAComputersOutputsReturnsToTheList() = runComposeUiTest {
        exit = {}
        showPages()
        requested = desktop
        awaitThat { exists(TvTags.NO_OUTPUTS) }

        click(TvTags.BACK)

        awaitThat { exists(TvTags.ADDRESS) }
    }

    @Test
    fun overASlideTheHeaderGoesAndATouchBringsItBack() = runComposeUiTest {
        mainClock.autoAdvance = false
        setContent {
            AppTheme { TvHeadedPage("Pixel", onBack = {}, filled = true) { Text("A slide") } }
        }
        mainClock.advanceTimeBy(1_000)
        assertTrue(exists(TvTags.BACK))

        mainClock.advanceTimeBy(6_000)
        assertFalse(exists(TvTags.BACK))

        onNodeWithText("A slide").performTouchInput { click() }
        mainClock.advanceTimeBy(1_000)
        assertTrue(exists(TvTags.BACK))
    }

    @Test
    fun theHeaderNamesTheSourceAndItsBackForgetsIt() = runComposeUiTest {
        exit = {}
        showPages()
        requested = phone
        awaitThat { exists(TvTags.LIVE) }
        assertTrue(isShowing("Pixel"))

        click(TvTags.BACK)

        awaitThat { exists(TvTags.ADDRESS) }
        assertNull(settings.tvLastSource)
    }

    @Test
    fun theHeadersBackLeavesSignageForGood() = runComposeUiTest {
        exit = {}
        showPages()
        click(TvTags.HOME_SIGNAGE)
        awaitThat { !exists(TvTags.HOME_SIGNAGE) }

        click(TvTags.BACK)

        awaitThat { exists(TvTags.HOME_SIGNAGE) }
        assertFalse(settings.tvSignageOn)
    }
}
