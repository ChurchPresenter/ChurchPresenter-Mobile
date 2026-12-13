package com.church.presenter.churchpresentermobile.network

import com.church.presenter.churchpresentermobile.model.BlogIndex
import com.church.presenter.churchpresentermobile.model.BlogResponse
import com.church.presenter.churchpresentermobile.model.TutorialCategory
import com.church.presenter.churchpresentermobile.model.TutorialsResponse
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json

/**
 * Reads the website's tutorial and blog lists, in one language.
 *
 * Both are public JSON on churchpresenter.org — `api/tutorials/<lang>.json`, built
 * with the site, and `api/blog/<lang>.json`, read from the same store as the blog
 * pages — so the app lists exactly what the site shows, translated the same way.
 *
 * @param http Injectable so a test can answer without a network.
 */
class LearnService(private val http: HttpClient = createHttpClient()) {

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun tutorials(language: String): Result<List<TutorialCategory>> = runCatching {
        json.decodeFromString<TutorialsResponse>(fetch("${ApiConstants.TUTORIALS_FEED_URL}/$language.json")).categories
    }

    suspend fun blog(language: String): Result<BlogIndex> = runCatching {
        val response = json.decodeFromString<BlogResponse>(fetch("${ApiConstants.BLOG_FEED_URL}/$language.json"))
        BlogIndex(response.posts, response.categories)
    }

    private suspend fun fetch(url: String): String {
        val response = http.get(url)
        check(response.status.isSuccess()) { "HTTP ${response.status.value} from $url" }
        return response.bodyAsText()
    }
}
