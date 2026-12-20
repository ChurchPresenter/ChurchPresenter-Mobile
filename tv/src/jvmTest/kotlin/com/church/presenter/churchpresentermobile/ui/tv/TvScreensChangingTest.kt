package com.church.presenter.churchpresentermobile.ui.tv

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.Slide
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.tv.DesktopOutput
import com.church.presenter.churchpresentermobile.tv.LiveState
import com.church.presenter.churchpresentermobile.tv.SourceKind
import com.church.presenter.churchpresentermobile.tv.TvSource
import com.church.presenter.churchpresentermobile.ui.awaitThat
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.ui.exists
import com.church.presenter.churchpresentermobile.ui.isShowing
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The TV's screens while what they show changes under whoever holds the remote. */
@OptIn(ExperimentalTestApi::class)
class TvScreensChangingTest {

    private val phone = TvSource("Pixel", "127.0.0.1", 1)
    private val desktop = TvSource("Main hall", "127.0.0.1", 2, SourceKind.DESKTOP)
    private var theme by mutableStateOf(ThemeMode.DARK)

    @Test
    fun theHomeScreenStaysPutWhileTheAppAroundItChanges() = runComposeUiTest {
        val settings = AppSettings(InMemorySettingsStorage()).apply { tvSignageOn = true }
        var debug by mutableStateOf(false)
        var exit by mutableStateOf<(() -> Unit)?>(null)
        setContent { TestTvApp(settings, isDebugBuild = debug, onExit = exit) }

        assertTrue(exists(TvTags.HOME_LIVE), "signage was on, but this device cannot play it")

        debug = true
        exit = {}
        waitForIdle()
        click(TvTags.HOME_BOOT)
        waitForIdle()

        assertTrue(settings.tvStartOnBoot)
        assertTrue(exists(TvTags.HOME_SIGNAGE))
    }

    @Test
    fun whatIsFoundReplacesTheSearchAndWhatIsGoneLeavesTheList() = runComposeUiTest {
        var sources by mutableStateOf(emptyList<TvSource>())
        var last by mutableStateOf<TvSource?>(null)
        val picked = mutableListOf<String>()
        var note by mutableStateOf("")
        setContent {
            val heard = note
            AppTheme(themeMode = theme) { SourceList(sources, last, onPick = { picked += it.name + heard }) }
        }
        assertTrue(isShowing("Looking"))

        sources = listOf(desktop, phone)
        last = phone
        waitForIdle()
        assertFalse(isShowing("Looking"))

        theme = ThemeMode.LIGHT
        note = "!"
        waitForIdle()
        click(TvTags.source("Pixel"))
        assertEquals(listOf("Pixel!"), picked)

        sources = listOf(desktop)
        waitForIdle()
        assertFalse(exists(TvTags.source("Pixel")))
        assertTrue(exists(TvTags.source("Main hall")))
    }

    @Test
    fun aCardThatCannotBeChosenYetCanBeOnceItHasSomethingToDo() = runComposeUiTest {
        var title by mutableStateOf("Signage")
        var body by mutableStateOf<String?>("Soon")
        var onClick by mutableStateOf<(() -> Unit)?>(null)
        var pressed = 0
        setContent {
            AppTheme(themeMode = theme) { TvCard(title, body, onClick) }
        }
        assertTrue(isShowing("Soon"))

        onClick = { pressed++ }
        body = null
        title = "Playlists"
        theme = ThemeMode.LIGHT
        waitForIdle()

        assertTrue(isShowing("Playlists"))
        assertFalse(isShowing("Soon"))
        assertEquals(0, pressed)
    }

    @Test
    fun choosingAnotherComputerAsksThatOneForItsOutputs() = runComposeUiTest {
        var asking by mutableStateOf(desktop)
        val asked = mutableListOf<String>()
        val picked = mutableListOf<TvSource>()
        var note by mutableStateOf("")
        setContent {
            val heard = note
            AppTheme(themeMode = theme) {
                OutputPicker(asking, onPick = { picked += it.copy(name = it.name + heard) }, find = { source, _ ->
                    asked += source.name
                    listOf(DesktopOutput(1, needsKey = false), DesktopOutput(2, needsKey = source.name == "Youth hall"))
                })
            }
        }
        awaitThat { exists(TvTags.output(1)) }
        assertFalse(exists(TvTags.OUTPUT_KEY))

        theme = ThemeMode.LIGHT
        note = "!"
        waitForIdle()
        asking = desktop.copy(name = "Youth hall")
        awaitThat { exists(TvTags.OUTPUT_KEY) }
        click(TvTags.output(2))

        assertEquals(listOf("Main hall", "Youth hall"), asked)
        assertEquals(listOf("Youth hall!" to 2), picked.map { it.name to it.output })
    }

    @Test
    fun theLiveScreenFollowsTheSourceFromSlideToPictureToWaiting() = runComposeUiTest {
        var state by mutableStateOf<LiveState>(LiveState.Showing(Slide(body = "Verse one")))
        var name by mutableStateOf("Pixel")
        setContent { AppTheme(themeMode = theme) { TvLiveContent(state, name, slideWords) } }
        assertTrue(isShowing("Verse one"))

        state = LiveState.Lost(Slide(body = "Verse one"))
        waitForIdle()
        assertTrue(isShowing("Verse one"), "the room keeps the last slide")
        awaitThat { exists(TvTags.STATUS) }
        name = "Pixel 9"
        theme = ThemeMode.LIGHT
        waitForIdle()
        assertTrue(isShowing("Pixel 9"))

        val picture = ImageBitmap(2, 2)
        listOf(1, 2).forEach {
            state = LiveState.Picture(picture, version = it)
            waitForIdle()
        }
        assertFalse(isShowing("Verse one"))
        state = LiveState.Connecting
        name = "Main hall"
        waitForIdle()
        assertTrue(isShowing("Connecting to Main hall"))
    }

    @Test
    fun theLiveScreenAndItsCardFollowAChangeOfSource() = runComposeUiTest {
        var source by mutableStateOf(phone)
        var state by mutableStateOf<LiveState>(LiveState.Connecting)
        setContent {
            AppTheme(themeMode = theme) {
                TvLiveScreen(source, slideWords)
                TvInfoOverlay(source, state)
            }
        }
        assertTrue(isShowing("Phone"))

        source = desktop
        state = LiveState.Ended
        theme = ThemeMode.LIGHT
        waitForIdle()

        assertTrue(isShowing("Computer"))
        assertFalse(isShowing("Phone"))
        assertTrue(exists(TvTags.LIVE))
    }

    @Test
    fun signageCardsFollowWhatTheyAreGiven() = runComposeUiTest {
        var code by mutableStateOf("123456")
        var title by mutableStateOf("First Church")
        var logo by mutableStateOf<Any?>(null)
        setContent {
            PairingCard(code)
            IdleCard(title, logo)
            TvMessage(title, Modifier.testTag(MESSAGE))
        }
        assertTrue(isShowing("123456"))
        assertTrue(exists(MESSAGE))

        code = "654321"
        title = ""
        logo = ByteArray(0)
        waitForIdle()

        assertTrue(isShowing("654321"))
        assertFalse(isShowing("First Church"))
    }

    private companion object {
        const val MESSAGE = "message"
    }
}
