package com.church.presenter.churchpresentermobile.model

/**
 * Cuts [text] into pieces of at most [limit] characters, each trimmed and none empty.
 *
 * A piece ends at the last blank line that fits, so stanzas stay whole where they can;
 * failing that at the last line break, then the last space, and only for a run with
 * none of those at exactly [limit]. Text that already fits comes back as one piece.
 *
 * The song editor uses this to open a song whose import put a whole file into one
 * section. Such a section can never be saved (see [LibraryValidation.MAX_SECTION_CHARS]),
 * and laying it out in a text field holds the main thread long enough to raise an ANR.
 */
internal fun splitToFit(text: String, limit: Int = LibraryValidation.MAX_SECTION_CHARS): List<String> {
    require(limit > 0) { "limit must be positive" }
    val pieces = mutableListOf<String>()
    var rest = text.trim()
    while (rest.length > limit) {
        val window = rest.substring(0, limit + 1)
        val cut = listOf("\n\n", "\n", " ")
            .map { window.lastIndexOf(it) }
            .firstOrNull { it > 0 }
            ?: limit
        rest.substring(0, cut).trim().takeIf { it.isNotEmpty() }?.let(pieces::add)
        rest = rest.substring(cut).trim()
    }
    if (rest.isNotEmpty()) pieces += rest
    return pieces
}
