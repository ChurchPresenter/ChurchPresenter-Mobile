package com.church.presenter.churchpresentermobile.shell

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.AppTab
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.PushingDesktop
import com.church.presenter.churchpresentermobile.ui.awaitThat
import com.church.presenter.churchpresentermobile.ui.showScreen
import com.church.presenter.churchpresentermobile.viewmodel.StatusUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the app does when the desktop speaks first, over a real socket to a stand-in for it. */
@OptIn(ExperimentalTestApi::class)
class DesktopPushesTest {

    private val desktop = PushingDesktop()
    private val settings = AppSettings(InMemorySettingsStorage())
    private val app = AppDependencies(settings, MutableStateFlow(AppMode.REMOTE))
    private val background = CoroutineScope(Dispatchers.Default)

    @BeforeTest
    fun start() = runBlocking {
        settings.host = "127.0.0.1"
        settings.port = desktop.start()
    }

    @AfterTest
    fun stop() {
        background.cancel()
        app.desktop.closeClient()
        desktop.stop()
    }

    private fun connect() = runBlocking {
        background.launch { app.desktop.listen() }
        withTimeout(CONNECT_BUDGET_MS) { desktop.awaitListener() }
    }

    @Test
    fun eachPushReloadsTheScreenItIsAbout() = runComposeUiTest {
        val navigation = AppNavigation(mutableStateOf(AppTab.SONGS))
        val shell = ShellState(settings)
        val status = DesktopStatus(StatusUiState.Loading, recheck = {}, refreshQuietly = {})
        showScreen {
            desktopScreens(DesktopScreenScope(app, navigation, shell, status, isDemoMode = false, twoPane = false))
        }
        connect()

        mapOf(
            "songs_updated" to "songs",
            "bible_updated" to "bible",
            "presentation_updated" to "presentations",
            "pictures_updated" to "pictures",
        ).forEach { (event, content) ->
            awaitThat { desktop.timesAsked(content) > 0 }
            val before = desktop.timesAsked(content)

            desktop.push(event)

            awaitThat { desktop.timesAsked(content) > before }
        }
    }

    @Test
    fun theFirstConnectionIsReportedOnce() = runComposeUiTest {
        settings.isTelemetryEnabled = true
        val launches = mutableListOf<String>()
        val connections = mutableListOf<String>()
        setContent {
            DesktopConnectionLifecycle(settings, app.desktop, launches::add, connections::add)
        }
        waitForIdle()
        assertEquals(0, connections.size, "nothing has answered yet")

        connect()

        awaitThat { connections.isNotEmpty() }
        assertEquals(launches, connections, "the same install, so the map can match the two")
    }

    private companion object {
        const val CONNECT_BUDGET_MS = 10_000L
    }
}
