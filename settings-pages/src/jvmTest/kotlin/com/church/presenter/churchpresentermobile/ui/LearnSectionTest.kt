package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.runComposeUiTest
import com.church.presenter.churchpresentermobile.network.LearnService
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The whole page, its ViewModel included, reading a stand-in website: what the tabs, the
 * category chips and Load more do once the lists have arrived.
 *
 * ViewModel-backed, so it is kept off the single-threaded wasm runner (see
 * `viewModelBackedUiTests` in the build script).
 */
@OptIn(ExperimentalTestApi::class)
class LearnSectionTest {

    /** 25 posts: enough that Load more has something to add. Every third is tagged mobile. */
    private val blogJson = buildString {
        append("""{"posts":[""")
        append(
            (1..25).joinToString(",") { n ->
                val tags = if (n % 3 == 0) """["guide","mobile"]""" else """["guide"]"""
                """{"slug":"p$n","title":"Post $n","pubDate":"2026-12-01",""" +
                    """"url":"https://site/blog/p$n/","tags":$tags}"""
            },
        )
        append("""],"categories":[{"key":"guide","label":"Guide"},{"key":"mobile","label":"Mobile"}]}""")
    }

    private val tutorialsJson =
        """{"categories":[{"key":"start","title":"Start",""" +
            """"videos":[{"key":"install","youtubeId":"abc","title":"Install"}]}]}"""

    private fun site() = LearnService(
        HttpClient(
            MockEngine { request ->
                val body = when {
                    request.url.encodedPath.contains("/api/tutorials/") -> tutorialsJson
                    request.url.encodedPath.contains("/api/blog/") -> blogJson
                    else -> null
                }
                if (body == null) {
                    respond("", HttpStatusCode.NotFound)
                } else {
                    respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
                }
            },
        ),
    )

    private fun androidx.compose.ui.test.ComposeUiTest.showPage(opened: MutableList<String>) {
        showScreen {
            CompositionLocalProvider(LocalLearnImageLoader provides offlineImageLoader()) {
                LearnSection(service = ::site, onOpen = { opened += it })
            }
        }
    }

    private fun androidx.compose.ui.test.ComposeUiTest.waitFor(tag: String) =
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun theTutorialsArriveAndOpenOnYouTube() = runComposeUiTest {
        val opened = mutableListOf<String>()
        showPage(opened)

        waitFor(UiTags.learnVideo("install"))
        click(UiTags.learnVideo("install"))

        assertEquals(listOf("https://www.youtube.com/watch?v=abc"), opened)
    }

    @Test
    fun theBlogShowsAPageAndLoadMoreAddsTheRest() = runComposeUiTest {
        showPage(mutableListOf())
        waitFor(UiTags.learnVideo("install"))

        click(UiTags.LEARN_TAB_BLOG)
        waitFor(UiTags.learnPost("p1"))
        assertFalse(exists(UiTags.learnPost("p25")))

        click(UiTags.LEARN_LOAD_MORE)
        waitFor(UiTags.learnPost("p25"))
        assertFalse(exists(UiTags.LEARN_LOAD_MORE))
    }

    @Test
    fun aCategoryNarrowsTheBlogAndAllBringsItBack() = runComposeUiTest {
        showPage(mutableListOf())
        waitFor(UiTags.learnVideo("install"))
        click(UiTags.LEARN_TAB_BLOG)
        waitFor(UiTags.learnPost("p1"))

        click(UiTags.learnCategory("mobile"))
        waitForIdle()
        assertFalse(exists(UiTags.learnPost("p1")))
        assertTrue(exists(UiTags.learnPost("p3")))
        // Eight mobile posts fit one page.
        assertFalse(exists(UiTags.LEARN_LOAD_MORE))

        click(UiTags.learnCategory(null))
        waitForIdle()
        assertTrue(exists(UiTags.learnPost("p1")))
    }

    @Test
    fun aSearchReachesPastTheFirstPageAndStaysWhenTheTabChanges() = runComposeUiTest {
        showPage(mutableListOf())
        waitFor(UiTags.learnVideo("install"))
        click(UiTags.LEARN_TAB_BLOG)
        waitFor(UiTags.learnPost("p1"))
        assertFalse(exists(UiTags.learnPost("p25")))

        type(UiTags.LEARN_SEARCH, "post 25")
        waitFor(UiTags.learnPost("p25"))
        assertFalse(exists(UiTags.learnPost("p1")))

        click(UiTags.LEARN_TAB_TUTORIALS)
        waitFor(UiTags.LEARN_NO_RESULTS)
        assertFalse(exists(UiTags.learnVideo("install")))
    }

    @Test
    fun aNewSearchStartsAgainFromTheFirstPage() = runComposeUiTest {
        showPage(mutableListOf())
        waitFor(UiTags.learnVideo("install"))
        click(UiTags.LEARN_TAB_BLOG)
        waitFor(UiTags.learnPost("p1"))
        click(UiTags.LEARN_LOAD_MORE)
        waitFor(UiTags.learnPost("p25"))

        type(UiTags.LEARN_SEARCH, "post")
        waitFor(UiTags.LEARN_LOAD_MORE)
        assertFalse(exists(UiTags.learnPost("p25")))
    }
}
