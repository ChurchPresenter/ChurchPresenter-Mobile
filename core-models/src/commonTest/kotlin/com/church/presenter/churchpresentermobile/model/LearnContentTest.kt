package com.church.presenter.churchpresentermobile.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The plain rules behind Settings → Tutorials & blog: which language, which posts, which links. */
class LearnContentTest {

    @Test
    fun aLanguageTheSiteHasIsUsedAsItIs() {
        assertEquals("ru", siteLanguage("ru"))
        assertEquals("de", siteLanguage("DE"))
        assertEquals("en", siteLanguage("en"))
    }

    @Test
    fun platformSpellingsAreMappedToTheSitesOwn() {
        assertEquals("no", siteLanguage("nb"))
        assertEquals("no", siteLanguage("nn"))
        assertEquals("tl", siteLanguage("fil"))
        assertEquals("id", siteLanguage("in"))
    }

    @Test
    fun aLanguageTheSiteDoesNotHaveFallsBackToEnglish() {
        assertEquals("en", siteLanguage("ko"))
        assertEquals("en", siteLanguage(""))
    }

    @Test
    fun theBlogPageForEnglishIsAtTheRoot() {
        assertEquals("https://site/blog/", blogPageUrl("en", "https://site"))
        assertEquals("https://site/ru/blog/", blogPageUrl("ru", "https://site"))
    }

    @Test
    fun aPostIsDatedByItsDayAlone() {
        assertEquals("2026-12-12", post("a", date = "2026-12-12T00:00:00.000Z").dayLabel())
        assertEquals("", post("a", date = "").dayLabel())
    }

    @Test
    fun aVideoLinksToYouTubeAndItsThumbnail() {
        val video = TutorialVideo("k", "abc123", "Title")
        assertEquals("https://www.youtube.com/watch?v=abc123", video.watchUrl)
        assertEquals("https://i.ytimg.com/vi/abc123/mqdefault.jpg", video.thumbnailUrl)
    }

    // ── A page of the blog ───────────────────────────────────────────────

    private fun post(slug: String, vararg tags: String, date: String = "2026-01-01") =
        BlogPost(slug = slug, title = slug, pubDate = date, url = "https://site/blog/$slug/", tags = tags.toList())

    private val posts = listOf(
        post("a", "guide"),
        post("b", "guide", "mobile"),
        post("c", "tips"),
        post("d", "mobile"),
    )

    @Test
    fun withNoCategoryEveryPostIsAvailable() {
        val (page, more) = blogPage(posts, category = null, count = 10)
        assertEquals(listOf("a", "b", "c", "d"), page.map { it.slug })
        assertFalse(more)
    }

    @Test
    fun aCategoryKeepsOnlyItsOwnPosts() {
        val (page, more) = blogPage(posts, category = "mobile", count = 10)
        assertEquals(listOf("b", "d"), page.map { it.slug })
        assertFalse(more)
    }

    @Test
    fun aPageStopsAtItsSizeAndSaysMoreRemain() {
        val (page, more) = blogPage(posts, category = null, count = 3)
        assertEquals(listOf("a", "b", "c"), page.map { it.slug })
        assertTrue(more)
    }

    @Test
    fun anExactlyFullPageHasNoMore() {
        val (page, more) = blogPage(posts, category = "guide", count = 2)
        assertEquals(2, page.size)
        assertFalse(more)
    }

    @Test
    fun aCategoryNoPostCarriesIsEmpty() {
        val (page, more) = blogPage(posts, category = "bible", count = 20)
        assertTrue(page.isEmpty())
        assertFalse(more)
    }

    // ── Search ───────────────────────────────────────────────────────────

    private val tutorials = listOf(
        TutorialCategory(
            "start",
            "Getting started",
            listOf(
                TutorialVideo("install", "1", "Install", "Download the app"),
                TutorialVideo("first", "2", "First service"),
            ),
        ),
        TutorialCategory("mobile", "Mobile", listOf(TutorialVideo("connect", "3", "Connect your phone"))),
    )

    private val searchable = BlogIndex(
        posts = listOf(
            BlogPost("videos", "Play videos from your phone", "No computer needed", url = "u", tags = listOf("guide")),
            BlogPost("fonts", "Best fonts", "Readable from the back row", url = "u", tags = listOf("tips", "gone")),
        ),
        categories = listOf(BlogCategory("guide", "Guide"), BlogCategory("tips", "Handy hints")),
    )

    private fun videosFor(query: String) = searchTutorials(tutorials, query).flatMap { it.videos }.map { it.key }

    private fun postsFor(query: String) = searchPosts(searchable, query).map { it.slug }

    @Test
    fun aBlankSearchKeepsEverything() {
        assertEquals(tutorials, searchTutorials(tutorials, "  "))
        assertEquals(searchable.posts, searchPosts(searchable, ""))
    }

    @Test
    fun aSearchReadsTitlesAndDescriptionsInAnyCase() {
        assertEquals(listOf("install"), videosFor("INSTALL"))
        assertEquals(listOf("install"), videosFor("download"))
        assertEquals(listOf("fonts"), postsFor("back ROW"))
    }

    @Test
    fun everyWordHasToMatchInAnyOrder() {
        assertEquals(listOf("videos"), postsFor("  phone   videos "))
        assertEquals(emptyList(), postsFor("phone fonts"))
        assertEquals(listOf("connect"), videosFor("phone connect"))
    }

    @Test
    fun aGroupsNameFindsAllOfItAndEmptyGroupsAreLeftOut() {
        assertEquals(listOf("install", "first"), videosFor("getting started"))
        assertEquals(listOf("start"), searchTutorials(tutorials, "started").map { it.key })
        assertEquals(emptyList(), searchTutorials(tutorials, "zzz"))
    }

    @Test
    fun aPostIsFoundByItsTagsNameNotItsKey() {
        assertEquals(listOf("fonts"), postsFor("hints"))
        assertEquals(emptyList(), postsFor("tips"))
        assertEquals(emptyList(), postsFor("gone"))
    }
}
