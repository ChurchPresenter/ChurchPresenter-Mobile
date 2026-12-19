package com.church.presenter.churchpresentermobile.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.network.StatusService
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.mockClient
import com.church.presenter.churchpresentermobile.viewmodel.StatusUiState
import com.church.presenter.churchpresentermobile.viewmodel.StatusViewModel
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The status modal in its tablet arrangement.
 *
 * It draws the phone's content in a different place rather than different
 * content, so what these tests guard is that the rearrangement lost nothing:
 * every state the phone has is still there.
 */
@OptIn(ExperimentalTestApi::class)
class ServerStatusTabletTest {

    private fun settings() = AppSettings(InMemorySettingsStorage())

    private fun ComposeUiTest.showModal(vm: StatusViewModel, onDismiss: () -> Unit = {}) = showScreen {
        ServerStatusDialog(
            statusViewModel = vm,
            onDismiss = onDismiss,
            appVersion = APP_VERSION,
            twoPane = true,
            address = "http://h:1/api",
        )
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

    @Test
    fun theFootOfTheModalChecksAgain() = runComposeUiTest {
        var asked = 0
        val vm = StatusViewModel(settings()) {
            asked++
            StatusService(
                baseUrl = it.apiBaseUrl,
                apiKey = it.apiKey,
                deviceId = it.deviceId,
                client = mockClient { respond(healthyDesktop, HttpStatusCode.OK) },
            )
        }
        showModal(vm)
        awaitThat { vm.uiState.value !is StatusUiState.Loading }
        waitForIdle()
        val before = asked

        onNode(hasText("Recheck") and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)

        awaitThat { asked > before }
    }
}
