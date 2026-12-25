package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.BlogCategory
import com.church.presenter.churchpresentermobile.model.BlogIndex
import com.church.presenter.churchpresentermobile.model.BlogPost
import com.church.presenter.churchpresentermobile.model.TutorialCategory
import com.church.presenter.churchpresentermobile.model.TutorialVideo
import com.church.presenter.churchpresentermobile.network.ApiConstants
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Settings → Tutorials & blog as an operator meets it: what is on screen, and where each
 * tap leads — a video to YouTube, a post to its page, a chip to its category.
 */
@OptIn(ExperimentalTestApi::class)
class LearnPageTest {

    private val tutorials = listOf(
        TutorialCategory("start", "Getting started", listOf(TutorialVideo("install", "abc", "Install", "How to"))),
        TutorialCategory("mobile", "Mobile", listOf(TutorialVideo("connect", "def", "Connect"))),
    )

    private fun post(slug: String, vararg tags: String) = BlogPost(
        slug = slug,
        title = "Post $slug",
        description = if (slug == "a") "" else "About $slug",
        pubDate = "2026-12-12T00:00:00.000Z",
        url = "https://site/blog/$slug/",
        image = if (slug == "a") null else "https://site/$slug.jpg",
        tags = tags.toList(),
    )

    private val blog = BlogIndex(
        posts = listOf(post("a", "guide"), post("b", "mobile"), post("c", "guide", "mobile")),
        categories = listOf(BlogCategory("guide", "Guide"), BlogCategory("mobile", "Mobile")),
    )

    private class Taps {
        var showBlog: Boolean? = null
        var category: String? = "unset"
        var query: String? = null
        var loadMore = 0
        var retry = 0
        val opened = mutableListOf<String>()
    }

    private fun androidx.compose.ui.test.ComposeUiTest.showLearn(
        taps: Taps,
        showsBlog: Boolean = false,
        tutorials: List<TutorialCategory> = this@LearnPageTest.tutorials,
        blog: BlogIndex = this@LearnPageTest.blog,
        query: String = "",
        blogCategory: String? = null,
        blogShown: Int = 20,
        isLoading: Boolean = false,
        failed: Boolean = false,
    ) = showScreen {
        CompositionLocalProvider(LocalLearnImageLoader provides offlineImageLoader()) {
            LearnContent(
                showsBlog = showsBlog,
                tutorials = tutorials,
                blog = blog,
                query = query,
                blogCategory = blogCategory,
                blogShown = blogShown,
                isLoading = isLoading,
                failed = failed,
                onShowBlog = { taps.showBlog = it },
                onQuery = { taps.query = it },
                onBlogCategory = { taps.category = it },
                onLoadMore = { taps.loadMore++ },
                onRetry = { taps.retry++ },
                onOpen = { taps.opened += it },
                blogUrl = "https://site/ru/blog/",
            )
        }
    }

    @Test
    fun theNoteSaysTheListsCoverBothApps() = runComposeUiTest {
        showLearn(Taps())
        assertTrue(exists(UiTags.LEARN_NOTE))
    }

    @Test
    fun theTabsSwitchBetweenTutorialsAndBlog() = runComposeUiTest {
        val taps = Taps()
        showLearn(taps)

        click(UiTags.LEARN_TAB_BLOG)
        assertEquals(true, taps.showBlog)
        click(UiTags.LEARN_TAB_TUTORIALS)
        assertEquals(false, taps.showBlog)
    }

    @Test
    fun aVideoOpensOnYouTube() = runComposeUiTest {
        val taps = Taps()
        showLearn(taps)

        assertTrue(exists(UiTags.learnVideo("connect")))
        click(UiTags.learnVideo("install"))

        assertEquals(listOf("https://www.youtube.com/watch?v=abc"), taps.opened)
    }

    @Test
    fun theTutorialsEndWithTheChannel() = runComposeUiTest {
        val taps = Taps()
        showLearn(taps)

        assertFalse(exists(UiTags.LEARN_ALL_POSTS))
        click(UiTags.LEARN_ALL_VIDEOS)

        assertEquals(listOf(ApiConstants.YOUTUBE_CHANNEL_URL), taps.opened)
    }

    @Test
    fun aPostOpensItsOwnPage() = runComposeUiTest {
        val taps = Taps()
        showLearn(taps, showsBlog = true)

        assertFalse(exists(UiTags.learnVideo("install")))
        click(UiTags.learnPost("b"))

        assertEquals(listOf("https://site/blog/b/"), taps.opened)
    }

    @Test
    fun theBlogEndsWithTheWebsiteInTheSameLanguage() = runComposeUiTest {
        val taps = Taps()
        showLearn(taps, showsBlog = true)

        click(UiTags.LEARN_ALL_POSTS)

        assertEquals(listOf("https://site/ru/blog/"), taps.opened)
    }

    @Test
    fun aCategoryChipFiltersByItsKeyAndAllClearsIt() = runComposeUiTest {
        val taps = Taps()
        showLearn(taps, showsBlog = true)

        click(UiTags.learnCategory("mobile"))
        assertEquals("mobile", taps.category)
        click(UiTags.learnCategory(null))
        assertNull(taps.category)
    }

    @Test
    fun aFilteredBlogShowsOnlyThatCategory() = runComposeUiTest {
        showLearn(Taps(), showsBlog = true, blogCategory = "mobile")

        assertFalse(exists(UiTags.learnPost("a")))
        assertTrue(exists(UiTags.learnPost("b")))
        assertTrue(exists(UiTags.learnPost("c")))
    }

    @Test
    fun loadMoreAppearsOnlyWhilePostsRemain() = runComposeUiTest {
        val taps = Taps()
        showLearn(taps, showsBlog = true, blogShown = 2)

        assertFalse(exists(UiTags.learnPost("c")))
        click(UiTags.LEARN_LOAD_MORE)
        assertEquals(1, taps.loadMore)
    }

    @Test
    fun aFullListHasNoLoadMore() = runComposeUiTest {
        showLearn(Taps(), showsBlog = true)
        assertFalse(exists(UiTags.LEARN_LOAD_MORE))
    }

    @Test
    fun aBlogWithoutCategoriesShowsNoChips() = runComposeUiTest {
        showLearn(Taps(), showsBlog = true, blog = blog.copy(categories = emptyList()))

        assertTrue(exists(UiTags.learnPost("a")))
        assertFalse(exists(UiTags.learnCategory(null)))
    }

    @Test
    fun anEmptyBlogShowsOnlyTheWebsiteLink() = runComposeUiTest {
        showLearn(Taps(), showsBlog = true, blog = BlogIndex())

        assertFalse(exists(UiTags.learnCategory(null)))
        assertTrue(exists(UiTags.LEARN_ALL_POSTS))
    }

    @Test
    fun aFailedLoadOffersRetry() = runComposeUiTest {
        val taps = Taps()
        showLearn(taps, tutorials = emptyList(), failed = true)

        assertTrue(exists(UiTags.LEARN_FAILED))
        click(UiTags.LEARN_RETRY)
        assertEquals(1, taps.retry)
        // The channel is still there: the page is never a dead end.
        assertTrue(exists(UiTags.LEARN_ALL_VIDEOS))
    }

    @Test
    fun noFailureIsShownWhileLoadingAgain() = runComposeUiTest {
        showLearn(Taps(), tutorials = emptyList(), failed = true, isLoading = true)
        assertFalse(exists(UiTags.LEARN_FAILED))
    }

    @Test
    fun loadingWithListsAlreadyOnScreenKeepsThem() = runComposeUiTest {
        showLearn(Taps(), isLoading = true)
        assertTrue(exists(UiTags.learnVideo("install")))
    }

    @Test
    fun typingInTheSearchReportsIt() = runComposeUiTest {
        val taps = Taps()
        showLearn(taps)

        type(UiTags.LEARN_SEARCH, "phone")

        assertEquals("phone", taps.query)
    }

    @Test
    fun aSearchLeavesOnlyTheTutorialsItFinds() = runComposeUiTest {
        showLearn(Taps(), query = "connect")

        assertTrue(exists(UiTags.learnVideo("connect")))
        assertFalse(exists(UiTags.learnVideo("install")))
        assertFalse(exists(UiTags.LEARN_NO_RESULTS))
    }

    @Test
    fun aSearchWorksInsideTheChosenCategory() = runComposeUiTest {
        showLearn(Taps(), showsBlog = true, query = "about", blogCategory = "guide")

        // b matches the words but not the category, a the category but not the words.
        assertTrue(exists(UiTags.learnPost("c")))
        assertFalse(exists(UiTags.learnPost("a")))
        assertFalse(exists(UiTags.learnPost("b")))
    }

    @Test
    fun aSearchThatFindsNoTutorialSaysSo() = runComposeUiTest {
        showLearn(Taps(), query = "zzz")

        assertTrue(exists(UiTags.LEARN_NO_RESULTS))
        assertTrue(exists(UiTags.LEARN_ALL_VIDEOS))
    }

    @Test
    fun aSearchThatFindsNoPostSaysSoAndKeepsTheCategories() = runComposeUiTest {
        showLearn(Taps(), showsBlog = true, query = "zzz")

        assertTrue(exists(UiTags.LEARN_NO_RESULTS))
        assertTrue(exists(UiTags.learnCategory("mobile")))
        assertFalse(exists(UiTags.LEARN_LOAD_MORE))
    }

    @Test
    fun withNothingLoadedThereIsNothingToSearch() = runComposeUiTest {
        showLearn(Taps(), tutorials = emptyList(), blog = BlogIndex(), failed = true)

        assertFalse(exists(UiTags.LEARN_SEARCH))
        assertFalse(exists(UiTags.LEARN_NO_RESULTS))
    }
}
