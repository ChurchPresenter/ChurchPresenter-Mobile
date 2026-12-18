package com.church.presenter.churchpresentermobile.network

import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * How loudly a failed or dropped connection is reported. A desktop that is simply off is the
 * ordinary case and must not file a crash report on every retry; a first connect that fails for
 * any other reason is a bug worth one; a session that had connected and went away is neither.
 */
class ListenFailureTest {

    private class ConnectException(message: String) : Exception(message)

    private val svc = ServerEventService(AppSettings(InMemorySettingsStorage()), MutableStateFlow(AppMode.REMOTE))

    @Test
    fun `a desktop that is off on the first connect is the expected failure`() {
        assertEquals(
            ListenFailure.EXPECTED_FIRST_CONNECT,
            listenFailureOf(ConnectException("Connection refused"), everConnected = false),
        )
    }

    @Test
    fun `any other failure on the first connect is unexpected`() {
        assertEquals(
            ListenFailure.UNEXPECTED_FIRST_CONNECT,
            listenFailureOf(IllegalStateException("handshake rejected"), everConnected = false),
        )
    }

    @Test
    fun `a failure after the loop had connected is a dropped session, whatever it was`() {
        assertEquals(
            ListenFailure.SESSION_DROPPED,
            listenFailureOf(IllegalStateException("handshake rejected"), everConnected = true),
        )
        assertEquals(
            ListenFailure.SESSION_DROPPED,
            listenFailureOf(ConnectException("Connection refused"), everConnected = true),
        )
    }

    @Test
    fun `each kind of failure is reported without throwing, even one with no message or name`() {
        // The listen loop calls this from its catch block; a throw here would end the loop and the
        // phone would never reconnect.
        val nameless = object : Exception() {}
        for (everConnected in listOf(false, true)) {
            for (e in listOf(nameless, ConnectException("Connection refused"), IllegalStateException("x"))) {
                svc.reportListenFailure(e, everConnected, reconnectDelay = 2_000)
            }
        }
    }
}
