package com.church.presenter.churchpresentermobile.model

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Tests the website's tutorial and blog feeds (`/<language>.json`) as `LearnService` reads them:
 * the fields the screen shows come out right, and a feed with extra or missing fields still loads.
 */
class LearnContentWireTest {

    /** The configuration `LearnService` decodes the feeds with. */
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `the tutorials feed decodes into categories of videos in the sites order`() {
        val response = json.decodeFromString(
            TutorialsResponse.serializer(),
            """
            {
              "language": "en",
              "categories": [
                {
                  "key": "getting-started",
                  "title": "Getting started",
                  "videos": [
                    { "key": "connect", "youtubeId": "abc123", "title": "Connect to the desktop", "description": "Pair in a minute", "duration": "1:02" },
                    { "key": "songs", "youtubeId": "def456", "title": "Find a song" }
                  ]
                },
                { "key": "tabs", "title": "Each tab" }
              ]
            }
            """.trimIndent(),
        )

        assertEquals(listOf("getting-started", "tabs"), response.categories.map { it.key })
        val first = response.categories[0]
        assertEquals("Getting started", first.title)
        assertEquals(listOf("connect", "songs"), first.videos.map { it.key })
        assertEquals("abc123", first.videos[0].youtubeId)
        assertEquals("Connect to the desktop", first.videos[0].title)
        assertEquals("Pair in a minute", first.videos[0].description)
        assertEquals("", first.videos[1].description)
        assertEquals("Each tab", response.categories[1].title)
        assertTrue(response.categories[1].videos.isEmpty())
    }

    @Test
    fun `an empty tutorials feed has no categories`() {
        assertTrue(json.decodeFromString(TutorialsResponse.serializer(), "{}").categories.isEmpty())
    }

    @Test
    fun `the blog feed decodes posts and the tags in use`() {
        val response = json.decodeFromString(
            BlogResponse.serializer(),
            """
            {
              "posts": [
                {
                  "slug": "mobile-remote",
                  "title": "The mobile remote",
                  "description": "Run the service from your phone",
                  "pubDate": "2026-12-12T00:00:00.000Z",
                  "url": "https://example.org/blog/mobile-remote/",
                  "image": "https://example.org/images/remote.png",
                  "tags": ["guide", "mobile"],
                  "author": "Team"
                },
                { "slug": "short", "title": "Short note", "url": "https://example.org/blog/short/" }
              ],
              "categories": [
                { "key": "guide", "label": "Guides" },
                { "key": "mobile", "label": "Mobile" }
              ]
            }
            """.trimIndent(),
        )

        val post = response.posts[0]
        assertEquals("mobile-remote", post.slug)
        assertEquals("The mobile remote", post.title)
        assertEquals("Run the service from your phone", post.description)
        assertEquals("2026-12-12", post.dayLabel())
        assertEquals("https://example.org/blog/mobile-remote/", post.url)
        assertEquals("https://example.org/images/remote.png", post.image)
        assertEquals(listOf("guide", "mobile"), post.tags)

        val bare = response.posts[1]
        assertEquals("", bare.description)
        assertEquals("", bare.pubDate)
        assertNull(bare.image)
        assertTrue(bare.tags.isEmpty())

        assertEquals(listOf(BlogCategory("guide", "Guides"), BlogCategory("mobile", "Mobile")), response.categories)
        assertEquals(listOf("Guides", "Mobile"), response.categories.map { it.label })
    }

    @Test
    fun `a blog index built from the feed pages by its tags`() {
        val response = json.decodeFromString(
            BlogResponse.serializer(),
            """
            {
              "posts": [
                { "slug": "a", "title": "A", "url": "https://example.org/blog/a/", "tags": ["tips"] },
                { "slug": "b", "title": "B", "url": "https://example.org/blog/b/" }
              ]
            }
            """.trimIndent(),
        )
        val index = BlogIndex(response.posts, response.categories)

        assertTrue(index.categories.isEmpty())
        assertEquals(listOf("a"), blogPage(index.posts, "tips", BLOG_PAGE_SIZE).first.map { it.slug })
    }

    @Test
    fun `a blog index not yet loaded is empty`() {
        val index = BlogIndex()

        assertTrue(index.posts.isEmpty())
        assertTrue(index.categories.isEmpty())
    }
}
