package com.church.presenter.churchpresentermobile.composables.field

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

/**
 * Tests [layoutSafe]: the paragraph separators that crash Android's text layout become `\n`,
 * the length never changes (so the cursor stays where it was), and CRLF is left alone.
 */
class LayoutSafeTextTest {

    @Test
    fun plainTextComesBackUntouched() {
        val text = "Amazing grace\nhow sweet"
        assertSame(text, text.layoutSafe())
    }

    @Test
    fun aLoneCarriageReturnBecomesALineBreak() {
        assertEquals("verse\nchorus", "verse\rchorus".layoutSafe())
    }

    @Test
    fun windowsLineEndingsAreLeftAlone() {
        assertEquals("verse\r\nchorus\nend", "verse\r\nchorus\rend".layoutSafe())
    }

    @Test
    fun everyOtherSeparatorBecomesALineBreak() {
        for (c in listOf('\u001C', '\u001D', '\u001E', '\u0085', ' ')) {
            assertEquals("a\nb", "a${c}b".layoutSafe(), "U+${c.code.toString(16)}")
        }
    }

    @Test
    fun theLengthNeverChanges() {
        val text = "a\rb c\r\nd\u0085"
        assertEquals(text.length, text.layoutSafe().length)
    }
}
