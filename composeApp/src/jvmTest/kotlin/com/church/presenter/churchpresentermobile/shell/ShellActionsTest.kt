package com.church.presenter.churchpresentermobile.shell

import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.AppTab
import com.church.presenter.churchpresentermobile.model.MoreDestination
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.ui.SettingsSection
import com.church.presenter.churchpresentermobile.ui.SetupState
import com.church.presenter.churchpresentermobile.ui.SetupStep
import com.church.presenter.churchpresentermobile.ui.isShowing
import com.church.presenter.churchpresentermobile.ui.showScreen
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What the shell's own buttons do, and what leaving Settings leads to. */
@OptIn(ExperimentalTestApi::class)
class ShellActionsTest {

    private val settings = AppSettings(InMemorySettingsStorage())
    private val app = AppDependencies(settings, MutableStateFlow(AppMode.REMOTE))
    private val navigation = AppNavigation(mutableStateOf(AppTab.SONGS))
    private val shell = ShellState(settings)
    private val setup = SetupState(settings, offersModes = false, showSplash = false)

    @AfterTest
    fun close() = app.desktop.closeClient()

    private fun scope(mode: AppMode = AppMode.REMOTE) = ShellScope(
        app,
        navigation,
        shell,
        DesktopScreens({}, {}, {}, {}, {}, { _, _ -> }),
        WindowShape(useRail = false, twoPane = false, tablet = false),
        mode,
    )

    @Test
    fun theGearOpensSettingsAndTheLiveBarOpensThemOnTheDisplayPage() {
        scope().openSettings()
        assertTrue(navigation.showsSettings)
        assertNull(navigation.settingsSection)

        scope().openDisplaySettings()
        assertEquals(SettingsSection.DISPLAY, navigation.settingsSection)
    }

    @Test
    fun theLiveBarStaysFoldedUntilItIsUnfolded() {
        scope().foldLiveBar()
        assertTrue(shell.liveBarCollapsed && settings.liveBarCollapsed)

        scope().unfoldLiveBar()
        assertFalse(shell.liveBarCollapsed || settings.liveBarCollapsed)
    }

    @Test
    fun closingAToolReturnsToTheLauncher() {
        navigation.openTool(MoreDestination.CANVAS)

        scope().closeTool()

        assertNull(navigation.moreDestination)
        assertEquals(AppTab.MORE, navigation.selectedTab)
    }

    @Test
    fun contactLeavesSettingsForWhereverTheModeKeepsTheForm() {
        navigation.openSettings()
        SettingsActions(scope(), setup).contact()
        assertEquals(MoreDestination.CONTACT, navigation.moreDestination)
        assertFalse(navigation.showsSettings || navigation.showsContact)

        navigation.openSettings()
        SettingsActions(scope(AppMode.CALENDAR), setup).contact()
        assertTrue(navigation.showsContact)
        assertFalse(navigation.showsSettings)
    }

    @Test
    fun aPickedThemeShowsAtOnceAndLeavingWithoutSavingPutsSettingsAway() {
        navigation.openSettings()
        val actions = SettingsActions(scope(), setup)

        actions.themePicked(ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, shell.themeMode)

        actions.dismiss()
        assertTrue(settings.isSetupComplete)
        assertFalse(navigation.showsSettings)
    }

    @Test
    fun onlyASaveBeforeConnectingLeadsOnToConnecting() {
        settings.isConnectSetupDone = true
        navigation.openSettings()
        SettingsActions(scope(), setup).saved()
        assertEquals(1, shell.settingsSaveToken)
        assertTrue(navigation.showsSettings)

        settings.isConnectSetupDone = false
        SettingsActions(scope(), setup).saved()
        assertEquals(2, shell.settingsSaveToken)
        assertFalse(navigation.showsSettings)
        assertEquals(SetupStep.CONNECT_SETUP, setup.step(AppMode.REMOTE))
    }

    @Test
    fun theCanvasGoesLiveOnlyWhereItsModeHasAScreenForIt() {
        listOf(true, false).forEach { there ->
            assertEquals(there, canvasCanGoLive(AppMode.STANDALONE, servesPhotos = there, desktopConnected = !there))
            assertEquals(there, canvasCanGoLive(AppMode.REMOTE, servesPhotos = !there, desktopConnected = there))
        }
        assertFalse(canvasCanGoLive(AppMode.CALENDAR, servesPhotos = true, desktopConnected = true))
    }

    @Test
    fun theTabIsStillOpenWhenTheAppIsRestored() = runComposeUiTest {
        var registry by mutableStateOf(SaveableStateRegistry(restoredValues = null) { true })
        var open by mutableStateOf(true)
        lateinit var restored: AppNavigation
        showScreen {
            CompositionLocalProvider(LocalSaveableStateRegistry provides registry) {
                if (open) {
                    restored = rememberAppNavigation(AppTab.forMode(AppMode.REMOTE))
                    Text("on ${restored.selectedTab}")
                }
            }
        }
        restored.goTo(AppTab.BIBLE)
        waitForIdle()

        val saved = runOnIdle { registry.performSave() }
        open = false
        waitForIdle()
        registry = SaveableStateRegistry(saved) { true }
        open = true
        waitForIdle()

        assertTrue(isShowing("on BIBLE"))
    }
}
