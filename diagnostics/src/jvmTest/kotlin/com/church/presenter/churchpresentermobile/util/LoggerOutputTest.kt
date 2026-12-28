package com.church.presenter.churchpresentermobile.util

import java.io.ByteArrayOutputStream
import java.io.PrintStream
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** What a release build writes, which is nothing, and what a debug build does. */
class LoggerOutputTest {

    @AfterTest
    fun off() {
        Logger.enabled = false
    }

    private fun outputOf(block: () -> Unit): String {
        val console = System.out
        val captured = ByteArrayOutputStream()
        System.setOut(PrintStream(captured, true))
        try {
            block()
        } finally {
            System.setOut(console)
        }
        return captured.toString()
    }

    private fun logBoth() {
        Logger.d("Tag", "a detail")
        Logger.e("Tag", "a failure", IllegalStateException("the cause"))
    }

    @Test
    fun `nothing is written until a debug build turns it on`() {
        assertFalse(Logger.enabled)

        assertEquals("", outputOf(::logBoth))
    }

    @Test
    fun `a debug build writes both levels, and the cause`() {
        Logger.enabled = true

        val output = outputOf(::logBoth)

        assertContains(output, "D/Tag: a detail")
        assertContains(output, "E/Tag: a failure | the cause")
    }
}
