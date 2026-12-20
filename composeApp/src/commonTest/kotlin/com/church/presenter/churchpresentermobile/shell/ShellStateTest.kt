package com.church.presenter.churchpresentermobile.shell

import androidx.compose.runtime.mutableStateOf
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.AppTab
import com.church.presenter.churchpresentermobile.model.DevicePermissions
import com.church.presenter.churchpresentermobile.model.MoreDestination
import com.church.presenter.churchpresentermobile.model.ServerStatus
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.viewmodel.StatusUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ShellStateTest {

    private val settings = AppSettings(InMemorySettingsStorage())

    @Test
    fun foldingTheLiveBarIsRememberedForNextTime() {
        ShellState(settings).collapseLiveBar(true)
        assertTrue(ShellState(settings).liveBarCollapsed)

        ShellState(settings).collapseLiveBar(false)
        assertFalse(ShellState(settings).liveBarCollapsed)
    }

    @Test
    fun savingSettingsAndChangingTheScheduleReloadSeparately() {
        val shell = ShellState(settings)
        shell.settingsSaved()
        shell.settingsSaved()
        shell.scheduleChanged()

        assertEquals(2, shell.settingsSaveToken)
        assertEquals(1, shell.scheduleRefreshToken)
    }

    @Test
    fun uploadsWaitForTheDesktopToAllowThem() {
        assertFalse(status(StatusUiState.Loading).canUploadFiles)
        val refused = ServerStatus(permissions = DevicePermissions(canUploadFiles = false))
        assertFalse(status(StatusUiState.Success(refused, emptyList())).canUploadFiles)

        val granted = ServerStatus(permissions = DevicePermissions(canUploadFiles = true, maxMediaUploadMb = 50))
        val allowed = status(StatusUiState.Success(granted, emptyList()))

        assertTrue(allowed.canUploadFiles)
        assertEquals(50, allowed.maxMediaUploadMb)
    }

    @Test
    fun theCanvasOpensOnlyOnATablet() {
        val navigation = AppNavigation(mutableStateOf(AppTab.MORE))
        navigation.moreDestination = MoreDestination.CANVAS
        val tablet = WindowShape(useRail = true, twoPane = true, tablet = true)

        assertTrue(canvasIsOpen(navigation, tablet))
        assertFalse(canvasIsOpen(navigation, tablet.copy(tablet = false)))
        navigation.goTo(AppTab.SONGS)
        assertFalse(canvasIsOpen(navigation, tablet))
    }

    private fun status(state: StatusUiState) = DesktopStatus(state, recheck = {}, refreshQuietly = {})
}
