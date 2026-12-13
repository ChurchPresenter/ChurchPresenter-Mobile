package com.church.presenter.churchpresentermobile.bibleimport

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Tests how [XmlText.decode] tells a file's encoding from its first bytes: the
 * big-endian mark, the XML spec's zero-byte detection, and the near misses that
 * must not be taken for a mark. The common encodings and declarations are in
 * `XmlTextTest` (XmlPullReaderTest.kt).
 */
class XmlTextDetectionTest {

    private fun bytes(vararg b: Int) = ByteArray(b.size) { b[it].toByte() }

    private fun utf16(text: String, littleEndian: Boolean): ByteArray =
        text.flatMap { c ->
            val hi = (c.code shr 8).toByte()
            val lo = (c.code and 0xFF).toByte()
            if (littleEndian) listOf(lo, hi) else listOf(hi, lo)
        }.toByteArray()

    // ── Byte-order marks ─────────────────────────────────────────────────

    @Test
    fun aBigEndianUtf16MarkIsHonoured() {
        assertEquals("<b>Ω</b>", XmlText.decode(bytes(0xFE, 0xFF) + utf16("<b>Ω</b>", littleEndian = false)))
    }

    // ── No mark: the XML spec's own detection ────────────────────────────

    @Test
    fun aZeroByteBeforeTheFirstAngleBracketIsBigEndianUtf16() {
        assertEquals("<b/>", XmlText.decode(utf16("<b/>", littleEndian = false)))
    }

    @Test
    fun aZeroByteAfterTheFirstAngleBracketIsLittleEndianUtf16() {
        assertEquals("<b/>", XmlText.decode(utf16("<b/>", littleEndian = true)))
    }

    // ── Near misses fall through to the declaration, then UTF-8 ──────────

    @Test
    fun anIncompleteUtf8MarkIsNotAMark() {
        // EF BB without BF is not a mark; the bytes are decoded as they stand.
        val decoded = XmlText.decode(bytes(0xEF, 0xBB) + "<b/>".encodeToByteArray())
        assertEquals("<b/>", decoded.takeLast(4))
    }

    @Test
    fun halfAUtf16MarkIsNotAMark() {
        assertEquals("<b/>", XmlText.decode(bytes(0xFF) + "<b/>".encodeToByteArray()).takeLast(4))
        assertEquals("<b/>", XmlText.decode(bytes(0xFE) + "<b/>".encodeToByteArray()).takeLast(4))
    }

    @Test
    fun aLeadingZeroWithoutAnAngleBracketIsNotUtf16() {
        assertEquals("a", XmlText.decode(bytes(0x00, 0x61)).takeLast(1))
    }

    @Test
    fun anEmptyFileIsEmptyText() {
        assertEquals("", XmlText.decode(ByteArray(0)))
    }
}
