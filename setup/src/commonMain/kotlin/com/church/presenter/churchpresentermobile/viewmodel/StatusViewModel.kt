package com.church.presenter.churchpresentermobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.church.presenter.churchpresentermobile.model.AppModeHolder
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.ServerStatus
import com.church.presenter.churchpresentermobile.model.StatusProbeResult
import com.church.presenter.churchpresentermobile.model.StatusWarning
import com.church.presenter.churchpresentermobile.model.deriveWarnings
import com.church.presenter.churchpresentermobile.network.StatusService
import com.church.presenter.churchpresentermobile.network.createHttpClient
import com.church.presenter.churchpresentermobile.network.recordNetworkError
import com.church.presenter.churchpresentermobile.util.Logger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "StatusViewModel"

/** UI state for the startup status / compatibility screen. */
sealed class StatusUiState {
    data object Loading : StatusUiState()

    /** Status fetched successfully. [warnings] may be empty (all good) or contain issues. */
    data class Success(
        val status: ServerStatus,
        val warnings: List<StatusWarning>,
    ) : StatusUiState()

    /** Network/parse error — could not reach the server at all. */
    data class Error(val message: String) : StatusUiState()

    /** Reached a host, but it rejected the request (HTTP 401/403 — API key issue). */
    data class Unauthorized(val httpStatus: Int) : StatusUiState()

    /** A host answered HTTP at this address, but it is not a ChurchPresenter server. */
    data class NotChurchPresenter(val detail: String) : StatusUiState()
}

/**
 * Fetches GET /api/status on creation and exposes the result as [uiState].
 *
 * Callers should pass [settingsSaveToken] when the user updates server settings
 * so that a re-check is triggered automatically via [recheck].
 */
class StatusViewModel(
    private val appSettings: AppSettings,
    /** This app's version, reported to the desktop with each check. */
    private val appVersion: String = "",
    /** Builds a probe of an address that is typed but not saved yet; see [recheckAt]. */
    private val draftServiceFactory: (baseUrl: String, apiKey: String) -> StatusService = { url, key ->
        StatusService(
            url,
            key,
            appSettings.deviceId,
            createHttpClient(),
            appSettings.reportedDeviceName,
            appVersion,
        )
    },
    // Last, so callers that hand it over as a trailing lambda keep doing so.
    private val serviceFactory: (AppSettings) -> StatusService = { StatusService(it, appVersion) },
) : ViewModel() {

    private val _uiState = MutableStateFlow<StatusUiState>(StatusUiState.Loading)
    val uiState = _uiState.asStateFlow()

    private var service = serviceFactory(appSettings)

    init {
        fetchStatus()
    }

    /** Re-creates the service (picks up new host/port) and retries the status call. */
    fun recheck() {
        service.closeClient()
        service = serviceFactory(appSettings)
        fetchStatus()
    }

    /**
     * Checks the address in Settings' fields rather than the saved one, so Recheck answers for
     * what the operator has typed — a wrong address reads as unreachable before it is saved.
     * The saved address is used when [baseUrl] is the saved one already.
     */
    fun recheckAt(baseUrl: String, apiKey: String) {
        if (baseUrl == appSettings.apiBaseUrl && apiKey == appSettings.apiKey) {
            recheck()
            return
        }
        service.closeClient()
        service = draftServiceFactory(baseUrl, apiKey)
        fetchStatus()
    }

    /**
     * Re-fetches status without flipping the UI back to [StatusUiState.Loading]. Used when the
     * user revisits a screen whose gating depends on live server permissions (e.g. the Media tab,
     * where the desktop operator may have toggled file uploads since the last fetch).
     *
     * Only a positively-verified result overwrites the current state — a single anomalous reply
     * (Unauthorized / NotChurchPresenter) or a transient network blip must not yank the user out
     * of a working session.
     */
    fun refreshQuietly() {
        viewModelScope.launch {
            service.fetchStatus().onSuccess { result ->
                when (result) {
                    is StatusProbeResult.Verified ->
                        _uiState.value = StatusUiState.Success(result.status, result.status.deriveWarnings())
                    is StatusProbeResult.ReachableNoStatusEndpoint ->
                        _uiState.value = StatusUiState.Success(ServerStatus(endpointAvailable = false), emptyList())
                    is StatusProbeResult.Unauthorized,
                    is StatusProbeResult.NotChurchPresenter,
                    -> Unit // keep existing state
                }
            }
            // On failure keep the existing state — a transient blip shouldn't blank the UI.
        }
    }

    private fun fetchStatus() {
        // The status screen only exists to describe a desktop connection,
        // and App.kt already hides it in standalone. Guard the load too so a
        // lingering instance cannot probe an absent host.
        if (!AppModeHolder.hasDesktop) return

        _uiState.value = StatusUiState.Loading
        viewModelScope.launch {
            service.fetchStatus()
                .onSuccess { result ->
                    Logger.d(TAG, "fetchStatus ✓ — result: ${result::class.simpleName}")
                    _uiState.value = when (result) {
                        is StatusProbeResult.Verified ->
                            StatusUiState.Success(result.status, result.status.deriveWarnings())
                        is StatusProbeResult.ReachableNoStatusEndpoint ->
                            StatusUiState.Success(ServerStatus(endpointAvailable = false), emptyList())
                        is StatusProbeResult.Unauthorized ->
                            StatusUiState.Unauthorized(result.httpStatus)
                        is StatusProbeResult.NotChurchPresenter ->
                            StatusUiState.NotChurchPresenter(result.detail)
                    }
                }
                .onFailure { e ->
                    val friendly = e.recordNetworkError(TAG, "fetchStatus")
                    Logger.e(TAG, "fetchStatus ✗ — ${e.message}", e)
                    _uiState.value = StatusUiState.Error(friendly)
                }
        }
    }

    override fun onCleared() {
        super.onCleared()
        service.closeClient()
    }
}
