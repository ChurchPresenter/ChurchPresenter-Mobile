package com.church.presenter.churchpresentermobile.network

import kotlinx.coroutines.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * [apiRunCatching] is [runCatching] except for cancellation: a screen closed mid-request must stop
 * the coroutine, not log a failed request and carry on.
 */
class ApiRunCatchingTest {

    @Test
    fun `a value is a success`() {
        assertEquals(Result.success(42), apiRunCatching { 42 })
    }

    @Test
    fun `an ordinary failure is a failure, not a throw`() {
        val result = apiRunCatching { throw IllegalStateException("refused") }

        assertTrue(result.isFailure)
        assertEquals("refused", result.exceptionOrNull()?.message)
    }

    @Test
    fun `cancellation is rethrown rather than caught`() {
        assertFailsWith<CancellationException> {
            apiRunCatching { throw CancellationException("screen closed") }
        }
    }
}
