package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import com.church.presenter.churchpresentermobile.App
import com.church.presenter.churchpresentermobile.TabNavigationHandler
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppModeHolder
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.AppTab
import com.church.presenter.churchpresentermobile.shell.AppDependencies
import com.church.presenter.churchpresentermobile.shell.AppNavigation
import com.church.presenter.churchpresentermobile.shell.AppOverlays
import com.church.presenter.churchpresentermobile.shell.DesktopScreens
import com.church.presenter.churchpresentermobile.shell.ShellScope
import com.church.presenter.churchpresentermobile.shell.ShellState
import com.church.presenter.churchpresentermobile.shell.WindowShape
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Starting as a remote for a computer that does not answer, and switching to that mode from Settings.
 *
 * The address is a closed local port: refused at once, and nothing leaves this machine.
 */
@OptIn(ExperimentalTestApi::class)
class RemoteStartTest {

    private val settings = AppSettings(InMemorySettingsStorage()).apply {
        isModeChosen = true
        isConnectSetupDone = true
        host = "127.0.0.1"
        port = 1
    }

    @AfterTest
    fun leaveNoModeBehind() {
        AppModeHolder.resetForTest()
        TabNavigationHandler.consume()
    }

    private fun onPhone(test: ComposeUiTest.() -> Unit) =
        runDesktopComposeUiTest(width = 393, height = 852) { test() }

    private fun ComposeUiTest.showApp() = setContent {
        CompositionLocalProvider(LocalSplashShown provides false) {
            App(appSettings = settings, onLaunchPing = {})
        }
    }

    private fun ComposeUiTest.awaitTag(tag: String) = awaitThat { exists(tag) }

    @Test
    fun aComputerThatDoesNotAnswerIsTriedAgainOnRequest() = onPhone {
        showApp()
        awaitTag(UiTags.STATUS_RETRY)

        click(UiTags.STATUS_RETRY)

        awaitTag(UiTags.STATUS_RETRY)
        assertFalse(exists(UiTags.tab(AppTab.SONGS)), "a failed check does not open the app by itself")
    }

    @Test
    fun theStatusScreenLeadsToSettingsWithTheAppBehindThem() = onPhone {
        showApp()
        awaitTag(UiTags.STATUS_OPEN_SETTINGS)

        click(UiTags.STATUS_OPEN_SETTINGS)
        awaitTag(UiTags.SETTINGS_CANCEL)
        click(UiTags.SETTINGS_CANCEL)

        awaitTag(UiTags.tab(AppTab.SONGS))
        assertFalse(exists(UiTags.STATUS_RETRY))
    }

    @Test
    fun theScheduleDrawerOpensAndClosesWithoutTheComputer() = onPhone {
        showApp()
        awaitTag(UiTags.STATUS_CONTINUE)
        click(UiTags.STATUS_CONTINUE)
        awaitTag(UiTags.tab(AppTab.MORE))
        click(UiTags.tab(AppTab.MORE))

        click(UiTags.HEADER_MENU)
        awaitTag(UiTags.DRAWER_CLOSE)
        click(UiTags.DRAWER_CLOSE)
        waitForIdle()

        assertTrue(exists(UiTags.tab(AppTab.MORE)))
    }

    @Test
    fun switchingModeInSettingsAsksFirstThenChangesTheApp() =
        runDesktopComposeUiTest(width = 1366, height = 900) {
            showApp()
            AppModeHolder.setForTest(AppMode.CALENDAR)
            awaitTag(UiTags.HEADER_SETTINGS)
            assertFalse(exists(UiTags.tab(AppTab.SONGS)))
            click(UiTags.HEADER_SETTINGS)
            awaitTag(UiTags.settingsSection(SettingsSection.MODE.name))
            click(UiTags.settingsSection(SettingsSection.MODE.name))
            val remote = UiTags.settingsMode(settingsModes.indexOf(AppMode.REMOTE))

            click(remote)
            awaitTag(UiTags.MODE_SWITCH_CANCEL)
            click(UiTags.MODE_SWITCH_CANCEL)
            awaitThat { !exists(UiTags.MODE_SWITCH_CANCEL) }
            assertEquals(AppMode.CALENDAR, AppModeHolder.mode.value)

            click(remote)
            awaitTag(UiTags.MODE_SWITCH_CONFIRM)
            click(UiTags.MODE_SWITCH_CONFIRM)
            awaitThat { AppModeHolder.mode.value == AppMode.REMOTE }
        }

    @Test
    fun savingSettingsForTheFirstTimeLeadsOnToConnecting() = onPhone {
        settings.isConnectSetupDone = false
        val setup = SetupState(settings, offersModes = false, showSplash = false)
        val navigation = AppNavigation(mutableStateOf(AppTab.SONGS)).apply { openSettings(SettingsSection.APPEARANCE) }
        val app = AppDependencies(settings, AppModeHolder.mode)
        val nothing = DesktopScreens({}, {}, {}, {}, {}, { _, _ -> })
        val window = WindowShape(useRail = false, twoPane = false, tablet = false)
        showScreen {
            AppOverlays(ShellScope(app, navigation, ShellState(settings), nothing, window, AppMode.REMOTE), setup)
        }
        awaitTag(UiTags.SETTINGS_SAVE)

        click(UiTags.SETTINGS_SAVE)

        awaitThat { !navigation.showsSettings }
        app.desktop.closeClient()
    }
}
