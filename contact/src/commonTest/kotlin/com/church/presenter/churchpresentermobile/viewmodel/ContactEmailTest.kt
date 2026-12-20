package com.church.presenter.churchpresentermobile.viewmodel

import com.church.presenter.churchpresentermobile.network.ContactReporter
import com.church.presenter.churchpresentermobile.testutil.APP_VERSION
import com.church.presenter.churchpresentermobile.testutil.runVmTest
import com.church.presenter.churchpresentermobile.testutil.tearDown
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Contact us: the email is optional, but one that is given has to be an address the team
 * can write back to — and the form says so when the operator moves on, not while typing.
 */
class ContactEmailTest {

    @Test
    fun noEmailIsFine() {
        assertTrue(isAcceptableContactEmail(""))
        assertTrue(isAcceptableContactEmail("   "))
    }

    @Test
    fun anAddressWithADomainIsAccepted() {
        assertTrue(isAcceptableContactEmail("pastor@church.org"))
        assertTrue(isAcceptableContactEmail(" a.b+c@mail.example.co.uk "))
    }

    @Test
    fun somethingThatIsNotAnAddressIsRejected() {
        listOf("pastor", "pastor@", "@church.org", "pastor@church", "pastor@church.o", "a b@church.org", "a@@b.org")
            .forEach { assertFalse(isAcceptableContactEmail(it), it) }
    }

    @Test
    fun theErrorShowsOnlyAfterLeavingAFilledField() = runVmTest {
        val viewModel = ContactViewModel(APP_VERSION, submit = { _, _ -> ContactReporter.Outcome.Success })
        try {
            viewModel.onEmailFieldLeft()
            assertFalse(viewModel.showEmailError.value)

            viewModel.setEmail("pastor@")
            assertFalse(viewModel.showEmailError.value)
            viewModel.onEmailFieldLeft()
            assertTrue(viewModel.showEmailError.value)
        } finally {
            tearDown(viewModel)
        }
    }

    @Test
    fun aBadAddressHoldsTheMessageBackAndShowsWhy() = runVmTest {
        var sent = 0
        val viewModel = ContactViewModel(APP_VERSION, submit = { _, _ ->
            sent++
            ContactReporter.Outcome.Success
        })
        try {
            viewModel.setName("Ann")
            viewModel.setMessage("Hello")
            viewModel.setEmail("pastor@church")
            assertFalse(viewModel.canSend)

            viewModel.send("error", "network", "slow down")

            assertTrue(viewModel.showEmailError.value)
            assertEquals(SendStatus.Idle, viewModel.status.value)
            assertEquals(0, sent)
        } finally {
            tearDown(viewModel)
        }
    }

    @Test
    fun aGoodAddressLetsTheMessageGo() = runVmTest {
        val viewModel = ContactViewModel(APP_VERSION, submit = { _, _ -> ContactReporter.Outcome.Success })
        try {
            viewModel.setName("Ann")
            viewModel.setMessage("Hello")
            viewModel.setEmail("pastor@church.org")

            assertTrue(viewModel.canSend)
            viewModel.send("error", "network", "slow down")

            assertFalse(viewModel.showEmailError.value)
        } finally {
            tearDown(viewModel)
        }
    }
}
