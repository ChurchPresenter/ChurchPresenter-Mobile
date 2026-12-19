package com.church.presenter.churchpresentermobile.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppModeHolder
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The Mode page, and what the rest of the sheet looks like once the phone is the presenter.
 *
 * The JVM cannot present, so the mode is set with [AppModeHolder.setForTest]. A mode other than
 * remote always offers the Mode page, as the way back out.
 */
@OptIn(ExperimentalTestApi::class)
class SettingsModeTest {

    private val remote = UiTags.settingsMode(settingsModes.indexOf(AppMode.REMOTE))
    private val standalone = UiTags.settingsMode(settingsModes.indexOf(AppMode.STANDALONE))
    private val calendar = UiTags.settingsMode(settingsModes.indexOf(AppMode.CALENDAR))

    @BeforeTest
    fun startStandalone() = AppModeHolder.setForTest(AppMode.STANDALONE)

    @AfterTest
    fun leaveRemote() = AppModeHolder.resetForTest()

    // ── Switching ────────────────────────────────────────────────────────

    @Test
    fun theModePageOffersEveryMode() = runComposeUiTest {
        showSettings(storedSettings(), section = SettingsSection.MODE)

        assertTrue(exists(remote))
        assertTrue(exists(standalone))
        assertTrue(exists(calendar))
    }

    @Test
    fun tappingAnotherModeAsksFirst() = runComposeUiTest {
        // Switching redirects where everything projects; that is not a thing
        // to do on a mis-tap.
        showSettings(storedSettings(), section = SettingsSection.MODE)

        click(remote)

        assertTrue(exists(UiTags.MODE_SWITCH_CONFIRM))
        assertEquals(AppMode.STANDALONE, AppModeHolder.mode.value)
    }

    @Test
    fun tappingTheCurrentModeAsksNothing() = runComposeUiTest {
        showSettings(storedSettings(), section = SettingsSection.MODE)

        click(standalone)

        assertFalse(exists(UiTags.MODE_SWITCH_CONFIRM))
    }

    @Test
    fun confirmingSwitchesTheMode() = runComposeUiTest {
        showSettings(storedSettings(), section = SettingsSection.MODE)

        click(remote)
        click(UiTags.MODE_SWITCH_CONFIRM)

        assertEquals(AppMode.REMOTE, AppModeHolder.mode.value)
        assertFalse(exists(UiTags.MODE_SWITCH_CONFIRM))
    }

    @Test
    fun cancellingKeepsTheMode() = runComposeUiTest {
        showSettings(storedSettings(), section = SettingsSection.MODE)

        click(calendar)
        click(UiTags.MODE_SWITCH_CANCEL)

        assertEquals(AppMode.STANDALONE, AppModeHolder.mode.value)
        assertFalse(exists(UiTags.MODE_SWITCH_CONFIRM))
    }

    @Test
    fun theMenusModeRowOpensTheModePage() = runComposeUiTest {
        showSettings(storedSettings(), section = null)

        openSection(SettingsSection.MODE)

        assertTrue(exists(UiTags.SETTINGS_MODE_SECTION))
    }

    @Test
    fun onATabletTheModeRowLeadsToThePageAndBackAgain() = runComposeUiTest {
        showSettings(storedSettings(), section = SettingsSection.APPEARANCE, twoPane = true)
        assertFalse(exists(UiTags.SETTINGS_MODE_SECTION))

        openSection(SettingsSection.MODE)
        assertTrue(exists(UiTags.SETTINGS_MODE_SECTION))

        openSection(SettingsSection.APPEARANCE)
        assertFalse(exists(UiTags.SETTINGS_MODE_SECTION))
        assertTrue(exists(UiTags.settingsTheme(0)))
    }

    // ── The sheet once the phone is the presenter ────────────────────────

    @Test
    fun standaloneOffersTheComputerNotTheServer() = runComposeUiTest {
        // The address means something different in each mode: a server to
        // drive, or a computer to copy songs from. Never both.
        showSettings(storedSettings(), section = null)

        assertTrue(exists(UiTags.settingsSection(SettingsSection.COMPUTER.name)))
        assertFalse(exists(UiTags.settingsSection(SettingsSection.SERVER.name)))
        assertFalse(exists(UiTags.settingsSection(SettingsSection.DEVICE.name)))
    }

    @Test
    fun standaloneHasNoConnectionToReport() = runComposeUiTest {
        // There is no desktop, so "unreachable" would be a false alarm.
        showSettings(storedSettings(), section = null)

        assertFalse(exists(UiTags.SETTINGS_CONNECTION))
    }

    @Test
    fun standaloneComputerPageHasTheAddress() = runComposeUiTest {
        showSettings(storedSettings(), section = SettingsSection.COMPUTER)

        assertTrue(exists(UiTags.SETTINGS_COMPUTER_SECTION))
        assertFalse(exists(UiTags.SETTINGS_SERVER_SECTION))
        assertFalse(exists(UiTags.SETTINGS_CHECK_STATUS))
    }

    @Test
    fun standaloneDiagnosticsKeepsTheSwitchAndDropsTheConnection() = runComposeUiTest {
        showSettings(storedSettings(), section = SettingsSection.DIAGNOSTICS)

        assertTrue(exists(UiTags.SETTINGS_TELEMETRY))
        assertFalse(exists(UiTags.SETTINGS_CONNECTION))
    }

    @Test
    fun standaloneAboutNamesNoServerVersion() = runComposeUiTest {
        showSettings(storedSettings(), section = SettingsSection.ABOUT)

        assertTrue(exists(UiTags.SETTINGS_CONTACT))
        assertFalse(isShowing("1.4.2"))
    }

    @Test
    fun calendarModeHasNoAddressPageAtAll() = runComposeUiTest {
        AppModeHolder.setForTest(AppMode.CALENDAR)
        showSettings(storedSettings(), section = null)

        assertTrue(exists(UiTags.settingsSection(SettingsSection.MODE.name)))
        assertFalse(exists(UiTags.settingsSection(SettingsSection.COMPUTER.name)))
        assertFalse(exists(UiTags.settingsSection(SettingsSection.SERVER.name)))
        assertFalse(exists(UiTags.settingsSection(SettingsSection.DISPLAY.name)))
    }
}
