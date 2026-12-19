package com.church.presenter.churchpresentermobile.ui

import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppModeHolder
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Which screen follows which between opening the app and its first tab.
 *
 * A wrong turn here is a church stuck on a screen it has no answer for: asked for a computer it does
 * not have, or asked again on every launch.
 */
class SetupStateTest {

    @AfterTest
    fun forgetTheMode() = AppModeHolder.resetForTest()

    private fun settings(connected: Boolean = false, mode: AppMode? = null) =
        AppSettings(InMemorySettingsStorage()).apply {
            isConnectSetupDone = connected
            if (mode != null) {
                appMode = mode
                isModeChosen = true
            }
        }

    private fun afterSplash(settings: AppSettings, offersModes: Boolean = true) =
        SetupState(settings, offersModes).apply { splashDone() }

    @Test
    fun openingTheAppPlaysTheSplash() {
        assertEquals(SetupStep.SPLASH, SetupState(settings(), offersModes = true).step(AppMode.REMOTE))
    }

    @Test
    fun withoutTheSplashItStartsAtWhateverFollowsIt() {
        val setup = SetupState(settings(connected = true), offersModes = false, showSplash = false)

        assertEquals(SetupStep.STATUS, setup.step(AppMode.REMOTE))
    }

    @Test
    fun aNewDeviceThatCanPresentIsAskedHowItWillBeUsed() {
        assertEquals(SetupStep.MODE_PICKER, afterSplash(settings()).step(AppMode.REMOTE))
    }

    @Test
    fun aNewDeviceThatCannotPresentIsAskedForTheComputerAtOnce() {
        assertEquals(SetupStep.CONNECT_SETUP, afterSplash(settings(), offersModes = false).step(AppMode.REMOTE))
    }

    @Test
    fun aSetUpDeviceGoesStraightToTheStatusCheck() {
        val setup = afterSplash(settings(connected = true, mode = AppMode.REMOTE))

        assertEquals(SetupStep.STATUS, setup.step(AppMode.REMOTE))
    }

    @Test
    fun calendarModeHasNoComputerToAskAbout() {
        assertNull(afterSplash(settings(mode = AppMode.CALENDAR)).step(AppMode.CALENDAR))
    }

    @Test
    fun choosingRemoteIsRememberedAndAsksForTheComputer() {
        val settings = settings()
        val setup = afterSplash(settings)

        setup.modeChosen(AppMode.REMOTE)

        assertTrue(settings.isModeChosen)
        assertEquals(SetupStep.CONNECT_SETUP, setup.step(AppMode.REMOTE))
    }

    @Test
    fun choosingCalendarIsRememberedAndOpensTheApp() {
        val settings = settings()
        val setup = afterSplash(settings)

        setup.modeChosen(AppMode.CALENDAR)

        assertEquals(AppMode.CALENDAR, settings.appMode)
        assertEquals(AppMode.CALENDAR, AppModeHolder.mode.value)
        assertNull(setup.step(AppMode.CALENDAR))
    }

    @Test
    fun finishingConnectSetupIsRememberedAndChecksTheComputer() {
        val settings = settings(mode = AppMode.REMOTE)
        val setup = afterSplash(settings)

        setup.connectDone()

        assertTrue(settings.isConnectSetupDone)
        assertTrue(settings.isSetupComplete)
        assertEquals(SetupStep.STATUS, setup.step(AppMode.REMOTE))
    }

    @Test
    fun leavingTheStatusCheckOpensTheApp() {
        val setup = afterSplash(settings(connected = true, mode = AppMode.REMOTE))

        setup.statusDone()

        assertNull(setup.step(AppMode.REMOTE))
    }

    @Test
    fun switchingModeHidesAStepThatNeedsTheComputer() {
        val checking = afterSplash(settings(connected = true, mode = AppMode.REMOTE))
        val connecting = afterSplash(settings(mode = AppMode.REMOTE))

        assertNull(checking.step(AppMode.STANDALONE))
        assertNull(connecting.step(AppMode.STANDALONE))
    }

    @Test
    fun savingSettingsBeforeSetupWasFinishedAsksForTheComputer() {
        val setup = afterSplash(settings(mode = AppMode.CALENDAR))
        assertFalse(setup.isConnecting)

        setup.askToConnect()

        assertTrue(setup.isConnecting)
        assertEquals(SetupStep.CONNECT_SETUP, setup.step(AppMode.REMOTE))
    }

    @Test
    fun aComputerAlreadySetUpIsNotAskedForAgain() {
        val setup = afterSplash(settings(connected = true, mode = AppMode.REMOTE))

        setup.askToConnect()

        assertNull(setup.step(AppMode.REMOTE))
    }
}
