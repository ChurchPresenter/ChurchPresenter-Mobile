package com.church.presenter.churchpresentermobile.model

/** A verse longer than this is shown as two slides: past it the words have to shrink a lot to fit one. */
internal const val LONG_VERSE_CHARS = 200

/** A pause in a sentence is only worth cutting at when it leaves neither slide shorter than this share. */
private const val SHORTEST_HALF = 0.3

private const val SENTENCE_MARKS = ".;:?!。；：？！"
private const val CLAUSE_MARKS = ",—，、"

/**
 * [text] as the slides it should be shown on: itself, or two halves when it is long.
 *
 * The cut is made where a reader would pause — the end of a sentence or clause
 * nearest the middle, else a comma, else the space nearest the middle. Text with
 * none of these, as in unspaced scripts, is cut at the middle.
 */
internal fun splitVerse(text: String, limit: Int = LONG_VERSE_CHARS): List<String> {
    if (text.length <= limit) return listOf(text)
    val cut = cutAfter(text, SENTENCE_MARKS)
        ?: cutAfter(text, CLAUSE_MARKS)
        ?: nearestMiddle(text, text.indices.filter { text[it].isWhitespace() })
        ?: (text.length / 2)
    return listOf(text.substring(0, cut).trim(), text.substring(cut).trim())
}

/** Where to cut after one of [marks], among those far enough from both ends. */
private fun cutAfter(text: String, marks: String): Int? {
    val shortest = (text.length * SHORTEST_HALF).toInt()
    val cuts = (shortest..text.length - shortest).filter { it > 0 && text[it - 1] in marks }
    return nearestMiddle(text, cuts)
}

private fun nearestMiddle(text: String, cuts: List<Int>): Int? =
    cuts.minByOrNull { kotlin.math.abs(it - text.length / 2) }

/** The first slide of verse [number] in a chapter's deck, or null when the deck does not hold it. */
internal fun SlideDeck.slideOfVerse(number: Int): Int? =
    slides.indexOfFirst { it.verseCredit?.verse == number }.takeIf { it >= 0 }

/**
 * The slide showing half [part] of verse [number]: 0 is the first, 1 the second of
 * a long verse. A part the verse does not have falls back to its first slide.
 */
internal fun SlideDeck.slideOfVerse(number: Int, part: Int): Int? {
    val first = slideOfVerse(number) ?: return null
    return (first + part).takeIf { slides.getOrNull(it)?.verseCredit?.verse == number } ?: first
}

/** Which half of its verse the slide at [index] is — 0 or 1 — or null when it is not a verse. */
internal fun SlideDeck.verseHalfAt(index: Int): Int? {
    val number = slides.getOrNull(index)?.verseCredit?.verse ?: return null
    return slideOfVerse(number)?.let { index - it }
}
