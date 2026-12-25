package com.church.presenter.churchpresentermobile.screenshot

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.church.presenter.churchpresentermobile.model.BLOG_PAGE_SIZE
import com.church.presenter.churchpresentermobile.model.BlogCategory
import com.church.presenter.churchpresentermobile.model.BlogIndex
import com.church.presenter.churchpresentermobile.model.BlogPost
import com.church.presenter.churchpresentermobile.model.TutorialCategory
import com.church.presenter.churchpresentermobile.model.TutorialVideo
import com.church.presenter.churchpresentermobile.ui.LearnContent
import com.church.presenter.churchpresentermobile.ui.LocalLearnImageLoader
import com.church.presenter.churchpresentermobile.ui.offlineImageLoader
import kotlin.test.Test

/**
 * Settings → Tutorials & blog, in each state an operator can meet it.
 *
 * Drawn through [LearnContent] with fixed lists and an offline image loader: the real
 * page reads the website and YouTube, and a golden must not depend on either.
 */
class LearnScreenshotTest {

    private val tutorials = listOf(
        TutorialCategory(
            key = "getting-started",
            title = "Getting started",
            videos = listOf(
                TutorialVideo("install", "a", "Installing Church Presenter", "Download, install and open the app."),
                TutorialVideo("first-service", "b", "Your first service", "Build a schedule and go live."),
            ),
        ),
        TutorialCategory(
            key = "mobile",
            title = "Mobile app",
            videos = listOf(TutorialVideo("connect", "c", "Connecting your phone", "Pair the app with the desktop.")),
        ),
    )

    private val blog = BlogIndex(
        posts = listOf(
            post("cross-references", "How to use Bible cross-references", "2026-12-12", "guide", "bible"),
            post("overflow-room", "Run an overflow room", "2026-12-05", "guide"),
            post("phone-videos", "Play videos from your phone", "2026-11-28", "guide", "mobile"),
            post("volunteer-mistakes", "10 mistakes projection volunteers make", "2026-11-20", "tips"),
        ),
        categories = listOf(
            BlogCategory("guide", "Guide"),
            BlogCategory("bible", "Bible"),
            BlogCategory("mobile", "Mobile"),
            BlogCategory("tips", "Tips"),
        ),
    )

    private fun post(slug: String, title: String, date: String, vararg tags: String) = BlogPost(
        slug = slug,
        title = title,
        description = "A short summary of the post, as the blog list shows it.",
        pubDate = date,
        url = "https://www.churchpresenter.org/blog/$slug/",
        image = "https://www.churchpresenter.org/blog/images/$slug.jpg",
        tags = tags.toList(),
    )

    @Composable
    private fun Learn(
        showsBlog: Boolean = false,
        tutorials: List<TutorialCategory> = this.tutorials,
        blog: BlogIndex = this.blog,
        query: String = "",
        blogCategory: String? = null,
        blogShown: Int = BLOG_PAGE_SIZE,
        isLoading: Boolean = false,
        failed: Boolean = false,
    ) {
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
                onShowBlog = {},
                onQuery = {},
                onBlogCategory = {},
                onLoadMore = {},
                onRetry = {},
                onOpen = {},
                blogUrl = "https://www.churchpresenter.org/blog/",
            )
        }
    }

    @Test
    fun tutorials() = screenshot("learn__tutorials") { Learn() }

    @Test
    fun blog() = screenshot("learn__blog") { Learn(showsBlog = true) }

    @Test
    fun blogFiltered() = screenshot("learn__blog-filtered") { Learn(showsBlog = true, blogCategory = "mobile") }

    /** Two posts shown of four, so Load more is on screen. */
    @Test
    fun blogMore() = screenshot("learn__blog-load-more") { Learn(showsBlog = true, blogShown = 2) }

    @Test
    fun loading() = screenshot("learn__loading") {
        Learn(tutorials = emptyList(), blog = BlogIndex(), isLoading = true)
    }

    @Test
    fun failed() = screenshot("learn__failed") {
        Learn(tutorials = emptyList(), blog = BlogIndex(), failed = true)
    }

    @Test
    fun tutorialsSearching() = screenshot("learn__tutorials-searching") { Learn(query = "phone") }

    @Test
    fun blogSearching() = screenshot("learn__blog-searching") { Learn(showsBlog = true, query = "bible") }

    @Test
    fun tutorialsNoMatches() = screenshot("learn__tutorials-no-matches") { Learn(query = "zzz") }

    @Test
    fun blogNoMatches() = screenshot("learn__blog-no-matches") { Learn(showsBlog = true, query = "zzz") }
}
