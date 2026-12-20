package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_stop
import com.church.presenter.churchpresentermobile.model.MediaPlaybackState
import com.church.presenter.churchpresentermobile.viewmodel.MediaSource
import com.church.presenter.churchpresentermobile.viewmodel.UploadedMedia
import org.jetbrains.compose.resources.vectorResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val LOOP = "loop"

/** The player's pieces as the phone's own player uses them, and the two panes holding an uploaded file. */
@OptIn(ExperimentalTestApi::class)
class MediaPlayerPartsTest {

    private val clip = UploadedMedia("/media/clip.mp4", "Baptism clip", "local")

    @Composable
    private fun Player(source: MediaSource, uploaded: UploadedMedia?, playback: MediaPlaybackState? = null) {
        Column {
            MediaPlayerPane(
                playback = playback,
                source = source,
                composedUrl = "",
                uploaded = uploaded,
                progress = 0f,
                scrubbing = false,
                scrubValue = 0f,
                onScrub = {},
                onScrubFinished = {},
                onStop = {},
                onBack10 = {},
                onPlayPause = {},
                onForward10 = {},
                onMute = {},
                onVolume = {},
            )
        }
    }

    @Composable
    private fun Send(source: MediaSource, uploaded: UploadedMedia?, playback: MediaPlaybackState? = null) {
        Column {
            MediaSendPane(
                playback = playback,
                source = source,
                url = "",
                composedUrl = "",
                uploaded = uploaded,
                uploading = false,
                uploadProgress = 0f,
                canUploadFiles = true,
                maxUploadMb = 200,
                onAddToSchedule = {},
                onGoLive = {},
                onClearScreen = {},
                onSourceChange = {},
                onUrlChange = {},
                onFilePicked = {},
                onPickError = {},
            )
        }
    }

    @Test
    fun aPreviewIsShownInTheFrameLiveOrNot() = runComposeUiTest {
        var live by mutableStateOf(false)
        showScreen {
            MediaArtwork(loaded = true, isLive = live, modifier = Modifier.testTag("frame")) { Text("Preview") }
        }
        assertTrue(exists("frame") && isShowing("Preview"))
        assertFalse(exists(UiTags.MEDIA_ON_SCREEN))

        live = true

        awaitThat { exists(UiTags.MEDIA_ON_SCREEN) }
        assertTrue(isShowing("Preview"))
    }

    @Test
    fun aToggleCanBePressedWhetherItIsOnOrOff() = runComposeUiTest {
        var active by mutableStateOf(false)
        var enabled by mutableStateOf(true)
        showScreen {
            CircleControl(
                icon = vectorResource(IconsRes.drawable.ic_stop),
                label = "Loop",
                diameter = 46.dp,
                enabled = enabled,
                modifier = Modifier.testTag(LOOP),
                active = active,
                onClick = { active = !active },
            )
        }

        click(LOOP)
        awaitThat { active }
        tagged(LOOP).assertIsEnabled()
        click(LOOP)
        awaitThat { !active }

        enabled = false
        waitForIdle()
        tagged(LOOP).assertIsNotEnabled()
    }

    @Test
    fun aPlainControlNeedsNothingButAnIconAndAnAction() = runComposeUiTest {
        var pressed = 0
        showScreen {
            CircleControl(vectorResource(IconsRes.drawable.ic_stop), "Stop", 46.dp, enabled = true) { pressed++ }
        }

        onNode(hasContentDescription("Stop")).performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(1, pressed)
    }

    @Test
    fun theVolumeIsANumberOnlyWhenAskedFor() = runComposeUiTest {
        var percent by mutableStateOf(false)
        showScreen { MediaVolume(volume = 0.42f, enabled = true, onVolume = {}, showPercent = percent) }
        assertFalse(isShowing("42%"))

        percent = true

        awaitThat { isShowing("42%") }
    }

    @Test
    fun whileDraggingTheClockFollowsTheThumb() = runComposeUiTest {
        var dragging by mutableStateOf(false)
        showScreen {
            Column {
                MediaSeekBar(
                    progress = 0.5f,
                    positionMs = 5_000,
                    durationMs = 60_000,
                    enabled = true,
                    scrubbing = dragging,
                    scrubValue = 0.5f,
                    onScrub = {},
                    onScrubFinished = {},
                )
            }
        }
        tagged(UiTags.MEDIA_POSITION).assertTextContains("0:05")

        dragging = true

        waitForIdle()
        tagged(UiTags.MEDIA_POSITION).assertTextContains("0:30")
    }

    @Test
    fun anUploadedFileIsNamedInThePlayer() = runComposeUiTest {
        var uploaded by mutableStateOf<UploadedMedia?>(null)
        showScreen { Player(MediaSource.UPLOAD, uploaded) }
        assertFalse(isShowing("Baptism clip"))

        uploaded = clip

        awaitThat { isShowing("Baptism clip") }
        tagged(UiTags.MEDIA_PLAY_PAUSE).assertIsNotEnabled()
    }

    @Test
    fun aFileUploadedEarlierIsNotNamedWhileAUrlIsTheSource() = runComposeUiTest {
        showScreen {
            Column {
                Player(MediaSource.URL, clip)
                Send(MediaSource.URL, clip)
            }
        }

        assertFalse(isShowing("Baptism clip"))
    }

    @Test
    fun theUploadedFileIsWhatWouldBeSent() = runComposeUiTest {
        showScreen { Send(MediaSource.UPLOAD, clip) }

        tagged(UiTags.MEDIA_WILL_SEND).assertTextContains("Baptism clip", substring = true)
    }

    @Test
    fun anUntitledClipOnTheDesktopCanStillBeSent() = runComposeUiTest {
        var playback by mutableStateOf<MediaPlaybackState?>(null)
        showScreen { Send(MediaSource.URL, null, playback) }
        val nothing = onNodeWithTag(UiTags.MEDIA_WILL_SEND).fetchSemanticsNode().config[SemanticsProperties.Text]

        playback = MediaPlaybackState(isLoaded = true, source = "/media/clip.mp4", title = "")

        waitForIdle()
        val sending = onNodeWithTag(UiTags.MEDIA_WILL_SEND).fetchSemanticsNode().config[SemanticsProperties.Text]
        assertTrue(sending != nothing, sending.toString())
    }

    @Test
    fun theUploadButtonIsStillOfferedAfterAPickThatChoseNothing() = runComposeUiTest {
        showScreen { Send(MediaSource.UPLOAD, null) }

        click(UiTags.MEDIA_UPLOAD)

        tagged(UiTags.MEDIA_UPLOAD).assertIsEnabled()
    }
}
