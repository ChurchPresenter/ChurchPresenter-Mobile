package com.church.presenter.churchpresentermobile.network

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The status answers between the ones the server is documented to send. */
class ContactReporterBranchesTest {

    @Test
    fun `a redirect or other unexpected status is a retryable failure`() {
        assertEquals(ContactReporter.Outcome.Failure, ContactReporter.classifyStatus(302))
        assertEquals(ContactReporter.Outcome.Failure, ContactReporter.classifyStatus(204))
    }

    @Test
    fun `an error body with no reason field gives nothing to show`() {
        assertNull(ContactReporter.parseErrorMessage("{}"))
    }
}
