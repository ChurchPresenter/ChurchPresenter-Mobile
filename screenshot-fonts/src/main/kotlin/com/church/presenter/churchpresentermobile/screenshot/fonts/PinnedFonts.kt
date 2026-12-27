package com.church.presenter.churchpresentermobile.screenshot.fonts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.font.FontFamily
import org.jetbrains.skia.Data
import org.jetbrains.skia.FontMgr
import org.jetbrains.skia.Typeface
import org.jetbrains.skia.paragraph.TypefaceFontProvider

/**
 * Draws [content]'s text in the DejaVu fonts, so a screenshot is the same picture on any Mac: Apple
 * revises the system fonts with macOS releases.
 */
@Composable
fun PinnedFonts(content: @Composable () -> Unit) {
    val resolver = remember { ComposeFontCollection.resolverLookingFirstIn(bundledFaces) }
    CompositionLocalProvider(LocalFontFamilyResolver provides resolver, content = content)
}

/** The bundled faces, regular and bold, under the names this platform's system fonts have. */
private val bundledFaces: FontMgr by lazy {
    TypefaceFontProvider().apply {
        mapOf(
            FontFamily.SansSerif to "DejaVuSans",
            FontFamily.Serif to "DejaVuSerif",
            FontFamily.Monospace to "DejaVuSansMono",
            FontFamily.Cursive to "DejaVuSans",
        ).forEach { (family, file) ->
            val name = ComposeFontCollection.systemName(family)
            registerTypeface(bundledFace("$file.ttf"), name)
            registerTypeface(bundledFace("$file-Bold.ttf"), name)
        }
    }
}

/** The font in `resources/fonts/[file]`. */
internal fun bundledFace(file: String): Typeface {
    val stream = ComposeFontCollection::class.java.getResourceAsStream("/fonts/$file")
        ?: error("fonts/$file is missing")
    val data = Data.makeFromBytes(stream.readBytes())
    return FontMgr.default.makeFromData(data) ?: error("fonts/$file is not a font")
}
