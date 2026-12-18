package com.church.presenter.churchpresentermobile.library

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Tests [XlsxWriter.worksheet]'s cell text: what a song title or a CCLI note can
 * hold has to survive as XML a spreadsheet will open.
 */
class XlsxWriterTest {

    private fun cellText(value: String): String {
        val xml = XlsxWriter.worksheet(XlsxSheet(name = "S", header = listOf(value), rows = emptyList()))
        return xml.substringAfter("<t>").substringBefore("</t>")
    }

    @Test
    fun theFiveXmlSpecialCharactersAreEscaped() {
        assertEquals("Tom &amp; Jerry", cellText("Tom & Jerry"))
        assertEquals("&lt;b&gt;", cellText("<b>"))
        assertEquals("say &quot;amen&quot;", cellText("say \"amen\""))
    }

    @Test
    fun newlinesAndTabsAreKept() {
        assertEquals("verse 1\nverse 2\tend", cellText("verse 1\nverse 2\tend"))
    }

    @Test
    fun otherControlCharactersAreDroppedRatherThanCorruptingTheSheet() {
        // XML 1.0 cannot carry them at all; one would make the workbook unreadable.
        assertEquals("ab", cellText("a\u0001\u0007b"))
    }

    @Test
    fun ordinaryTextPassesThroughUnchanged() {
        assertEquals("Amazing Grace — 42", cellText("Amazing Grace — 42"))
    }

    @Test
    fun aNumberCellCarriesItsValueWithoutTheJvmsTrailingZero() {
        val xml = XlsxWriter.worksheet(
            XlsxSheet(
                name = "S",
                header = listOf("n"),
                rows = listOf(listOf(XlsxCell.Number(4.0), XlsxCell.Number(2.5))),
            ),
        )
        assertTrue("<v>4</v>" in xml, xml)
        assertTrue("<v>2.5</v>" in xml, xml)
    }
}
