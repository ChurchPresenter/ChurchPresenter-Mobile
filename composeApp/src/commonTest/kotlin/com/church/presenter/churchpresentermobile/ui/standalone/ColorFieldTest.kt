package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/**
 * Choosing a color for the audience screen.
 *
 * Someone who knows the hex types it; someone who does not drags the sliders.
 * Both routes end at the same place, and the rule that keeps the screen usable
 * while they get there is that a half-typed value is *kept on screen but not
 * published*: "#2A1D" is on the way to something, not a color to project.
 */
class ColorFieldTest {

    // ── Reading what was typed ───────────────────────────────────────────

    @Test
    fun aSixDigitHexIsAColour() {
        assertNotNull(parseHexColorOrNull("#2A1D5E"))
    }

    @Test
    fun theHashIsOptional() {
        assertNotNull(parseHexColorOrNull("2A1D5E"))
    }

    @Test
    fun aThreeDigitHexIsAColour() {
        assertNotNull(parseHexColorOrNull("#0AF"))
    }

    @Test
    fun aThreeDigitHexMeansTheSameAsItsLongForm() {
        assertEquals(parseHexColorOrNull("#00AAFF"), parseHexColorOrNull("#0AF"))
    }

    @Test
    fun lowerCaseIsRead() {
        assertEquals(parseHexColorOrNull("#2a1d5e"), parseHexColorOrNull("#2A1D5E"))
    }

    @Test
    fun surroundingSpaceIsIgnored() {
        assertEquals(parseHexColorOrNull("  #2A1D5E  "), parseHexColorOrNull("#2A1D5E"))
    }

    @Test
    fun aHalfTypedValueIsNotAColourYet() {
        assertNull(parseHexColorOrNull("#2A1D"))
    }

    @Test
    fun anEmptyFieldIsNotAColour() {
        assertNull(parseHexColorOrNull(""))
    }

    @Test
    fun justAHashIsNotAColour() {
        assertNull(parseHexColorOrNull("#"))
    }

    @Test
    fun lettersPastFAreNotAColour() {
        assertNull(parseHexColorOrNull("#GGGGGG"))
    }

    @Test
    fun aWordIsNotAColour() {
        assertNull(parseHexColorOrNull("purple"))
    }

    @Test
    fun eightDigitsAreNotAColour() {
        // Alpha is not the operator's to set here; the renderer owns it.
        assertNull(parseHexColorOrNull("#2A1D5EFF"))
    }

    @Test
    fun blackIsAColour() {
        assertEquals(Color.Black, parseHexColorOrNull("#000000"))
    }

    @Test
    fun whiteIsAColour() {
        assertEquals(Color.White, parseHexColorOrNull("#FFFFFF"))
    }

    @Test
    fun blackIsAllChannelsAtZero() {
        assertEquals("#000000", rgbToHex(0, 0, 0))
    }

    @Test
    fun whiteIsAllChannelsFull() {
        assertEquals("#FFFFFF", rgbToHex(255, 255, 255))
    }

    @Test
    fun eachChannelIsTwoDigits() {
        assertEquals("#0A0B0C", rgbToHex(10, 11, 12))
    }

    @Test
    fun theChannelsKeepTheirOrder() {
        assertEquals("#FF0000", rgbToHex(255, 0, 0))
        assertEquals("#00FF00", rgbToHex(0, 255, 0))
        assertEquals("#0000FF", rgbToHex(0, 0, 255))
    }

    @Test
    fun aChannelPastFullIsClamped() {
        assertEquals("#FFFFFF", rgbToHex(300, 300, 300))
    }

    @Test
    fun aNegativeChannelIsClamped() {
        assertEquals("#000000", rgbToHex(-5, -5, -5))
    }

    @Test
    fun whatTheHexSaysIsWhatTheFieldWouldRead() {
        // The two halves have to agree, or the picker's own output would come
        // back as a half-typed value.
        val hex = rgbToHex(42, 29, 94)
        assertNotNull(parseHexColorOrNull(hex))
        assertEquals(hex, parseHexColorOrNull(hex)?.toRgbHex())
    }

    // ── What a picked color is stored as ─────────────────────────────────
    //
    // The shared picker hands back a Color; [toRgbHex] turns it into what the
    // field stores. Opening on a color and saving must give the same hex back,
    // or every open nudges the theme.

    @Test
    fun aColourSurvivesTheRoundTripThroughThePicker() {
        assertEquals("#123456", assertNotNull(parseHexColorOrNull("#123456")).toRgbHex())
    }

    @Test
    fun aNearBlackColourIsNotRoundedToBlack() {
        // Each channel is a whole number 0–255; a rounding slip would flatten dark themes.
        assertEquals("#010101", assertNotNull(parseHexColorOrNull("#010101")).toRgbHex())
    }

    @Test
    fun aNearWhiteColourIsNotRoundedToWhite() {
        assertEquals("#FEFEFE", assertNotNull(parseHexColorOrNull("#FEFEFE")).toRgbHex())
    }

    @Test
    fun aMidGreyIsNotShifted() {
        assertEquals("#808080", assertNotNull(parseHexColorOrNull("#808080")).toRgbHex())
    }

    @Test
    fun aPickedColourIsStoredWithItsHashAndUpperCase() {
        assertEquals("#2A1D5E", Color(red = 42, green = 29, blue = 94).toRgbHex())
    }
}
