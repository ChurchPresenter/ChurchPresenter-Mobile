package com.church.presenter.churchpresentermobile.screenshot

import androidx.compose.runtime.remember
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppModeHolder
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.network.StatusService
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.mockClient
import com.church.presenter.churchpresentermobile.ui.SettingsScreen
import com.church.presenter.churchpresentermobile.ui.SettingsSection
import com.church.presenter.churchpresentermobile.ui.standalone.DisplaySettingsPage
import com.church.presenter.churchpresentermobile.ui.standalone.StandaloneFixture
import com.church.presenter.churchpresentermobile.viewmodel.SettingsViewModel
import com.church.presenter.churchpresentermobile.viewmodel.StandaloneViewModel
import com.church.presenter.churchpresentermobile.viewmodel.StatusViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/**
 * The Display page inside the settings sheet: the one page the app builds and hands to
 * `:settings-pages`, which photographs all the others.
 */
class DisplayInSettingsScreenshotTest {

    @BeforeTest
    fun standalone() = AppModeHolder.setForTest(AppMode.STANDALONE)

    @AfterTest
    fun leaveNoModeBehind() = AppModeHolder.resetForTest()

    @Test
    fun phone() = display("settings__display", DpSize(393.dp, 852.dp), twoPane = false)

    @Test
    fun tablet() = display("settings-tablet__display", Screenshots.TABLET_SURFACE, twoPane = true)

    private fun display(name: String, surface: DpSize, twoPane: Boolean) =
        screenshot(name = name, width = null, dialog = true, surface = surface) {
            val fixture = remember { StandaloneFixture() }
            val settings = remember { AppSettings(InMemorySettingsStorage()) }
            val display = remember { StandaloneViewModel(fixture.engine, fixture.registry, settings, null) }
            SettingsScreen(
                appSettings = settings,
                onDismiss = {},
                onSaved = {},
                onContact = {},
                appVersion = "jvm",
                providedViewModel = remember { SettingsViewModel(settings) },
                providedStatusViewModel = remember { noDesktop(settings) },
                twoPane = twoPane,
                initialSection = SettingsSection.DISPLAY,
                displayPage = {
                    DisplaySettingsPage(
                        engine = fixture.engine,
                        registry = fixture.registry,
                        settings = settings,
                        photos = null,
                        providedViewModel = display,
                    )
                },
            )
        }

    /** A check that fails at once, so a golden never reaches for the network. */
    private fun noDesktop(settings: AppSettings) = StatusViewModel(settings) {
        StatusService(
            baseUrl = it.apiBaseUrl,
            apiKey = it.apiKey,
            deviceId = it.deviceId,
            client = mockClient { error("no desktop") },
        )
    }
}
