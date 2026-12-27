package com.church.presenter.churchpresentermobile.screenshot.fonts

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * Text inside [PinnedFonts] is as wide as the same text in the bundled font, named outright.
 * This is what fails if a Compose release changes what `ComposeFontCollection` reaches into.
 */
@OptIn(ExperimentalTestApi::class)
class PinnedFontsTest {

    private fun bundled(file: String, weight: FontWeight = FontWeight.Normal): FontFamily {
        val bytes = checkNotNull(javaClass.getResourceAsStream("/fonts/$file")).use { it.readBytes() }
        return FontFamily(Font(file, bytes, weight))
    }

    @Composable
    private fun Sample(tag: String, family: FontFamily, weight: FontWeight = FontWeight.Normal) {
        BasicText(
            "WWWWWWWWWW iiiiiiiiii",
            Modifier.testTag(tag),
            style = TextStyle(fontSize = 20.sp, fontFamily = family, fontWeight = weight),
        )
    }

    private fun ComposeUiTest.widthOf(tag: String): Int = onNodeWithTag(tag).fetchSemanticsNode().size.width

    @Test
    fun everyFamilyIsDrawnInTheBundledFonts() = runComposeUiTest {
        setContent {
            PinnedFonts {
                Column {
                    Sample("dejaVu", bundled("DejaVuSans.ttf"))
                    Sample("sans", FontFamily.SansSerif)
                    Sample("dejaVuBold", bundled("DejaVuSans-Bold.ttf", FontWeight.Bold), FontWeight.Bold)
                    Sample("sansBold", FontFamily.SansSerif, FontWeight.Bold)
                    Sample("dejaVuMono", bundled("DejaVuSansMono.ttf"))
                    Sample("mono", FontFamily.Monospace)
                    Sample("dejaVuSerif", bundled("DejaVuSerif.ttf"))
                    Sample("serif", FontFamily.Serif)
                    Sample("cursive", FontFamily.Cursive)
                }
            }
        }

        assertEquals(widthOf("dejaVu"), widthOf("sans"))
        assertEquals(widthOf("dejaVuBold"), widthOf("sansBold"))
        assertEquals(widthOf("dejaVuMono"), widthOf("mono"))
        assertEquals(widthOf("dejaVuSerif"), widthOf("serif"))
        assertEquals(widthOf("dejaVu"), widthOf("cursive"))
    }

    @Test
    fun aDialogsTextIsPinnedToo() = runComposeUiTest {
        setContent {
            PinnedFonts {
                Dialog(onDismissRequest = {}) {
                    Column {
                        Sample("dejaVu", bundled("DejaVuSans.ttf"))
                        Sample("sans", FontFamily.SansSerif)
                    }
                }
            }
        }

        assertEquals(widthOf("dejaVu"), widthOf("sans"))
    }

    @Test
    fun aFileThatIsMissingOrNotAFontIsNamed() {
        val missing = assertFailsWith<IllegalStateException> { bundledFace("Nothing.ttf") }
        val notAFont = assertFailsWith<IllegalStateException> { bundledFace("DejaVu-LICENSE.txt") }

        assertEquals("fonts/Nothing.ttf is missing", missing.message)
        assertEquals("fonts/DejaVu-LICENSE.txt is not a font", notAFont.message)
    }
}
