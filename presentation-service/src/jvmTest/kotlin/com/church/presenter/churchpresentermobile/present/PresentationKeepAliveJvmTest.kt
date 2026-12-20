package com.church.presenter.churchpresentermobile.present

import kotlin.test.Test
import kotlin.test.assertTrue

/** A computer does not sleep under the app, so there is nothing to hold awake. */
class PresentationKeepAliveJvmTest {

    @Test
    fun `a computer can be asked to stay awake and nothing goes wrong`() {
        val asked = runCatching {
            PresentationKeepAlive.start("http://192.168.1.5:8766")
            PresentationKeepAlive.show(null)
            PresentationKeepAlive.stop()
        }

        assertTrue(asked.isSuccess)
    }
}
