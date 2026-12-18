package com.church.presenter.churchpresentermobile.ui.canvas

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.library.CanvasPictures
import com.church.presenter.churchpresentermobile.library.CanvasRepository
import com.church.presenter.churchpresentermobile.library.SavedCanvas
import com.church.presenter.churchpresentermobile.model.CanvasDocument
import com.church.presenter.churchpresentermobile.model.CanvasLogicFixtures.shape
import com.church.presenter.churchpresentermobile.model.CanvasPage
import com.church.presenter.churchpresentermobile.model.CanvasTool
import com.church.presenter.churchpresentermobile.model.ImageSource
import com.church.presenter.churchpresentermobile.testutil.InMemoryFileStorage
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.ui.exists
import com.church.presenter.churchpresentermobile.ui.showScreen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The canvas tab as the app shows it: its own view model, the canvas store and the picture
 * store, and the platform's pickers. On the desktop JVM the file picker reports a cancelled
 * pick as soon as it opens and the photo library opens nothing, which is what these rely on.
 */
@OptIn(ExperimentalTestApi::class)
class CanvasScreenTest {

    private val storage = InMemoryFileStorage()
    private val store = CanvasRepository(storage)
    private val pictures = CanvasPictures(storage, newKey = { "k" }, prepare = { it }, measure = { 4 to 3 })

    private val anyElement = SemanticsMatcher("an element on the page") { node ->
        node.config.getOrElseNullable(SemanticsProperties.TestTag) { null }?.startsWith("canvas:element:") == true
    }

    private fun ComposeUiTest.showTab() = showScreen {
        CanvasScreen(onBack = {}, projector = null, canProject = false, store = store, pictures = pictures)
    }

    @Test
    fun theCanvasOpensAsItWasLeft() = runComposeUiTest {
        store.save(SavedCanvas(document = CanvasDocument(pages = listOf(CanvasPage(listOf(shape("kept")))))))
        showTab()
        assertTrue(exists(CanvasTags.element("kept")))
    }

    @Test
    fun aCancelledPickFromFilesPlacesNothing() = runComposeUiTest {
        showTab()
        click(CanvasTags.tool(CanvasTool.IMAGE))
        click(CanvasTags.insertSource(ImageSource.FILES))
        waitForIdle()
        assertEquals(0, onAllNodes(anyElement).fetchSemanticsNodes().size, "nothing was picked, so nothing is placed")
    }

    @Test
    fun askingThePhotoLibraryPlacesNothingUntilAPhotoComesBack() = runComposeUiTest {
        showTab()
        click(CanvasTags.tool(CanvasTool.IMAGE))
        click(CanvasTags.insertSource(ImageSource.PHOTOS))
        waitForIdle()
        assertEquals(0, onAllNodes(anyElement).fetchSemanticsNodes().size)
    }
}
