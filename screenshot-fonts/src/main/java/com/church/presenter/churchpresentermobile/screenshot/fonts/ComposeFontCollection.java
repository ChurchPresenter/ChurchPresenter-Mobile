package com.church.presenter.churchpresentermobile.screenshot.fonts;

import androidx.compose.ui.text.font.FontFamily;
import androidx.compose.ui.text.font.FontFamilyResolver_sikioKt;
import androidx.compose.ui.text.font.GenericFontFamily;
import androidx.compose.ui.text.font.SkiaFontLoader;
import androidx.compose.ui.text.platform.FontCache;
import androidx.compose.ui.text.platform.PlatformFont_skikoKt;
import org.jetbrains.skia.FontMgr;
import org.jetbrains.skia.paragraph.FontCollection;

/**
 * A Compose font resolver that asks {@code fonts} for a family before the system, and the name
 * Compose asks the system for a generic family by on this platform.
 *
 * <p>In Java because Compose marks these classes {@code internal}: they are public in the bytecode,
 * and only the Kotlin compiler refuses them. A Compose release that changes them breaks this file's
 * compile or fails {@code PinnedFontsTest}.
 */
final class ComposeFontCollection {
    private ComposeFontCollection() {
    }

    static FontFamily.Resolver resolverLookingFirstIn(FontMgr fonts) {
        SkiaFontLoader loader = new SkiaFontLoader(new FontCache());
        ((FontCollection) loader.getFontCollection()).setDynamicFontManager(fonts);
        return FontFamilyResolver_sikioKt.createPlatformFontFamilyResolver(loader);
    }

    /** The first name Compose looks {@code family} up by here: {@code .AppleSystemUIFont} on macOS. */
    static String systemName(GenericFontFamily family) {
        return PlatformFont_skikoKt.getAliases(family).get(0);
    }
}
