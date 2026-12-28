package com.church.presenter.churchpresentermobile

import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.util.Logger
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFalse

/** Even a debug build's log is pasted into chats and issues, so no secret may be in it. */
class SecretsStayOutOfTheLogTest {

    @AfterTest
    fun off() {
        Logger.enabled = false
    }

    private fun logOf(block: () -> Unit): String {
        val console = System.out
        val captured = ByteArrayOutputStream()
        System.setOut(PrintStream(captured, true))
        Logger.enabled = true
        try {
            block()
        } finally {
            System.setOut(console)
        }
        return captured.toString()
    }

    @Test
    fun `a connect link is logged without its key`() {
        val settings = AppSettings(InMemorySettingsStorage())

        val log = logOf {
            DeepLinkHandler.handle("churchpresenter://connect?host=10.0.0.5&port=9000&apikey=s3cret", settings)
            DeepLinkHandler.handle("churchpresenter://connect?host=10.0.0.5&port=no&apikey=s3cret", settings)
        }

        assertContains(log, "host=10.0.0.5")
        assertFalse("s3cret" in log, log)
    }

    @Test
    fun `a new device id is not logged`() {
        val settings = AppSettings(InMemorySettingsStorage())
        var id = ""

        val log = logOf { id = settings.deviceId }

        assertFalse(id in log, log)
    }
}
