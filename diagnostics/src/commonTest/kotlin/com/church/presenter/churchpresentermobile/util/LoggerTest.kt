package com.church.presenter.churchpresentermobile.util

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/**
 * The logger is called from everywhere, including catch blocks; the one thing it must never do is
 * throw, or a failure being logged becomes a crash.
 */
class LoggerTest {

    @BeforeTest
    fun on() {
        Logger.enabled = true
    }

    @AfterTest
    fun off() {
        Logger.enabled = false
    }

    @Test
    fun `a debug line is harmless`() {
        Logger.d("Tag", "message")
    }

    @Test
    fun `an error without a cause is harmless`() {
        Logger.e("Tag", "message", null)
    }

    @Test
    fun `an error with a cause is harmless`() {
        Logger.e("Tag", "message", IllegalStateException("cause"))
    }

    @Test
    fun `an error whose cause has no message is harmless`() {
        Logger.e("Tag", "message", RuntimeException())
    }
}
