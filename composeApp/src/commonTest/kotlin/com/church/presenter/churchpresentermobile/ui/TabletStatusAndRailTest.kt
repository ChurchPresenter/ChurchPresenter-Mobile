package com.church.presenter.churchpresentermobile.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.AppTab
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.viewmodel.StatusViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The status modal and the rail in their tablet arrangement.
 *
 * Each draws the phone's content in a different place rather than different
 * content, so what these tests guard is that the rearrangement lost nothing:
 * every control the phone has is still there and still reaches its callback.
 */
@OptIn(ExperimentalTestApi::class)
class TabletStatusAndRailTest {

    private fun settings() = AppSettings(InMemorySettingsStorage())

    // ── The status modal ─────────────────────────────────────────────────

    private fun ComposeUiTest.showModal(vm: StatusViewModel, onDismiss: () -> Unit = {}) = showScreen {
        ServerStatusDialog(statusViewModel = vm, onDismiss = onDismiss, twoPane = true, address = "http://h:1/api")
    }

    @Test
    fun theModalReportsAHealthyDesktopAcrossTheTablet() = runComposeUiTest {
        showModal(statusVm(settings(), body = healthyDesktop))

        awaitThat { exists(UiTags.STATUS_DIALOG_CONNECTED) }
        assertTrue(exists(UiTags.STATUS_DIALOG_PERMISSIONS))
        assertTrue(isShowing("KJV"))
        assertFalse(exists(UiTags.STATUS_DIALOG_WARNINGS))
    }

    @Test
    fun theModalCountsARestrictedDesktopsIssues() = runComposeUiTest {
        showModal(statusVm(settings(), body = restrictedDesktop))

        awaitThat { exists(UiTags.STATUS_DIALOG_WARNINGS) }
        // Five warnings, named by their codes so a reader can quote one.
        assertTrue(isShowing("NoBibles"))
        assertTrue(isShowing("UploadBlocked"))
    }

    @Test
    fun theModalShowsAnOlderDesktopsContentAsNone() = runComposeUiTest {
        showModal(olderDesktopStatusVm(settings()))

        awaitThat { exists(UiTags.STATUS_DIALOG_CONNECTED) }
        assertTrue(isShowing("none"))
    }

    @Test
    fun theModalNamesTheAddressItTriedOnAFailure() = runComposeUiTest {
        showModal(statusVm(settings(), body = NOT_CHURCH_PRESENTER))

        awaitThat { exists(UiTags.STATUS_DIALOG_NOT_CHURCHPRESENTER) }
        assertTrue(isShowing("http://h:1/api"))
    }

    @Test
    fun theModalStillOffersARecheck() = runComposeUiTest {
        showModal(unreachableStatusVm(settings()))

        awaitThat { exists(UiTags.STATUS_DIALOG_ERROR) }
        assertTrue(exists(UiTags.STATUS_DIALOG_RECHECK))
    }

    // ── The rail ─────────────────────────────────────────────────────────

    @Test
    fun theRailsHamburgerOpensTheSchedule() = runComposeUiTest {
        var opened = 0
        showScreen { NavRail(selectedTab = AppTab.SONGS, onTabSelected = {}, onMenu = { opened++ }) }

        click(UiTags.HEADER_MENU)

        assertEquals(1, opened)
    }

    @Test
    fun theRailHasNoHamburgerWithoutADrawerToOpen() = runComposeUiTest {
        showScreen { NavRail(selectedTab = AppTab.SONGS, onTabSelected = {}) }

        assertFalse(exists(UiTags.HEADER_MENU))
    }
}
