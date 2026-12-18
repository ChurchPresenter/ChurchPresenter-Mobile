package com.church.presenter.churchpresentermobile.ui.canvas

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.CanvasDocument
import com.church.presenter.churchpresentermobile.model.CanvasElement
import com.church.presenter.churchpresentermobile.model.CanvasPage
import com.church.presenter.churchpresentermobile.present.encodeCanvasFrame
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import com.church.presenter.churchpresentermobile.viewmodel.CanvasUiState
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * A placed picture is drawn from the picture store once it decodes; until then — and
 * for good, if its bytes are missing or will not decode — it is the striped card with its name.
 */
@OptIn(ExperimentalTestApi::class)
class CanvasPicturesShownTest {

    private fun picture(id: String, photo: String?, row: Int) =
        CanvasElement.Image(
            id,
            x = 100f,
            y = 60f + row * 220f,
            width = 320f,
            height = 180f,
            fileName = "$id.png",
            photo = photo,
        )

    @Test
    fun onlyAPictureThatDecodesReplacesItsPlaceholder() = runComposeUiTest {
        val png = assertNotNull(encodeCanvasFrame(ImageBitmap(4, 4)), "a real picture to keep")
        val kept = mapOf("good" to png, "broken" to byteArrayOf(1, 2, 3))
        val page = CanvasPage(
            listOf(
                picture("good", "good", 0),
                picture("broken", "broken", 1),
                picture("gone", "missing", 2),
                picture("unkept", null, 3),
            ),
        )
        mainClock.autoAdvance = false
        setContent {
            AppTheme(themeMode = ThemeMode.DARK) {
                CompositionLocalProvider(LocalCanvasPictures provides kept::get) {
                    Box(Modifier.fillMaxSize()) {
                        CanvasEditor(
                            CanvasUiState(document = CanvasDocument(pages = listOf(page))),
                            onIntent = {},
                            onBack = {},
                            canProject = false,
                        )
                    }
                }
            }
        }

        assertTrue(
            onAllNodes(hasText("good.png", substring = true)).fetchSemanticsNodes().isNotEmpty(),
            "a card until it decodes",
        )
        mainClock.autoAdvance = true
        fun showsCard(name: String) = onAllNodes(hasText(name, substring = true)).fetchSemanticsNodes().isNotEmpty()
        waitUntil(timeoutMillis = 5_000) { !showsCard("good.png") }
        assertTrue(showsCard("broken.png"), "bytes that will not decode stay a placeholder")
        assertTrue(showsCard("gone.png"), "a key the store has lost stays a placeholder")
        assertTrue(showsCard("unkept.png"), "a picture that was never kept stays a placeholder")
    }
}
