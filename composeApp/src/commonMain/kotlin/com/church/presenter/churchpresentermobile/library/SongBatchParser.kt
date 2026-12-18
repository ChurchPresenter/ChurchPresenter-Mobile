package com.church.presenter.churchpresentermobile.library

import com.church.presenter.churchpresentermobile.model.LocalSong
import com.church.presenter.churchpresentermobile.model.LocalSongSection
import com.church.presenter.churchpresentermobile.model.SectionType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * Reads a file that may hold many hymns into [LocalSong]s — the bulk-import counterpart of
 * [ChordProParser], which reads exactly one.
 *
 * Three shapes are understood, and the file's content picks between them, not its extension, since
 * a phone reports a downloaded hymnal's type unreliably:
 *
 *  - **JSON** — an array of songs, or an object with a `songs` array. Each song has a `title`, and
 *    either `sections` or its words as `lyrics`/`text` (one string, blank lines between stanzas) or
 *    `verses` (a list of strings, one per stanza).
 *  - **Text or ChordPro holding several hymns**, separated by a line of `---`, `===`, `***` or
 *    `###`, or by `{new_song}`. A hymn with no `{title}` takes its first line as one.
 *  - **A single hymn**, handed to [ChordProParser] as before.
 *
 * Every hymn comes out as one [LocalSong] with its stanzas and choruses already separate sections,
 * which is what a slide is cut from.
 */
object SongBatchParser {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val separator = Regex(
        """^\s*(?:-{3,}|={3,}|\*{3,}|#{3,}|\{\s*(?:new_song|ns)\s*\})\s*$""",
        RegexOption.IGNORE_CASE,
    )
    private val hasTitle = Regex("""\{\s*(?:title|t)\s*:""", RegexOption.IGNORE_CASE)
    private val numbered = Regex("""^(\d{1,4}[a-zA-Z]?)\s*[.):\-]\s*(\S.*)$""")

    /** The longest first line still read as a title rather than as a lyric. */
    private const val MAX_TITLE_LENGTH = 80

    /**
     * Every hymn in [text].
     *
     * @param fileName Names a lone hymn that carries no title of its own.
     * @param newId Supplies the id of each hymn, so tests stay deterministic.
     */
    fun parse(text: String, fileName: String, newId: () -> String): List<LocalSong> {
        val trimmed = text.trimStart('﻿').trim()
        return if (trimmed.startsWith("[") || trimmed.startsWith("{") && trimmed.contains("\"songs\"")) {
            fromJson(trimmed, newId) ?: fromText(trimmed, fileName, newId)
        } else {
            fromText(trimmed, fileName, newId)
        }
    }

    private fun fromText(text: String, fileName: String, newId: () -> String): List<LocalSong> {
        val chunks = splitHymns(text)
        val fallback = fileName.substringBeforeLast('.')
        return chunks.mapNotNull { chunk ->
            val source = if (chunks.size > 1) withHeaderAsTitle(chunk) else chunk
            ChordProParser.parse(source, newId(), fallbackTitle = fallback.takeIf { chunks.size == 1 }.orEmpty())
                .takeIf { it.sections.isNotEmpty() && it.title.isNotBlank() }
        }
    }

    private fun splitHymns(text: String): List<String> {
        val chunks = mutableListOf<String>()
        val current = StringBuilder()
        text.lineSequence().forEach { line ->
            if (separator.matches(line)) {
                chunks += current.toString()
                current.clear()
            } else {
                current.appendLine(line)
            }
        }
        chunks += current.toString()
        return chunks.map { it.trim() }.filter { it.isNotEmpty() }
    }

    /** A hymn whose first line is `12. Amazing Grace` and which has no `{title}` is titled by it. */
    private fun withHeaderAsTitle(chunk: String): String {
        if (hasTitle.containsMatchIn(chunk)) return chunk
        val lines = chunk.lines()
        val header = lines.first().trim()
        val isHeader = header.isNotEmpty() && header.length <= MAX_TITLE_LENGTH && lines.size > 1
        if (!isHeader) return chunk
        val match = numbered.matchEntire(header)
        val number = match?.groupValues?.get(1)
        val title = match?.groupValues?.get(2) ?: header
        val directives = buildString {
            appendLine("{title: $title}")
            if (number != null) appendLine("{number: $number}")
        }
        return directives + lines.drop(1).joinToString("\n")
    }

    /** The songs in a JSON document, or `null` when [text] is not JSON at all — it is lyrics then. */
    private fun fromJson(text: String, newId: () -> String): List<LocalSong>? {
        val root = runCatching { json.parseToJsonElement(text) }.getOrNull() ?: return null
        val entries = when (root) {
            is JsonArray -> root
            is JsonObject -> root["songs"] as? JsonArray ?: return emptyList()
            else -> return emptyList()
        }
        return entries.mapNotNull { (it as? JsonObject)?.let { entry -> songFrom(entry, newId()) } }
    }

    private fun songFrom(entry: JsonObject, id: String): LocalSong? {
        fun text(vararg keys: String): String? =
            keys.firstNotNullOfOrNull { key ->
                (entry[key] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf(String::isNotEmpty)
            }

        val title = text("title", "name") ?: return null
        val sections = sectionsFrom(entry)
        if (sections.isEmpty()) return null
        return LocalSong(
            id = id,
            number = text("number", "no", "num").orEmpty(),
            title = title,
            author = text("author", "artist", "composer"),
            bookName = text("bookName", "book", "songbook", "hymnal"),
            copyright = text("copyright"),
            sections = sections,
        )
    }

    private fun sectionsFrom(entry: JsonObject): List<LocalSongSection> {
        val explicit = entry["sections"] as? JsonArray
        if (explicit != null) return explicit.mapNotNull(::sectionFrom)
        val verses = entry["verses"] as? JsonArray
        if (verses != null) return verses.mapNotNull { stanza(it.stringOrNull()) }
        val words = listOf("lyrics", "text", "words").firstNotNullOfOrNull { entry[it].stringOrNull() }
        return words.orEmpty().split(Regex("""\r?\n\s*\r?\n""")).mapNotNull(::stanza)
    }

    private fun sectionFrom(element: JsonElement): LocalSongSection? {
        val obj = element as? JsonObject ?: return stanza(element.stringOrNull())
        val body = (obj["text"] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val type = (obj["type"] as? JsonPrimitive)?.contentOrNull?.let { name ->
            SectionType.entries.firstOrNull { it.name.equals(name, ignoreCase = true) }
        } ?: SectionType.VERSE
        return LocalSongSection(type, body, (obj["label"] as? JsonPrimitive)?.contentOrNull)
    }

    private fun stanza(text: String?): LocalSongSection? =
        text?.trim()?.takeIf { it.isNotEmpty() }?.let { LocalSongSection(SectionType.VERSE, it) }

    private fun JsonElement?.stringOrNull(): String? = (this as? JsonPrimitive)?.contentOrNull
}
