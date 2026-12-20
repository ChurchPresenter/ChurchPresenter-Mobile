package com.church.presenter.churchpresentermobile.viewmodel

import com.church.presenter.churchpresentermobile.testutil.runVmTest
import com.church.presenter.churchpresentermobile.testutil.tearDown
import com.church.presenter.churchpresentermobile.tv.FoundService
import com.church.presenter.churchpresentermobile.tv.TvSource
import com.church.presenter.churchpresentermobile.ui.standalone.tvPickerViewModel
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the phone's picker actually asks of a TV, and what it makes of the answer. */
class TvPickerClientTest {

    private val tv = FoundService("Lobby", "192.168.1.31", 8771)
    private val source = TvSource("Pixel", "192.168.1.20", 8766)

    @Test
    fun `the TV picked is asked to show and then to go home`() = runVmTest {
        val asked = mutableListOf<String>()
        val vm = tvPickerViewModel(
            HttpClient(
                MockEngine { request ->
                    asked += request.url.toString()
                    respond("", HttpStatusCode.NoContent)
                },
            ),
        )
        try {
            vm.send(tv, source)
            assertEquals("Lobby", vm.showingOn.first { it != null })
            vm.stop(tv)
            vm.showingOn.first { it == null }

            assertEquals(listOf("http://192.168.1.31:8771/show", "http://192.168.1.31:8771/home"), asked)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a TV that answers with an error is one that failed`() = runVmTest {
        val vm = tvPickerViewModel(HttpClient(MockEngine { respond("", HttpStatusCode.BadRequest) }))
        try {
            vm.send(tv, source)
            assertEquals("Lobby", vm.failedOn.first { it != null })
        } finally {
            tearDown(vm)
        }
    }
}
