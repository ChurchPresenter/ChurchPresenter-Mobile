package com.church.presenter.churchpresentermobile.composables

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.math.abs
import kotlin.test.assertTrue

private const val CHANNEL_TOLERANCE = 1
private const val BYTE = 0xFF

/**
 * Asserts [actual] is [expected] to within one step per channel. The design's worked-out
 * hover and pressed hexes were rounded by hand; the mix computes in floats.
 */
internal fun assertColorNear(expected: Color, actual: Color, message: String = "") {
    val e = expected.toArgb()
    val a = actual.toArgb()
    val close = listOf(24, 16, 8, 0).all { shift ->
        abs((e shr shift and BYTE) - (a shr shift and BYTE)) <= CHANNEL_TOLERANCE
    }
    assertTrue(close, "$message expected ${hex(e)} but was ${hex(a)}")
}

private fun hex(argb: Int) = "#" + argb.toUInt().toString(16).uppercase().padStart(8, '0')
