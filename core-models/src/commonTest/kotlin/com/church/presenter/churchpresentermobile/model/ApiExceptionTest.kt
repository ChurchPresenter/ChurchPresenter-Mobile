package com.church.presenter.churchpresentermobile.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** What a refused request says, which ends up in a toast and in the logs. */
class ApiExceptionTest {

    @Test
    fun `a refusal with a reason names both the status and the reason`() {
        val e = ApiException(403, "device blocked")

        assertEquals(403, e.httpStatus)
        assertEquals("device blocked", e.reason)
        assertEquals("HTTP 403: device blocked", e.message)
    }

    @Test
    fun `a refusal with no body says only the status — with no dangling colon`() {
        val e = ApiException(500)

        assertNull(e.reason)
        assertEquals("HTTP 500", e.message)
    }
}
