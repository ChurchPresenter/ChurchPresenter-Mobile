package com.church.presenter.churchpresentermobile.screenshot

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.network.QAService
import com.church.presenter.churchpresentermobile.network.ServerEventService
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.ui.QAAdminScreen
import com.church.presenter.churchpresentermobile.ui.UiTags
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlin.test.Test

/**
 * The Q&A tab as the app assembles it, through its real view model over a mock
 * desktop, so the board arrives the way it does in the app — a status call, then
 * the questions — rather than being handed a state object as [QAScreenshotTest]
 * does for the board itself.
 */
@OptIn(ExperimentalTestApi::class)
class QATabScreenshotTest {

    private val openSession = """{"sessionActive":true,"votingEnabled":true}"""

    private val questions = """
        [
          {"id":"1","text":"How do we know the promises still apply today?","submitterName":"Ruth",
           "timestamp":0,"status":"PENDING","upvotes":0,"downvotes":0},
          {"id":"2","text":"What does 'grace' mean in verse 8?","submitterName":"Sam",
           "timestamp":0,"status":"APPROVED","upvotes":7,"downvotes":0}
        ]
    """.trimIndent()

    /** The answer arrives on another thread, so without this a picture can be of the spinner. */
    private val loaded: ComposeUiTest.() -> Boolean = {
        onAllNodes(hasTestTag(UiTags.QA_LOADING)).fetchSemanticsNodes().isEmpty()
    }

    private fun qaTab(
        statusBody: String = openSession,
        questionsBody: String = questions,
        status: HttpStatusCode = HttpStatusCode.OK,
    ): @Composable () -> Unit {
        val settings = AppSettings(InMemorySettingsStorage())
        val events = ServerEventService(settings)
        val engine = {
            MockEngine { request ->
                when {
                    status != HttpStatusCode.OK -> respond("nope", status)
                    request.url.encodedPath.endsWith("/status") -> respond(statusBody)
                    else -> respond(questionsBody)
                }
            }
        }
        return {
            QAAdminScreen(
                appSettings = settings,
                eventService = events,
                serviceFactory = { QAService(it, HttpClient(engine())) },
            )
        }
    }

    @Test
    fun qaTabWithQuestions() = screenshot(
        "qa-tab__open-session",
        until = loaded,
        content = qaTab(),
    )

    @Test
    fun qaTabNoQuestions() = screenshot(
        "qa-tab__no-questions",
        until = loaded,
        content = qaTab(questionsBody = "[]"),
    )

    @Test
    fun qaTabSessionClosed() = screenshot(
        "qa-tab__session-closed",
        until = loaded,
        content = qaTab(statusBody = """{"sessionActive":false,"votingEnabled":false}""", questionsBody = "[]"),
    )

    @Test
    fun qaTabDesktopUnreachable() = screenshot(
        "qa-tab__unreachable",
        until = loaded,
        content = qaTab(status = HttpStatusCode.ServiceUnavailable),
    )

    @Test
    fun qaTabPasswordNeeded() = screenshot(
        "qa-tab__password-needed",
        until = loaded,
        content = qaTab(status = HttpStatusCode.Unauthorized),
    )
}
