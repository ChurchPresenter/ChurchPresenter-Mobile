package com.church.presenter.churchpresentermobile.viewmodel

import com.church.presenter.churchpresentermobile.network.LearnService
import com.church.presenter.churchpresentermobile.testutil.runVmTestUnconfined
import com.church.presenter.churchpresentermobile.testutil.tearDown
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The website's lists, read in one language. The two load together and fail apart, so a
 * blog that cannot be read still leaves the tutorials on screen.
 */
class LearnViewModelTest {

    private val tutorialsJson = """
        {"categories":[{"key":"start","title":"Начало работы","videos":[
          {"key":"install","youtubeId":"abc","title":"Установка","description":"Как установить"}]}]}
    """.trimIndent()

    private val blogJson = """
        {"posts":[{"slug":"x","title":"Пост","description":"d","pubDate":"2026-12-12T00:00:00.000Z",
          "url":"https://www.churchpresenter.org/ru/blog/x/","image":"https://i/x.jpg","tags":["guide"]}],
         "categories":[{"key":"guide","label":"Руководство"}],"extra":"ignored"}
    """.trimIndent()

    /** Answers each list from [answers] by its path; anything unlisted is a 500. */
    private class Site(var answers: Map<String, String>) {
        // The two lists are fetched in parallel, and on the JVM the engine answers them on two
        // threads: an unguarded list can lose one of two simultaneous adds.
        private val lock = Mutex()
        val asked = mutableListOf<String>()
        val service = LearnService(
            HttpClient(
                MockEngine { request ->
                    val path = request.url.encodedPath
                    lock.withLock { asked += path }
                    val body = answers[path]
                    if (body == null) {
                        respond("down", HttpStatusCode.InternalServerError)
                    } else {
                        respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
                    }
                },
            ),
        )
    }

    private fun everything() = mapOf(
        "/api/tutorials/ru.json" to tutorialsJson,
        "/api/blog/ru.json" to blogJson,
    )

    @Test
    fun bothListsLoadInTheRequestedLanguage() = runVmTestUnconfined {
        val site = Site(everything())
        val viewModel = LearnViewModel("ru", site.service)
        try {
            viewModel.isLoading.first { !it }

            assertEquals("Начало работы", viewModel.tutorials.value.single().title)
            assertEquals("Установка", viewModel.tutorials.value.single().videos.single().title)
            assertEquals("Пост", viewModel.blog.value.posts.single().title)
            assertEquals(listOf("guide"), viewModel.blog.value.posts.single().tags)
            assertEquals("Руководство", viewModel.blog.value.categories.single().label)
            assertFalse(viewModel.failed.value)
            assertTrue(site.asked.containsAll(listOf("/api/tutorials/ru.json", "/api/blog/ru.json")))
        } finally {
            tearDown(viewModel)
        }
    }

    @Test
    fun aBlogThatCannotBeReadLeavesTheTutorials() = runVmTestUnconfined {
        val site = Site(mapOf("/api/tutorials/ru.json" to tutorialsJson))
        val viewModel = LearnViewModel("ru", site.service)
        try {
            viewModel.isLoading.first { !it }

            assertEquals(1, viewModel.tutorials.value.size)
            assertTrue(viewModel.blog.value.posts.isEmpty())
            assertTrue(viewModel.failed.value)
        } finally {
            tearDown(viewModel)
        }
    }

    @Test
    fun tutorialsThatCannotBeReadLeaveTheBlog() = runVmTestUnconfined {
        val site = Site(mapOf("/api/blog/ru.json" to blogJson))
        val viewModel = LearnViewModel("ru", site.service)
        try {
            viewModel.isLoading.first { !it }

            assertTrue(viewModel.tutorials.value.isEmpty())
            assertEquals(1, viewModel.blog.value.posts.size)
            assertTrue(viewModel.failed.value)
        } finally {
            tearDown(viewModel)
        }
    }

    @Test
    fun anUnreadableAnswerIsAFailureNotACrash() = runVmTestUnconfined {
        val site = Site(mapOf("/api/tutorials/ru.json" to "<html>", "/api/blog/ru.json" to "not json"))
        val viewModel = LearnViewModel("ru", site.service)
        try {
            viewModel.isLoading.first { !it }

            assertTrue(viewModel.failed.value)
            assertTrue(viewModel.tutorials.value.isEmpty())
        } finally {
            tearDown(viewModel)
        }
    }

    @Test
    fun retryingAfterTheSiteComesBackClearsTheFailure() = runVmTestUnconfined {
        val site = Site(emptyMap())
        val viewModel = LearnViewModel("ru", site.service)
        try {
            viewModel.isLoading.first { !it }
            assertTrue(viewModel.failed.value)

            site.answers = everything()
            viewModel.load()
            viewModel.isLoading.first { !it }

            assertFalse(viewModel.failed.value)
            assertEquals(1, viewModel.tutorials.value.size)
            assertEquals(1, viewModel.blog.value.posts.size)
        } finally {
            tearDown(viewModel)
        }
    }
}
