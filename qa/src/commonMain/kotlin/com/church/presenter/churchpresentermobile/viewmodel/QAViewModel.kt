package com.church.presenter.churchpresentermobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.church.presenter.churchpresentermobile.model.ApiException
import com.church.presenter.churchpresentermobile.model.AppModeHolder
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.Question
import com.church.presenter.churchpresentermobile.network.QAService
import com.church.presenter.churchpresentermobile.network.ServerEventService
import com.church.presenter.churchpresentermobile.util.Logger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "QAViewModel"
private const val HTTP_UNAUTHORIZED = 401

sealed class QAUiState {
    object Loading : QAUiState()
    data class Admin(
        val sessionActive: Boolean,
        val questions: List<Question>,
        val displayedQuestionId: String,
        val votingEnabled: Boolean = false,
    ) : QAUiState()
    data class Error(val message: String) : QAUiState()

    /** The desktop wants its Q&A password. [refused] when one was sent and not accepted. */
    data class PasswordRequired(val refused: Boolean) : QAUiState()
}

class QAViewModel(
    private val appSettings: AppSettings,
    private val eventService: ServerEventService,
    private val serviceFactory: (AppSettings) -> QAService = { QAService(it) },
) : ViewModel() {

    private val service = serviceFactory(appSettings)

    private val _uiState = MutableStateFlow<QAUiState>(QAUiState.Loading)
    val uiState = _uiState.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError = _actionError.asStateFlow()

    private val _needsAuthorName = MutableStateFlow(appSettings.displayName.isBlank())

    /**
     * True while nobody has said who they are, so the add-question dialog should
     * ask. It asks once: the first name given is remembered in Settings, where it
     * can be changed later.
     */
    val needsAuthorName = _needsAuthorName.asStateFlow()

    init {
        loadQuestions()
        viewModelScope.launch {
            eventService.questionsUpdated.collect {
                // Reload regardless of current state so the tab self-heals from a
                // transient error (e.g. a 401 during the brief window before the
                // API key was saved). silent = true avoids flashing the spinner.
                loadQuestions(silent = true)
            }
        }
    }

    /**
     * Called by the Q&A screen after the user saves Settings (host/port/API key).
     * Re-fetches so a newly-entered API key takes effect immediately — without it
     * the tab would keep showing the pre-key 401 until the app restarts.
     */
    fun onSettingsSaved() {
        loadQuestions()
    }

    /** Remembers the desktop's Q&A password and loads the board with it. */
    fun submitPassword(password: String) {
        appSettings.qaPassword = password.trim()
        loadQuestions()
    }

    /**
     * Fetches the questions, forgetting a saved Q&A password the desktop no longer accepts and
     * asking once more without it: the password may have been removed, leaving the API key to do.
     *
     * @return the questions, and whether a saved password was refused on the way.
     */
    private suspend fun fetchQuestions(): Pair<Result<List<Question>>, Boolean> {
        val sent = appSettings.qaPassword
        val result = service.fetchQuestions()
        if (sent.isBlank() || !result.exceptionOrNull().isUnauthorized()) return result to false
        // A newer one may have been entered while this was being answered.
        if (appSettings.qaPassword == sent) appSettings.qaPassword = ""
        return service.fetchQuestions() to true
    }

    private fun Throwable?.isUnauthorized() = (this as? ApiException)?.httpStatus == HTTP_UNAUTHORIZED

    /** The desktop's password changed under the board: the reload asks for the new one. */
    private fun reloadIfUnauthorized(error: Throwable?) {
        if (error.isUnauthorized()) loadQuestions(silent = true)
    }

    fun loadQuestions(silent: Boolean = false) {
        // Standalone has no desktop to ask, and this screen is not reachable
        // there — loading would only time out against an absent computer.
        if (!AppModeHolder.hasDesktop) return

        if (!silent) _uiState.value = QAUiState.Loading
        viewModelScope.launch {
            val statusResult = service.fetchStatus()
            val (questionsResult, passwordRefused) = fetchQuestions()
            val status = statusResult.getOrNull()
            val questions = questionsResult.getOrNull()
            if (status != null && questions != null) {
                _uiState.value = QAUiState.Admin(
                    sessionActive = status.sessionActive,
                    // The admin list is keyed by id, and a repeated key crashes it.
                    questions = questions.distinctBy { it.id },
                    displayedQuestionId = status.displayedQuestionId,
                    votingEnabled = status.votingEnabled,
                )
            } else if (questionsResult.exceptionOrNull().isUnauthorized()) {
                // Shown on a silent reload too: the board on screen can no longer be acted on.
                val alreadyRefused = (_uiState.value as? QAUiState.PasswordRequired)?.refused == true
                _uiState.value = QAUiState.PasswordRequired(refused = passwordRefused || alreadyRefused)
            } else if (!silent) {
                val err = questionsResult.exceptionOrNull() ?: statusResult.exceptionOrNull()
                _uiState.value = QAUiState.Error(err?.message ?: "Failed to load questions")
            }
        }
    }

    fun approveQuestion(id: String) = runAdminAction { service.approveQuestion(id) }
    fun denyQuestion(id: String) = runAdminAction { service.denyQuestion(id) }
    fun editQuestion(id: String, newText: String) = runAdminAction { service.editQuestion(id, newText) }
    fun markDone(id: String) = runAdminAction { service.markDone(id) }
    fun displayQuestion(id: String) = runAdminAction { service.displayQuestion(id) }
    fun deleteQuestion(id: String) = runAdminAction { service.deleteQuestion(id) }

    /**
     * Submits a question, attributed to whoever is asking.
     *
     * @param name A name typed into the dialog, asked for only while
     *   [needsAuthorName]. Blank falls back to the saved Q&A name, then to the
     *   device the operator already recognises, then to the id — a question is
     *   never unattributed.
     */
    fun addQuestion(text: String, name: String = "") = runAdminAction {
        val typed = name.trim()
        // Remembered on the way past, so the dialog asks once rather than every time.
        if (typed.isNotBlank() && appSettings.displayName.isBlank()) {
            appSettings.displayName = typed
            _needsAuthorName.value = false
        }
        val author = typed
            .ifBlank { appSettings.displayName.trim() }
            .ifBlank { appSettings.reportedDeviceName }
            .ifBlank { appSettings.deviceId }
        service.addQuestion(text, author).map { }
    }
    fun clearDisplay() = runAdminAction { service.clearDisplay() }

    fun approveAndDisplay(id: String) {
        viewModelScope.launch {
            val approveResult = service.approveQuestion(id)
            if (approveResult.isFailure) {
                _actionError.value = approveResult.exceptionOrNull()?.message ?: "Failed to approve"
                reloadIfUnauthorized(approveResult.exceptionOrNull())
                return@launch
            }
            val displayResult = service.displayQuestion(id)
            displayResult.fold(
                onSuccess = { loadQuestions(silent = true) },
                onFailure = { e ->
                    Logger.e(TAG, "approveAndDisplay failed: ${e.message}", e)
                    _actionError.value = e.message ?: "Failed to go live"
                    loadQuestions(silent = true)
                },
            )
        }
    }

    fun clearActionError() { _actionError.value = null }

    private fun runAdminAction(action: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            action().fold(
                onSuccess = { loadQuestions(silent = true) },
                onFailure = { e ->
                    Logger.e(TAG, "Admin action failed: ${e.message}", e)
                    _actionError.value = e.message ?: "Action failed"
                    reloadIfUnauthorized(e)
                },
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        service.closeClient()
    }
}
