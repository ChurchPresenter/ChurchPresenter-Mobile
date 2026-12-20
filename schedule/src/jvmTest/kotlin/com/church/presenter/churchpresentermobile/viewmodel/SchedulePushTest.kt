package com.church.presenter.churchpresentermobile.viewmodel

import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.network.ScheduleService
import com.church.presenter.churchpresentermobile.network.ServerEventService
import com.church.presenter.churchpresentermobile.testutil.FakeDesktop
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.mockClient
import com.church.presenter.churchpresentermobile.testutil.tearDown
import io.ktor.client.engine.mock.respond
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the desktop pushes reaching the schedule, over a real socket to a fake one. */
@OptIn(ExperimentalCoroutinesApi::class)
class SchedulePushTest {

    private val desktop = FakeDesktop()
    private val settings = AppSettings(InMemorySettingsStorage())
    private val events = ServerEventService(settings, MutableStateFlow(AppMode.REMOTE))

    @BeforeTest
    fun useOneThreadAsMain() = Dispatchers.setMain(Dispatchers.Default.limitedParallelism(1))

    @AfterTest
    fun stop() = runBlocking {
        events.closeClient()
        desktop.stop()
        Dispatchers.resetMain()
    }

    private fun live(block: suspend CoroutineScope.() -> Unit) = runBlocking {
        withTimeout(TEST_BUDGET_MS) {
            settings.host = "127.0.0.1"
            settings.port = desktop.start()
            block()
        }
    }

    @Test
    fun theScheduleIsFetchedAgainWhenTheDesktopSaysItChanged() = live {
        val asked = MutableStateFlow(0)
        val client = mockClient {
            asked.value++
            respond("[]")
        }
        val vm = ScheduleViewModel(settings, events) { ScheduleService(it, client) }
        try {
            desktop.awaitReady()
            asked.first { it == 1 }
            vm.isLoading.first { !it }

            desktop.pushes.emit("""{"type":"schedule_updated","payload":""}""")

            assertEquals(2, asked.first { it > 1 })
        } finally {
            tearDown(vm)
        }
    }

    private companion object {
        const val TEST_BUDGET_MS = 20_000L
    }
}
