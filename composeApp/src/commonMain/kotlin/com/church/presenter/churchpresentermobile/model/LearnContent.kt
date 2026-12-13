package com.church.presenter.churchpresentermobile.model

import kotlinx.serialization.Serializable

/** One group of the website's tutorial videos — "Getting started", "Each tab", … — in the site's order. */
@Serializable
data class TutorialCategory(
    val key: String,
    val title: String,
    val videos: List<TutorialVideo> = emptyList(),
)

/** A tutorial on the Church Presenter YouTube channel, titled in the requested language. */
@Serializable
data class TutorialVideo(
    val key: String,
    val youtubeId: String,
    val title: String,
    val description: String = "",
) {
    val watchUrl: String get() = "https://www.youtube.com/watch?v=$youtubeId"
    val thumbnailUrl: String get() = "https://i.ytimg.com/vi/$youtubeId/mqdefault.jpg"
}

/** A published blog post, in the requested language, with the address of its page. */
@Serializable
data class BlogPost(
    val slug: String,
    val title: String,
    val description: String = "",
    /** ISO-8601, as the website writes it. */
    val pubDate: String = "",
    val url: String,
    /** The post's picture, an absolute address. */
    val image: String? = null,
    /** Keys into [BlogCategory] — `guide`, `tips`, … */
    val tags: List<String> = emptyList(),
)

/** One of the blog's tags, with its name in the requested language. */
@Serializable
data class BlogCategory(val key: String, val label: String)

/** The blog as the website lists it: the posts, newest first, and the tags in use. */
data class BlogIndex(
    val posts: List<BlogPost> = emptyList(),
    val categories: List<BlogCategory> = emptyList(),
)

@Serializable
internal data class TutorialsResponse(val categories: List<TutorialCategory> = emptyList())

@Serializable
internal data class BlogResponse(
    val posts: List<BlogPost> = emptyList(),
    val categories: List<BlogCategory> = emptyList(),
)

/** The languages the website is published in — the same set this app is translated into. */
private val SITE_LANGUAGES = setOf(
    "en", "ar", "be", "cs", "de", "es", "et", "fa", "fi", "fr", "hi", "hr", "id", "ja", "kk", "lo", "lv",
    "ms", "ne", "nl", "no", "pl", "pt", "ro", "ru", "sk", "sv", "sw", "ta", "th", "tl", "tr", "uk", "uz", "zh",
)

/**
 * The website's code for a device language: its own where the site has it, else English.
 *
 * A few platforms name a language differently from the site: Norwegian Bokmål is
 * `nb`, Filipino is `fil`, and older Java reports Indonesian as `in`.
 */
internal fun siteLanguage(deviceLanguage: String): String {
    val code = when (val lower = deviceLanguage.lowercase()) {
        "nb", "nn" -> "no"
        "fil" -> "tl"
        "in" -> "id"
        else -> lower
    }
    return if (code in SITE_LANGUAGES) code else "en"
}

/** `2026-12-12` from the site's `2026-12-12T00:00:00.000Z` — the same in every language. */
internal fun BlogPost.dayLabel(): String = pubDate.substringBefore('T')

/** The blog's index page in [language] — the site keeps English at the root. */
internal fun blogPageUrl(language: String, websiteUrl: String): String =
    if (language == "en") "$websiteUrl/blog/" else "$websiteUrl/$language/blog/"

/** How many more posts each Load more shows. */
internal const val BLOG_PAGE_SIZE = 20

/**
 * The posts to show: those tagged [category] (all of them when null), the first
 * [count] of them, and whether more remain behind a Load more.
 */
internal fun blogPage(posts: List<BlogPost>, category: String?, count: Int): Pair<List<BlogPost>, Boolean> {
    val matching = if (category == null) posts else posts.filter { category in it.tags }
    return matching.take(count) to (matching.size > count)
}
