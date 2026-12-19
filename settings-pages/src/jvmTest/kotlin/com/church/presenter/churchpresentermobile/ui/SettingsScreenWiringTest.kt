package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppModeHolder
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import com.church.presenter.churchpresentermobile.viewmodel.SettingsViewModel
import com.church.presenter.churchpresentermobile.viewmodel.StatusUiState
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The sheet as the app opens it, and what changes under it while it is open. */
@OptIn(ExperimentalTestApi::class)
class SettingsScreenWiringTest {

    /** A closed local port: refused at once, and nothing leaves this machine. */
    private fun nobodyHome(): AppSettings = storedSettings(host = "127.0.0.1", port = 1)

    @AfterTest
    fun leaveNoModeBehind() = AppModeHolder.resetForTest()

    @Composable
    private fun AsTheAppOpensIt(settings: AppSettings, onDismiss: () -> Unit = {}) = SettingsScreen(
        appSettings = settings,
        onDismiss = onDismiss,
        onSaved = {},
        onContact = {},
        appVersion = APP_VERSION,
    )

    private fun ComposeUiTest.pressTheConnectionRow() = onNode(
        hasClickAction() and hasAnyDescendant(hasTestTag(UiTags.SETTINGS_CONNECTION)),
        useUnmergedTree = true,
    ).performSemanticsAction(SemanticsActions.OnClick)

    @Test
    fun theSheetMakesItsOwnViewModelsAndSavesThroughThem() = runComposeUiTest {
        val settings = nobodyHome()
        showScreen { AsTheAppOpensIt(settings) }

        openSection(SettingsSection.DEVICE)
        type(UiTags.SETTINGS_DEVICE_NAME, "Front desk")
        click(UiTags.SETTINGS_SAVE)

        assertEquals("Front desk", settings.customDeviceName)
    }

    @Test
    fun withoutTheAppsHelpTheDiagnosticsOfferNoDeveloperTools() = runComposeUiTest {
        showScreen { AsTheAppOpensIt(nobodyHome()) }

        openSection(SettingsSection.DIAGNOSTICS)

        assertTrue(exists(UiTags.SETTINGS_TELEMETRY))
        assertFalse(exists(UiTags.SETTINGS_TEST_ERROR))
    }

    @Test
    fun theDisplayPageIsWhateverTheAppHandsIn() = runComposeUiTest {
        AppModeHolder.setForTest(AppMode.STANDALONE)
        showScreen { AsTheAppOpensIt(nobodyHome()) }

        openSection(SettingsSection.DISPLAY)

        assertTrue(exists(UiTags.SETTINGS_DISPLAY_SECTION))
    }

    @Test
    fun theConnectionOnDiagnosticsOpensTheServerPage() = runComposeUiTest {
        val settings = storedSettings()
        val status = statusVm(settings)
        showSettings(settings, status = status, section = SettingsSection.DIAGNOSTICS)
        awaitThat { status.uiState.value is StatusUiState.Success }
        waitForIdle()

        pressTheConnectionRow()
        waitForIdle()

        assertTrue(exists(UiTags.SETTINGS_SERVER_SECTION))
    }

    @Test
    fun switchingModeUnderATabletLeavesAPageTheMenuStillOffers() = runComposeUiTest {
        showSettings(storedSettings(), section = SettingsSection.SERVER, twoPane = true)
        assertTrue(exists(UiTags.SETTINGS_SERVER_SECTION))

        AppModeHolder.setForTest(AppMode.CALENDAR)
        waitForIdle()

        // Calendar has no server: the first page it does offer takes its place.
        assertFalse(exists(UiTags.SETTINGS_SERVER_SECTION))
        assertTrue(exists(UiTags.SETTINGS_MODE_SECTION))
    }

    @Test
    fun theSheetFollowsTheViewModelAndLayoutItIsGiven() = runComposeUiTest {
        val first = storedSettings(customDeviceName = "Balcony")
        val second = storedSettings(customDeviceName = "Nursery")
        var settings by mutableStateOf(first)
        var theme by mutableStateOf(ThemeMode.LIGHT)
        var twoPane by mutableStateOf(false)
        val viewModels = mapOf(first to SettingsViewModel(first), second to SettingsViewModel(second))
        val statuses = mapOf(first to statusVm(first), second to statusVm(second))
        setContent {
            AppTheme(themeMode = theme) {
                SettingsScreen(
                    appSettings = settings,
                    onDismiss = {},
                    onSaved = {},
                    onContact = {},
                    appVersion = APP_VERSION,
                    providedViewModel = viewModels[settings],
                    providedStatusViewModel = statuses[settings],
                    twoPane = twoPane,
                    initialSection = SettingsSection.DEVICE,
                )
            }
        }
        waitForIdle()
        assertTrue(isShowing("Balcony"))

        settings = second
        theme = ThemeMode.DARK
        waitForIdle()
        assertTrue(isShowing("Nursery"))
        assertFalse(isShowing("Balcony"))

        twoPane = true
        waitForIdle()
        assertTrue(exists(UiTags.settingsSection(SettingsSection.SERVER.name)))
        assertTrue(isShowing("Nursery"))
    }
}
