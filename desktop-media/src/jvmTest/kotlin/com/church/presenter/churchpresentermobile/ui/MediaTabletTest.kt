package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.composables.feedback.ToastHostState
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.MediaPlaybackState
import com.church.presenter.churchpresentermobile.network.ServerEventService
import com.church.presenter.churchpresentermobile.network.WsMessageType
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.viewmodel.MediaViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The Media tab on a tablet: the player and the send controls side by side, under a header of its own. */
@OptIn(ExperimentalTestApi::class)
class MediaTabletTest {

    private val playing = MediaPlaybackState(
        isLoaded = true,
        isPlaying = true,
        title = "Welcome video",
        durationMs = 60_000,
        positionMs = 5_000,
    )

    private fun vmWith(sender: FakeWsSender = FakeWsSender()): MediaViewModel {
        val settings = AppSettings(InMemorySettingsStorage())
        return MediaViewModel(
            appSettings = settings,
            eventService = ServerEventService(settings),
            sender = sender,
            playbackState = MutableStateFlow(playing),
        )
    }

    @Test
    fun thePlayerAndTheSendControlsAreBothOnScreen() = runComposeUiTest {
        showScreen {
            MediaScreen(viewModel = vmWith(), canUploadFiles = true, maxUploadMb = 200, twoPane = true)
        }

        assertTrue(isShowing("Welcome video"))
        assertTrue(exists(UiTags.MEDIA_PLAY_PAUSE))
        assertTrue(exists(UiTags.MEDIA_GO_LIVE))
    }

    @Test
    fun itsHeaderOpensTheScheduleAndTheSettings() = runComposeUiTest {
        val opened = mutableListOf<String>()
        showScreen {
            MediaScreen(
                viewModel = vmWith(),
                canUploadFiles = true,
                maxUploadMb = 200,
                modifier = Modifier.fillMaxSize(),
                twoPane = true,
                onMenu = { opened += "schedule" },
                onSettings = { opened += "settings" },
            )
        }

        click(UiTags.HEADER_MENU)
        click(UiTags.HEADER_SETTINGS)

        assertEquals(listOf("schedule", "settings"), opened)
    }

    @Test
    fun aScreenWithNowhereToGoHasNoHeaderButtons() = runComposeUiTest {
        showScreen {
            MediaTwoPane(player = { Text("Player") }, send = { Text("Send") }, toastState = ToastHostState())
        }

        assertTrue(isShowing("Player") && isShowing("Send"))
        assertFalse(exists(UiTags.HEADER_MENU))
        assertFalse(exists(UiTags.HEADER_SETTINGS))
    }

    @Test
    fun thePhoneLayoutHasNoHeaderOfItsOwn() = runComposeUiTest {
        showScreen {
            MediaScreen(
                viewModel = vmWith(),
                canUploadFiles = true,
                maxUploadMb = 200,
                twoPane = false,
                onMenu = {},
                onSettings = {},
            )
        }

        assertTrue(exists(UiTags.MEDIA_PLAY_PAUSE))
        assertFalse(exists(UiTags.HEADER_MENU))
    }

    @Test
    fun theTransportDrivesTheDesktopFromATabletToo() = runComposeUiTest {
        val sender = FakeWsSender()
        val vm = vmWith(sender)
        showScreen { MediaScreen(viewModel = vm, canUploadFiles = true, maxUploadMb = 200, twoPane = true) }

        tagged(UiTags.MEDIA_VOLUME).performSemanticsAction(SemanticsActions.SetProgress) { it(0.25f) }

        awaitThat { sender.calls.isNotEmpty() }
        assertEquals(WsMessageType.MEDIA_SET_VOLUME, sender.lastType)
        assertEquals("0.25", sender.lastPayload)
    }
}
