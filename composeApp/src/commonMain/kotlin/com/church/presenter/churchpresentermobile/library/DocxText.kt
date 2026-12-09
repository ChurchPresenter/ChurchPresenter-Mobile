package com.church.presenter.churchpresentermobile.library

import com.church.presenter.churchpresentermobile.bibleimport.ZipReader

/**
 * The words of a Word document, one paragraph per line, so a hymnal kept in `.docx` can be read
 * the way a text file is.
 *
 * Only `word/document.xml` is read, and only its text: formatting, tables and pictures are ignored,
 * which is all a hymn needs. A blank paragraph is kept as a blank line — it is what separates
 * stanzas.
 */
internal object DocxText {

    private val paragraphs = Regex("""<w:p[ >].*?</w:p>|<w:p/>""", RegexOption.DOT_MATCHES_ALL)
    private val breaks = Regex("""<w:br\s*/>|<w:cr\s*/>""")
    private val tabs = Regex("""<w:tab\s*/>""")
    private val tags = Regex("""<[^>]+>""")

    /** The document's text, or `null` when [bytes] is not a readable Word file. */
    fun read(bytes: ByteArray): String? = runCatching {
        val zip = ZipReader(bytes)
        val entry = zip.entries.firstOrNull { it.name == "word/document.xml" } ?: return null
        val xml = zip.read(entry).decodeToString()
        paragraphs.findAll(xml).joinToString("\n") { paragraph(it.value) }
    }.getOrNull()

    private fun paragraph(xml: String): String =
        xml.replace(breaks, "\n").replace(tabs, " ").replace(tags, "").let(::unescape)

    private fun unescape(text: String): String = text
        .replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
        .replace("&apos;", "'").replace("&amp;", "&")
}
