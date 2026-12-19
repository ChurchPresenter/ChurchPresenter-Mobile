package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals

/** A color from a hex the operator may have typed by hand: read, or replaced by the fallback. */
class HexColorTest {

    private val fallback = Color.Black

    @Test
    fun aHexColorIsReadWithOrWithoutItsAlpha() {
        assertEquals(Color(0xFF2A1D5E), parseHexColor("#2A1D5E", fallback), "six digits are opaque")
        assertEquals(Color(0x802A1D5E), parseHexColor(" 802A1D5E ", fallback), "eight carry their own alpha")
    }

    @Test
    fun anythingElseFallsBack() {
        listOf("", "#abc", "#12345", "#GGGGGG", "#123456789").forEach {
            assertEquals(fallback, parseHexColor(it, fallback), "'$it'")
        }
    }
}
