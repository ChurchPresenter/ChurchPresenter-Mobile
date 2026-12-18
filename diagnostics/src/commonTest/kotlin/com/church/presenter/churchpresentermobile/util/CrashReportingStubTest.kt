package com.church.presenter.churchpresentermobile.util

import kotlin.test.Test

/**
 * Crash reporting where there is no backend to send to.
 *
 * It is called from the middle of ordinary work -- a failed sync, a dropped connection -- on every
 * target, including the ones with no Crashlytics at all. So the contract that matters is not what it
 * sends but that it never interrupts: a throw here would turn a missing backend into a crash on the
 * surface the operator is using.
 */
class CrashReportingStubTest {

    // ── Crash reporting ──────────────────────────────────────────────────

    @Test
    fun `starting crash reporting on a target without it is harmless`() {
        CrashReporting.init()
    }

    @Test
    fun `switching crash reporting on is harmless`() {
        CrashReporting.setEnabled(true)
    }

    @Test
    fun `switching crash reporting off is harmless`() {
        CrashReporting.setEnabled(false)
    }

    @Test
    fun `leaving a breadcrumb is harmless`() {
        CrashReporting.log("sync started")
    }

    @Test
    fun `leaving an empty breadcrumb is harmless`() {
        CrashReporting.log("")
    }

    @Test
    fun `recording an exception is harmless`() {
        // Called from catch blocks that must not throw again.
        CrashReporting.recordException(IllegalStateException("something went wrong"))
    }

    @Test
    fun `recording an exception with no message is harmless`() {
        CrashReporting.recordException(RuntimeException())
    }

    @Test
    fun `recording a nested exception is harmless`() {
        CrashReporting.recordException(IllegalStateException("outer", RuntimeException("inner")))
    }

    @Test
    fun `naming the user is harmless`() {
        CrashReporting.setUserId("device-1234")
    }

    @Test
    fun `naming an empty user is harmless`() {
        CrashReporting.setUserId("")
    }

    @Test
    fun `setting a custom key is harmless`() {
        CrashReporting.setCustomKey("mode", "standalone")
    }

    @Test
    fun `setting a custom key with an empty value is harmless`() {
        CrashReporting.setCustomKey("mode", "")
    }

    @Test
    fun `reporting before init is harmless`() {
        CrashReporting.log("before anything was set up")
        CrashReporting.recordException(IllegalStateException("early"))
    }
}
