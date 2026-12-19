package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.network.StatusService
import com.church.presenter.churchpresentermobile.testutil.mockClient
import com.church.presenter.churchpresentermobile.viewmodel.StatusViewModel
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf

/** Shown as this app's version, the one the goldens were recorded with. */
private const val APP_VERSION = "jvm"

/** The status screen as the app shows it: following [viewModel], which also answers Retry. */
@Composable
internal fun StatusScreenFor(
    viewModel: StatusViewModel,
    onContinue: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    twoPane: Boolean = false,
) {
    val state by viewModel.uiState.collectAsState()
    StatusScreen(
        state = state,
        appVersion = APP_VERSION,
        onRetry = viewModel::recheck,
        onContinue = onContinue,
        onOpenSettings = onOpenSettings,
        twoPane = twoPane,
    )
}

/** A status endpoint that answers with [body], or fails with [status]. */
internal fun statusVm(
    settings: AppSettings,
    body: String = healthyDesktop,
    status: HttpStatusCode = HttpStatusCode.OK,
): StatusViewModel = StatusViewModel(settings) {
    StatusService(
        baseUrl = it.apiBaseUrl,
        apiKey = it.apiKey,
        deviceId = it.deviceId,
        client = mockClient {
            respond(
                body,
                status,
                headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        },
    )
}

/** A desktop with content and nothing to warn about. */
internal val healthyDesktop = """
    {"appVersion":"1.4.2","endpoints":["songs","bible","schedule"],
     "bibles":["KJV","ESV"],"songbooks":["Hymns"],
     "permissions":{"canPresent":true,"canAddToSchedule":true,"canUploadFiles":true}}
""".trimIndent()

/** Reachable, but this device may not present or upload. */
internal val restrictedDesktop = """
    {"appVersion":"1.4.2","endpoints":["songs"],
     "bibles":[],"songbooks":[],
     "permissions":{"canPresent":false,"canAddToSchedule":false,"canUploadFiles":false}}
""".trimIndent()

/**
 * A desktop too old to have the status endpoint, identified through `/songs`.
 *
 * The one connected-and-fine answer that carries no content lists: the app
 * knows the desktop is ChurchPresenter and nothing else, so the screen has
 * permissions to show and no Bibles or song books to list beside them.
 */
internal fun olderDesktopStatusVm(settings: AppSettings): StatusViewModel =
    StatusViewModel(settings) {
        StatusService(
            baseUrl = it.apiBaseUrl,
            apiKey = it.apiKey,
            deviceId = it.deviceId,
            client = mockClient { path ->
                if (path.endsWith("/status")) {
                    respond("nope", HttpStatusCode.NotFound)
                } else {
                    respond("""{"song-book":[]}""", HttpStatusCode.OK)
                }
            },
        )
    }

/** Content and features to report, but this device may not present — warnings *and* information. */
internal val restrictedWithContent = """
    {"appVersion":"1.4.2","endpoints":["songs","bible","schedule"],
     "bibles":["KJV"],"songbooks":["Hymns"],"features":["qa"],
     "permissions":{"canPresent":false,"canAddToSchedule":true,"canUploadFiles":true}}
""".trimIndent()

/** Something answered, but it is not ChurchPresenter. */
internal const val NOT_CHURCH_PRESENTER = """{"message":"hello from nginx"}"""
