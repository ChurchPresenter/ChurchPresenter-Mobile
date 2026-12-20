package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.tv.FoundService
import com.church.presenter.churchpresentermobile.tv.TvSource
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.ui.exists
import com.church.presenter.churchpresentermobile.ui.tagged
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import com.church.presenter.churchpresentermobile.viewmodel.TvPickerViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The phone's list of TVs while the presentation starts, TVs come and go, and one stops answering. */
@OptIn(ExperimentalTestApi::class)
class TvPickerChangingTest {

    private val lobby = FoundService("Lobby", "192.168.1.31", 8771)
    private val youth = FoundService("Youth hall", "192.168.1.32", 8771)

    @Test
    fun aTvIsOfferedOnceThePhonePresentsAndSaysHowItWent() = runComposeUiTest {
        var tvs by mutableStateOf(listOf(lobby))
        var canSend by mutableStateOf(false)
        var showing by mutableStateOf<String?>(null)
        var failed by mutableStateOf<String?>(null)
        var theme by mutableStateOf(ThemeMode.DARK)
        var round by mutableStateOf(1)
        val sent = mutableListOf<String>()
        val stopped = mutableListOf<String>()
        setContent {
            val now = round
            AppTheme(themeMode = theme) {
                TvPickerContent(
                    tvs,
                    canSend,
                    showing,
                    failed,
                    onSend = { sent += "${it.name} $now" },
                    onStop = { stopped += "${it.name} $now" },
                )
            }
        }
        tagged(TvPickerTags.tv("Lobby")).assertIsNotEnabled()

        canSend = true
        tvs = listOf(lobby, youth)
        waitForIdle()
        tagged(TvPickerTags.tv("Youth hall")).assertIsEnabled()
        click(TvPickerTags.tv("Youth hall"))

        showing = "Youth hall"
        round = 2
        theme = ThemeMode.LIGHT
        waitForIdle()
        click(TvPickerTags.tvStop("Youth hall"))
        assertEquals(listOf("Youth hall 1"), sent)
        assertEquals(listOf("Youth hall 2"), stopped)

        failed = "Youth hall"
        waitForIdle()
        assertTrue(exists(TvPickerTags.tvFailed("Youth hall")))

        tvs = emptyList()
        showing = null
        failed = null
        waitForIdle()
        assertTrue(exists(TvPickerTags.TVS_EMPTY))
        assertFalse(exists(TvPickerTags.tv("Lobby")))
    }

    @Test
    fun thePickerFindsItsOwnTvsWhicheverViewModelItIsGiven() = runComposeUiTest {
        // Nothing can be found on this machine, so both show how to get a TV onto the network.
        var source by mutableStateOf<TvSource?>(null)
        var given by mutableStateOf<TvPickerViewModel?>(null)
        setContent {
            AppTheme {
                TvPicker(source, providedViewModel = given)
                TvPicker(source, Modifier.testTag(SECOND))
            }
        }
        assertTrue(exists(TvPickerTags.TVS_EMPTY))
        assertTrue(exists(SECOND))

        source = TvSource("Pixel", "192.168.1.20", 8766)
        given = TvPickerViewModel(show = { _, _ -> Result.success(Unit) }, clear = { Result.success(Unit) })
        waitForIdle()

        assertTrue(exists(TvPickerTags.TVS_EMPTY))
        assertFalse(exists(TvPickerTags.TVS_NEED_SOURCE))
    }

    private companion object {
        const val SECOND = "second picker"
    }
}
