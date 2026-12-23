package com.church.presenter.churchpresentermobile.network

import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.QAStatusResponse
import com.church.presenter.churchpresentermobile.model.QATextRequest
import com.church.presenter.churchpresentermobile.model.Question
import com.church.presenter.churchpresentermobile.model.QuestionDto
import com.church.presenter.churchpresentermobile.model.toQuestion
import com.church.presenter.churchpresentermobile.util.Logger
import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private const val TAG = "QAService"
private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
}

class QAService(
    private val settings: AppSettings,
    private val client: HttpClient = createHttpClient(),
) {
    private fun HttpRequestBuilder.applyApiKey() {
        val key = settings.apiKey
        if (key.isNotBlank()) {
            header(ApiConstants.API_KEY_HEADER, key)
        }
        // The admin endpoints check the desktop's own Q&A password, or its API key when it has none.
        // Without this they return 401 "Invalid admin password".
        val password = settings.qaPassword.ifBlank { key }
        if (password.isNotBlank()) {
            if (password.all { it in ' '..'~' }) {
                header(ApiConstants.QA_ADMIN_PASSWORD_HEADER, password)
            } else {
                // Headers are ASCII only; the desktop takes the password in the address too.
                parameter(ApiConstants.QA_ADMIN_PASSWORD_PARAM, password)
            }
        }
        identifyDevice(settings)
    }

    private fun baseUrl() = settings.apiBaseUrl

    suspend fun fetchStatus(): Result<QAStatusResponse> = apiRunCatching {
        val url = "${baseUrl()}/${ApiConstants.QA_STATUS_ENDPOINT}"
        Logger.d(TAG, "fetchStatus — GET $url")
        val response = client.get(url) { applyApiKey() }
        val raw = response.bodyAsText()
        response.ensureSuccess()
        json.decodeFromString<QAStatusResponse>(raw)
    }

    suspend fun fetchQuestions(): Result<List<Question>> = apiRunCatching {
        val url = "${baseUrl()}/${ApiConstants.QA_QUESTIONS_ENDPOINT}"
        Logger.d(TAG, "fetchQuestions — GET $url")
        val response = client.get(url) { applyApiKey() }
        val raw = response.bodyAsText()
        response.ensureSuccess()
        json.decodeFromString<List<QuestionDto>>(raw).map { it.toQuestion() }
    }

    suspend fun approveQuestion(id: String): Result<Unit> = apiRunCatching {
        val response = client.post("${baseUrl()}/${ApiConstants.QA_QUESTIONS_ENDPOINT}/$id/approve") { applyApiKey() }
        response.ensureSuccess()
    }

    suspend fun denyQuestion(id: String): Result<Unit> = apiRunCatching {
        val response = client.post("${baseUrl()}/${ApiConstants.QA_QUESTIONS_ENDPOINT}/$id/deny") { applyApiKey() }
        response.ensureSuccess()
    }

    suspend fun editQuestion(id: String, newText: String): Result<Unit> = apiRunCatching {
        val response = client.post("${baseUrl()}/${ApiConstants.QA_QUESTIONS_ENDPOINT}/$id/edit") {
            applyApiKey()
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(QATextRequest(newText)))
        }
        response.ensureSuccess()
    }

    suspend fun markDone(id: String): Result<Unit> = apiRunCatching {
        val response = client.post("${baseUrl()}/${ApiConstants.QA_QUESTIONS_ENDPOINT}/$id/done") { applyApiKey() }
        response.ensureSuccess()
    }

    suspend fun displayQuestion(id: String): Result<Unit> = apiRunCatching {
        val response = client.post("${baseUrl()}/${ApiConstants.QA_QUESTIONS_ENDPOINT}/$id/display") { applyApiKey() }
        response.ensureSuccess()
    }

    suspend fun deleteQuestion(id: String): Result<Unit> = apiRunCatching {
        val response = client.delete("${baseUrl()}/${ApiConstants.QA_QUESTIONS_ENDPOINT}/$id") { applyApiKey() }
        response.ensureSuccess()
    }

    suspend fun addQuestion(text: String, name: String = ""): Result<Question> = apiRunCatching {
        val response = client.post("${baseUrl()}/${ApiConstants.QA_ADD_ENDPOINT}") {
            applyApiKey()
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(QATextRequest(text, name)))
        }
        val raw = response.bodyAsText()
        response.ensureSuccess()
        json.decodeFromString<QuestionDto>(raw).toQuestion()
    }

    suspend fun clearDisplay(): Result<Unit> = apiRunCatching {
        val response = client.post("${baseUrl()}/${ApiConstants.QA_CLEAR_DISPLAY_ENDPOINT}") { applyApiKey() }
        response.ensureSuccess()
    }

    fun closeClient() = client.close()
}
