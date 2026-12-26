package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.network.QAService
import com.church.presenter.churchpresentermobile.network.ServerEventService
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The Q&A tab around the board: what it shows before the questions arrive, and
 * what it shows when they never do.
 *
 * The board itself is covered in [QABoardTest] and [QAActionsTest], composed
 * directly. What only exists here is the wrapper — the spinner, the failure
 * message, the retry that has to actually ask again, and the password form shown
 * when the desktop guards its questions with one.
 */
@OptIn(ExperimentalTestApi::class)
class QAAdminScreenTest {

    private val statusJson =
        """{"sessionActive":true,"displayedQuestionId":"","votingEnabled":false}"""

    private val questionsJson = """
        [{"id":"q1","text":"Why is the sky blue?","submitterName":"Sam",
          "timestamp":1000,"status":"PENDING","upvotes":2}]
    """.trimIndent()

    /** The desktop's Q&A endpoints, and how often each was asked. */
    private class FakeQaDesktop(
        var status: HttpStatusCode = HttpStatusCode.OK,
        var statusBody: String,
        var questionsBody: String,
        /** Its Q&A password, or null when it has none. */
        val password: String? = null,
    ) {
        val requests = mutableListOf<String>()

        fun client() = HttpClient(
            MockEngine { request ->
                val path = request.url.encodedPath
                requests += path
                if (status != HttpStatusCode.OK) {
                    respond("nope", status)
                } else if (password != null && request.headers["X-QA-Password"] != password) {
                    respond("nope", HttpStatusCode.Unauthorized)
                } else if (path.endsWith("/status")) {
                    respond(statusBody)
                } else {
                    respond(questionsBody)
                }
            },
        )
    }

    private fun desktop(
        status: HttpStatusCode = HttpStatusCode.OK,
        password: String? = null,
    ) = FakeQaDesktop(status, statusBody = statusJson, questionsBody = questionsJson, password)

    private var settingsSaveToken by mutableIntStateOf(0)

    private fun ComposeUiTest.showQa(desktop: FakeQaDesktop) = showScreen {
        val settings = remember { AppSettings(InMemorySettingsStorage()) }
        QAAdminScreen(
            appSettings = settings,
            eventService = remember { ServerEventService(settings) },
            settingsSaveToken = settingsSaveToken,
            serviceFactory = { QAService(it, desktop.client()) },
        )
    }

    @Test
    fun theTabLoadsWhereTheCallerPutsItWithNoSettingsSave() = runComposeUiTest {
        val desktop = desktop()
        showScreen {
            val settings = remember { AppSettings(InMemorySettingsStorage()) }
            QAAdminScreen(
                appSettings = settings,
                eventService = remember { ServerEventService(settings) },
                modifier = Modifier.testTag("qa-tab"),
                serviceFactory = { QAService(it, desktop.client()) },
            )
        }

        awaitThat { exists(UiTags.qaCard("q1")) }
        assertTrue(exists("qa-tab"))
    }

    // ── Loading ──────────────────────────────────────────────────────────

    @Test
    fun theQuestionsArriveOnTheBoard() = runComposeUiTest {
        showQa(desktop())

        awaitThat { exists(UiTags.qaCard("q1")) }
    }

    @Test
    fun theQuestionTextArrivesWithIt() = runComposeUiTest {
        showQa(desktop())

        awaitThat { isShowing("Why is the sky blue?") }
    }

    @Test
    fun aLoadedBoardShowsNoSpinner() = runComposeUiTest {
        showQa(desktop())

        awaitThat { exists(UiTags.qaCard("q1")) }
        assertFalse(exists(UiTags.QA_LOADING))
    }

    @Test
    fun aLoadedBoardShowsNoError() = runComposeUiTest {
        showQa(desktop())

        awaitThat { exists(UiTags.qaCard("q1")) }
        assertFalse(exists(UiTags.QA_ERROR))
    }

    @Test
    fun bothEndpointsAreAsked() = runComposeUiTest {
        // The board needs the questions *and* the session status: which one is
        // live comes from the latter.
        val backend = desktop()
        showQa(backend)

        awaitThat { backend.requests.any { it.endsWith("/status") } }
        awaitThat { backend.requests.any { it.endsWith("/questions") } }
    }

    // ── When the desktop refuses ─────────────────────────────────────────

    @Test
    fun aRefusedLoadIsReported() = runComposeUiTest {
        showQa(desktop(status = HttpStatusCode.InternalServerError))

        awaitThat { exists(UiTags.QA_ERROR) }
    }

    @Test
    fun aRefusedLoadOffersARetry() = runComposeUiTest {
        showQa(desktop(status = HttpStatusCode.InternalServerError))

        awaitThat { exists(UiTags.QA_RETRY) }
    }

    @Test
    fun aRefusedLoadShowsNoBoard() = runComposeUiTest {
        showQa(desktop(status = HttpStatusCode.InternalServerError))

        awaitThat { exists(UiTags.QA_ERROR) }
        assertFalse(exists(UiTags.qaTab(0)))
    }

    @Test
    fun aRefusedLoadIsNotShownAsAnEmptyQueue() = runComposeUiTest {
        // "Nothing waiting" would tell the operator there are no questions when
        // the truth is the phone cannot see them.
        showQa(desktop(status = HttpStatusCode.InternalServerError))

        awaitThat { exists(UiTags.QA_ERROR) }
        assertFalse(exists(UiTags.QA_EMPTY_INCOMING))
    }

    @Test
    fun retryingAsksTheDesktopAgain() = runComposeUiTest {
        val backend = desktop(status = HttpStatusCode.InternalServerError)
        showQa(backend)
        awaitThat { exists(UiTags.QA_RETRY) }
        val before = backend.requests.size

        click(UiTags.QA_RETRY)

        awaitThat { backend.requests.size > before }
    }

    @Test
    fun aRecoveredRetryShowsTheBoard() = runComposeUiTest {
        // The desktop is back, and the tab must not stay on the old failure.
        val backend = desktop(status = HttpStatusCode.InternalServerError)
        showQa(backend)
        awaitThat { exists(UiTags.QA_ERROR) }

        backend.status = HttpStatusCode.OK
        click(UiTags.QA_RETRY)

        awaitThat { exists(UiTags.qaCard("q1")) }
    }

    @Test
    fun aRecoveredRetryClearsTheError() = runComposeUiTest {
        val backend = desktop(status = HttpStatusCode.InternalServerError)
        showQa(backend)
        awaitThat { exists(UiTags.QA_ERROR) }

        backend.status = HttpStatusCode.OK
        click(UiTags.QA_RETRY)

        awaitThat { !exists(UiTags.QA_ERROR) }
    }

    // ── When the desktop wants its password ──────────────────────────────

    @Test
    fun aRefusedLoadAsksForThePassword() = runComposeUiTest {
        showQa(desktop(status = HttpStatusCode.Unauthorized))

        awaitThat { exists(UiTags.QA_PASSWORD) }
        assertFalse(exists(UiTags.QA_ERROR))
        assertFalse(exists(UiTags.qaTab(0)))
    }

    @Test
    fun aBlankPasswordCannotBeSent() = runComposeUiTest {
        showQa(desktop(status = HttpStatusCode.Unauthorized))
        awaitThat { exists(UiTags.QA_PASSWORD) }

        onNodeWithTag(UiTags.QA_PASSWORD_SUBMIT).assertIsNotEnabled()
        type(UiTags.QA_PASSWORD, "secret")
        onNodeWithTag(UiTags.QA_PASSWORD_SUBMIT).assertIsEnabled()
    }

    @Test
    fun theRightPasswordOpensTheBoard() = runComposeUiTest {
        val backend = desktop(password = "secret")
        showQa(backend)
        awaitThat { exists(UiTags.QA_PASSWORD) }

        type(UiTags.QA_PASSWORD, "secret")
        click(UiTags.QA_PASSWORD_SUBMIT)

        awaitThat { exists(UiTags.qaCard("q1")) }
        assertFalse(exists(UiTags.QA_PASSWORD))
    }

    @Test
    fun aWrongPasswordSaysSoAndAsksAgain() = runComposeUiTest {
        showQa(desktop(password = "secret"))
        awaitThat { exists(UiTags.QA_PASSWORD) }

        type(UiTags.QA_PASSWORD, "guess")
        click(UiTags.QA_PASSWORD_SUBMIT)

        awaitThat { isShowing("accept this password") }
        assertTrue(exists(UiTags.QA_PASSWORD))
    }

    /** The desktop can answer before the form is ever replaced by the spinner, so the form must cope alone. */
    @Test
    fun aRefusalThatNeverShowedTheSpinnerStillSaysSo() = runComposeUiTest {
        var refused by mutableStateOf(false)
        showScreen { QAPasswordForm(refused = refused, onSubmit = { refused = true }) }

        type(UiTags.QA_PASSWORD, "guess")
        click(UiTags.QA_PASSWORD_SUBMIT)

        awaitThat { isShowing("accept this password") }
    }

    // ── After a settings save ────────────────────────────────────────────

    @Test
    fun savingSettingsReloadsTheBoard() = runComposeUiTest {
        val backend = desktop()
        settingsSaveToken = 1
        showQa(backend)

        awaitThat { backend.requests.count { it.endsWith("/questions") } >= 2 }
    }

    @Test
    fun openingWithoutASettingsSaveLoadsOnce() = runComposeUiTest {
        val backend = desktop()
        showQa(backend)

        awaitThat { exists(UiTags.qaCard("q1")) }
        assertEquals(1, backend.requests.count { it.endsWith("/questions") })
    }

    @Test
    fun savingSettingsRecoversARefusedBoard() = runComposeUiTest {
        // The key the operator just entered is why this reload exists.
        val backend = desktop(status = HttpStatusCode.Unauthorized)
        showQa(backend)
        awaitThat { exists(UiTags.QA_PASSWORD) }

        backend.status = HttpStatusCode.OK
        settingsSaveToken++

        awaitThat { exists(UiTags.qaCard("q1")) }
    }

    // ── What the loaded board carries through ────────────────────────────

    @Test
    fun theQuestionsStatusDecidesItsTab() = runComposeUiTest {
        showQa(desktop())

        awaitThat { exists(UiTags.qaCard("q1")) }
        click(UiTags.qaTab(1))
        assertFalse(exists(UiTags.qaCard("q1")))
    }

    @Test
    fun theDesktopsVotingSettingReachesTheCards() = runComposeUiTest {
        val backend = desktop()
        backend.statusBody =
            """{"sessionActive":true,"displayedQuestionId":"","votingEnabled":true}"""
        showQa(backend)

        awaitThat { exists(UiTags.qaVotes("q1")) }
    }

    @Test
    fun aDesktopWithVotingOffShowsNoVotes() = runComposeUiTest {
        showQa(desktop())

        awaitThat { exists(UiTags.qaCard("q1")) }
        assertFalse(exists(UiTags.qaVotes("q1")))
    }

    @Test
    fun theQuestionTheDesktopIsShowingIsBadgedLive() = runComposeUiTest {
        val backend = desktop()
        backend.statusBody =
            """{"sessionActive":true,"displayedQuestionId":"q1","votingEnabled":false}"""
        showQa(backend)

        awaitThat { exists(UiTags.qaBadge("q1", QaBadge.LIVE)) }
    }

    @Test
    fun theSubmitterNameSurvivesTheRoundTrip() = runComposeUiTest {
        showQa(desktop())

        awaitThat { isShowing("Sam") }
    }

    @Test
    fun anEmptyQueueIsShownAsEmptyRatherThanBroken() = runComposeUiTest {
        val backend = desktop()
        backend.questionsBody = "[]"
        showQa(backend)

        awaitThat { exists(UiTags.QA_EMPTY_INCOMING) }
        assertFalse(exists(UiTags.QA_ERROR))
    }

    @Test
    fun aQuestionWithAnUnknownStatusIsTreatedAsPending() = runComposeUiTest {
        // Better in the queue awaiting a decision than silently filed away.
        val backend = desktop()
        backend.questionsBody =
            """[{"id":"q1","text":"Odd one","timestamp":1000,"status":"WHATEVER"}]"""
        showQa(backend)

        awaitThat { exists(UiTags.qaCard("q1")) }
        assertTrue(exists(UiTags.qaApprove("q1")))
    }

    @Test
    fun aRefusedActionIsShownToTheOperator() = runComposeUiTest {
        val backend = desktop()
        showQa(backend)
        awaitThat { exists(UiTags.qaCard("q1")) }

        backend.status = HttpStatusCode.Forbidden
        click(UiTags.qaApprove("q1"))

        awaitThat { isShowing("403") }
        awaitThat { !isShowing("403") }
    }
}
