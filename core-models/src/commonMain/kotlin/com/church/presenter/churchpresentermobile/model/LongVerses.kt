package com.church.presenter.churchpresentermobile.model

import kotlin.math.abs

/** How a verse too long for one screen is broken into the parts that go up one at a time. */
sealed interface LongVerses {
    fun partsOf(text: String): List<String>

    /** Every verse goes up whole. */
    data object Whole : LongVerses {
        override fun partsOf(text: String): List<String> = listOf(text)
    }

    /** This device's own slides; see [splitVerse]. */
    data object Slides : LongVerses {
        override fun partsOf(text: String): List<String> = splitVerse(text.trim())
    }

    /** The connected desktop's pages, at most [words] words each. */
    data class DesktopPages(val words: Int) : LongVerses {
        override fun partsOf(text: String): List<String> = desktopVersePages(text, words)
    }
}

private val WHITESPACE = Regex("\\s+")

/**
 * [text] as the desktop's pages: one while it is within [wordsPerPage] words, otherwise as many as keep
 * each to about that, broken at the word boundaries nearest equal shares of its length.
 *
 * The same steps as `VersePages.kt` in the desktop's `:bible-tab`, which cuts the verse itself: the phone
 * only names a page, so the two have to agree. Change them together.
 */
internal fun desktopVersePages(text: String, wordsPerPage: Int): List<String> {
    val trimmed = text.trim()
    val words = trimmed.split(WHITESPACE).count { it.isNotBlank() }
    if (wordsPerPage <= 0 || words <= wordsPerPage) return listOf(text)
    val pages = (words + wordsPerPage - 1) / wordsPerPage
    val bounds = listOf(0) + pageBreaks(trimmed, pages) + trimmed.length
    return bounds.zipWithNext { start, end -> trimmed.substring(start, end).trim() }
}

private fun pageBreaks(text: String, pages: Int): List<Int> {
    val spaces = breakableSpaces(text)
    val breaks = mutableListOf<Int>()
    for (share in 1 until pages) {
        val target = text.length * share / pages
        val after = breaks.lastOrNull() ?: 0
        breaks += spaces.filter { it > after }.minByOrNull { abs(it - target) } ?: break
    }
    return breaks
}

/** The spaces a page may end at: none inside a `[`...`]` run, which stays on one page. */
private fun breakableSpaces(text: String): List<Int> {
    var depth = 0
    return text.indices.filter { index ->
        when (text[index]) {
            '[' -> depth++
            ']' -> depth = (depth - 1).coerceAtLeast(0)
        }
        depth == 0 && text[index].isWhitespace()
    }
}
