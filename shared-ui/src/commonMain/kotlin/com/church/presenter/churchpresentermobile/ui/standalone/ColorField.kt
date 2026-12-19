package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.church.presenter.churchpresentermobile.ui.HEX_RADIX

/** `#RGB` or `#RRGGBB`, with or without the hash. Null while the operator is still typing. */
fun parseHexColorOrNull(hex: String): Color? {
    val cleaned = hex.trim().removePrefix("#")
    val expanded = when (cleaned.length) {
        3 -> cleaned.map { "$it$it" }.joinToString("")
        6 -> cleaned
        else -> return null
    }
    if (!expanded.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) return null
    return runCatching { Color(("FF$expanded").toLong(HEX_RADIX)) }.getOrNull()
}

/**
 * Parses `#RRGGBB` / `#AARRGGBB`, falling back to [fallback] on anything else.
 *
 * Colors arrive from a theme the user may have typed by hand, so a malformed
 * value must degrade to a readable slide rather than crash the projector.
 */
fun parseHexColor(hex: String, fallback: Color): Color {
    val cleaned = hex.trim().removePrefix("#")
    if (cleaned.length != RGB_HEX_LENGTH && cleaned.length != ARGB_HEX_LENGTH) return fallback
    val value = cleaned.toLongOrNull(HEX_RADIX) ?: return fallback
    return if (cleaned.length == RGB_HEX_LENGTH) Color(value or OPAQUE_ALPHA) else Color(value)
}

private const val RGB_HEX_LENGTH = 6
private const val ARGB_HEX_LENGTH = 8

/** Alpha channel for a `#RRGGBB` color, which carries none of its own. */
private const val OPAQUE_ALPHA = 0xFF000000L
