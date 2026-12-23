package com.church.presenter.churchpresentermobile.ui.tv

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.model.Slide
import com.church.presenter.churchpresentermobile.tv.LiveState
import com.church.presenter.churchpresentermobile.tv.SourceKind
import com.church.presenter.churchpresentermobile.tv.TvSource
import com.church.presenter.churchpresentermobile.ui.awaitThat
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.ui.exists
import com.church.presenter.churchpresentermobile.ui.isShowing
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val PICK_TITLE = "Pick what to show"

/** How the pages fit a television, a tablet and a phone, and when a slide has the screen to itself. */
@OptIn(ExperimentalTestApi::class)
class TvPageLayoutTest {

    private val desktop = TvSource("Main hall", "192.168.1.10", 8765, SourceKind.DESKTOP)
    private val phone = TvSource("Pixel", "192.168.1.20", 8766)

    @Test
    fun aPhoneIsCompactEitherWayUpAndOnlyStackedUpright() {
        assertEquals(TvPageShape(compact = false, stacked = false), tvPageShape(960.dp, 540.dp))
        assertEquals(TvPageShape(compact = true, stacked = false), tvPageShape(852.dp, 393.dp))
        assertEquals(TvPageShape(compact = true, stacked = true), tvPageShape(393.dp, 852.dp))
    }

    @Test
    fun onlyASlideOrAPictureFillsTheScreen() {
        val slide = Slide(body = "Verse one")
        val picture = ImageBitmap(1, 1)
        val filling = listOf(
            LiveState.Showing(slide),
            LiveState.Picture(picture, 1),
            LiveState.Lost(slide),
            LiveState.Lost(null, picture),
        )
        val messages = listOf(LiveState.Lost(null), LiveState.Connecting, LiveState.Ended, LiveState.TooNew)

        filling.forEach { assertTrue(it.fillsScreen(), "$it") }
        messages.forEach { assertFalse(it.fillsScreen(), "$it") }
    }

    /** The list fills in as the network answers, and every row still reaches its own source. */
    private fun ComposeUiTest.checkSourcesAppear() {
        val picked = mutableListOf<TvSource>()
        var sources by mutableStateOf(emptyList<TvSource>())
        var last by mutableStateOf<TvSource?>(null)
        setContent { AppTheme { SourceList(sources, last) { picked += it } } }
        assertTrue(exists(TvTags.ADDRESS))
        assertFalse(exists(TvTags.source("Pixel")))

        sources = listOf(desktop, phone)
        awaitThat { exists(TvTags.source("Pixel")) }
        last = phone
        waitForIdle()
        click(TvTags.source("Main hall"))
        click(TvTags.source("Pixel"))

        assertEquals(listOf(desktop, phone), picked)
    }

    @Test
    fun whatIsFoundAppearsOnATelevision() = runComposeUiTest { checkSourcesAppear() }

    @Test
    fun whatIsFoundAppearsOnAPhone() =
        runDesktopComposeUiTest(width = 393, height = 852) { checkSourcesAppear() }

    @Test
    fun aPageSaysItsTitleUnlessAHeaderAlreadyDoes() = runComposeUiTest {
        var headed by mutableStateOf(false)
        var compact by mutableStateOf(false)
        setContent {
            AppTheme {
                val title = @Composable {
                    TvPageTitle(PICK_TITLE, TvPageShape(compact, stacked = false))
                }
                if (headed) TvHeadedPage("Header", onBack = {}, filled = false) { title() } else title()
            }
        }
        assertTrue(isShowing(PICK_TITLE))

        compact = true
        waitForIdle()
        assertTrue(isShowing(PICK_TITLE))

        headed = true
        awaitThat { isShowing("Header") }
        assertFalse(isShowing(PICK_TITLE))
    }
}
