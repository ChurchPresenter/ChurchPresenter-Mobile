package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.church.presenter.churchpresentermobile.composables.button.FloatingActionButton
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.chip.Tag
import com.church.presenter.churchpresentermobile.composables.feedback.ToastHostState
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_play_arrow
import com.church.presenter.churchpresentermobile.icons.ic_repeat
import com.church.presenter.churchpresentermobile.icons.ic_rotate_right
import com.church.presenter.churchpresentermobile.model.LocalVideo
import com.church.presenter.churchpresentermobile.model.VideoCue
import com.church.presenter.churchpresentermobile.model.VideoEndAction
import com.church.presenter.churchpresentermobile.model.VideoSound
import com.church.presenter.churchpresentermobile.present.LocalVideoFiles
import com.church.presenter.churchpresentermobile.present.StandaloneEngine
import com.church.presenter.churchpresentermobile.present.VideoLibrary
import com.church.presenter.churchpresentermobile.present.VideoTransport
import com.church.presenter.churchpresentermobile.present.VideoTransportState
import com.church.presenter.churchpresentermobile.present.canStandUp
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.local_media_cd_loop
import com.church.presenter.churchpresentermobile.strings.local_media_fix_sideways
import com.church.presenter.churchpresentermobile.strings.local_media_fixing_sideways
import com.church.presenter.churchpresentermobile.strings.media_cd_play
import com.church.presenter.churchpresentermobile.ui.BottomToastHost
import com.church.presenter.churchpresentermobile.ui.CircleControl
import com.church.presenter.churchpresentermobile.ui.MediaArtwork
import com.church.presenter.churchpresentermobile.ui.MediaSeekBar
import com.church.presenter.churchpresentermobile.ui.MediaTransportRow
import com.church.presenter.churchpresentermobile.ui.MediaTwoPane
import com.church.presenter.churchpresentermobile.ui.MediaVolume
import com.church.presenter.churchpresentermobile.ui.addToScheduleWithToast
import com.church.presenter.churchpresentermobile.ui.formatTime
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.viewmodel.LocalMediaViewModel
import com.church.presenter.churchpresentermobile.viewmodel.LocalVideoStatus
import com.church.presenter.churchpresentermobile.viewmodel.VideoAction
import com.church.presenter.churchpresentermobile.viewmodel.open
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

private const val PERCENT = 100

/** How strongly the paused preview is dimmed under its play button. */
private const val PAUSED_SCRIM_ALPHA = 0.25f

/**
 * The standalone Media tab: videos stored on this phone, and a player that puts
 * one on the hall screen.
 *
 * Laid out as the remote Media tab is, so an operator who knows one knows the
 * other: the player on top — the same artwork, scrubber, transport and volume —
 * and what to play next below it (beside it on a tablet). Where remote sends a
 * URL or an upload to the desktop, this lists the videos copied onto the device.
 *
 * Owns its own ViewModel per the project rule. The library, transport and
 * engine are plain collaborators that outlive the tab, so a clip keeps playing
 * when the operator goes to the Bible.
 */
@Composable
fun LocalMediaScreen(
    library: VideoLibrary,
    transport: VideoTransport,
    engine: StandaloneEngine,
    modifier: Modifier = Modifier,
    twoPane: Boolean = false,
    onMenu: (() -> Unit)? = null,
    onSettings: (() -> Unit)? = null,
    /** Adds a video to the service's running order; null leaves the button out. */
    onAddToSchedule: ((LocalVideo) -> Unit)? = null,
    /** A video to load into the player, by id, until [onVideoOpened]: a tap in the schedule drawer. */
    openVideoId: String? = null,
    onVideoOpened: () -> Unit = {},
    /**
     * False while the device cannot keep sound to itself — an iPad or iPhone with
     * a TV on AirPlay or a cable, where iOS sends every sound the app makes to the
     * TV. "This phone" is not offered then.
     */
    phoneSoundAvailable: Boolean = true,
    /** Whether this build can cast: some Cast TVs play an upright video lying down, so it can be fixed. */
    canCast: Boolean = false,
    /** Supplied by tests only; the screen owns its own otherwise. */
    providedViewModel: LocalMediaViewModel? = null,
) {
    val viewModel: LocalMediaViewModel = providedViewModel
        ?: viewModel(key = "local-media") { LocalMediaViewModel(library, transport, engine) }
    val colors = LocalAppColors.current
    val message by viewModel.message.collectAsState()
    val toastState = remember { ToastHostState() }
    LaunchedEffect(message) {
        message?.let {
            toastState.show(it)
            viewModel.clearMessage()
        }
    }

    LaunchedEffect(canCast) {
        if (canCast) viewModel.keepReadyForTv()
    }
    LaunchedEffect(openVideoId) {
        if (openVideoId != null) {
            viewModel.open(openVideoId)
            onVideoOpened()
        }
    }
    val schedule = addToScheduleWithToast(toastState, onAddToSchedule) { it.title }

    val player: @Composable ColumnScope.() -> Unit = { LocalPlayer(viewModel, library, phoneSoundAvailable, canCast) }
    val list: @Composable ColumnScope.() -> Unit = { LocalVideoList(viewModel, library, schedule, canCast) }

    if (twoPane) {
        MediaTwoPane(
            player = player,
            send = list,
            toastState = toastState,
            modifier = modifier,
            onMenu = onMenu,
            onSettings = onSettings,
        )
        return
    }
    Box(modifier = modifier.fillMaxSize().background(colors.background)) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing16),
        ) {
            player()
            Spacer(Modifier.height(AppTheme.spacing.spacing24))
            list()
            Spacer(Modifier.height(AppTheme.spacing.spacing24))
        }
        BottomToastHost(toastState)
    }
}

/** Collects what the player half needs and hands it to [LocalPlayerPane] as plain values. */
@Composable
private fun ColumnScope.LocalPlayer(
    viewModel: LocalMediaViewModel,
    library: VideoLibrary,
    phoneSoundAvailable: Boolean,
    canCast: Boolean,
) {
    val state by viewModel.transportState.collectAsState()
    val status by viewModel.status.collectAsState()
    val positionMs by viewModel.positionMs.collectAsState()
    val previewCue by viewModel.previewCue.collectAsState()
    val onScreen by viewModel.isOnScreen.collectAsState()
    val blank by viewModel.isBlank.collectAsState()
    LocalPlayerPane(
        state = state,
        status = status,
        positionMs = positionMs,
        previewCue = previewCue,
        thumbnailPath = state.video?.let(library::thumbnailPath),
        onScreen = onScreen,
        blank = blank,
        onAction = viewModel::onAction,
        cueNow = viewModel::currentCue,
        phoneSoundAvailable = phoneSoundAvailable,
    )
    if (canCast && state.video?.let(library::canStandUp) == true) {
        val progress by viewModel.fixProgress.collectAsState()
        Spacer(Modifier.height(AppTheme.spacing.spacing12))
        FixSidewaysButton(progress, onFix = { viewModel.onAction(VideoAction.FixSideways) })
    }
}

/** Makes an upright video play upright on every TV; counts up while it works. */
@Composable
internal fun FixSidewaysButton(progress: Float?, onFix: () -> Unit) {
    StandardButton(
        text = if (progress == null) {
            stringResource(Res.string.local_media_fix_sideways)
        } else {
            stringResource(Res.string.local_media_fixing_sideways, (progress * PERCENT).toInt())
        },
        onClick = onFix,
        modifier = Modifier.testTag(VideoTags.FIX_SIDEWAYS),
        enabled = progress == null,
        hierarchy = ButtonHierarchy.Tertiary,
        icon = vectorResource(IconsRes.drawable.ic_rotate_right),
    )
}

/**
 * The player half, from plain values — `internal` so a test can frame every
 * state without a running transport.
 */
@Composable
internal fun ColumnScope.LocalPlayerPane(
    state: VideoTransportState,
    status: LocalVideoStatus,
    positionMs: Long,
    previewCue: VideoCue?,
    thumbnailPath: String?,
    onScreen: Boolean,
    blank: Boolean,
    onAction: (VideoAction) -> Unit,
    cueNow: () -> VideoCue? = { previewCue },
    phoneSoundAvailable: Boolean = true,
) {
    // Losing the option while it is chosen — a TV just connected over AirPlay —
    // falls back to the hall screen, which is where iOS sends the sound anyway.
    LaunchedEffect(phoneSoundAvailable, state.sound) {
        if (!phoneSoundAvailable && state.sound == VideoSound.PHONE) onAction(VideoAction.SetSound(VideoSound.HALL))
    }
    val loaded = state.isLoaded
    val duration = state.durationMs
    var scrubbing by remember { mutableStateOf(false) }
    var scrubValue by remember { mutableFloatStateOf(0f) }
    val progress = when {
        scrubbing -> scrubValue
        duration > 0L -> (positionMs.toFloat() / duration).coerceIn(0f, 1f)
        else -> 0f
    }

    MediaArtwork(
        isLive = onScreen && !blank,
        modifier = Modifier.testTag(VideoTags.PREVIEW),
    ) {
        // Fresh at the moment the preview is built or the transport changes, never
        // the position from whenever a button was last pressed.
        val cue = remember(previewCue) { cueNow() }
        VideoPreview(state, positionMs, cue, thumbnailPath, onPlay = { onAction(VideoAction.TogglePlay) })
    }
    Spacer(Modifier.height(AppTheme.spacing.spacing16))
    VideoNowPlaying(title = state.video?.title, status = status)
    Spacer(Modifier.height(AppTheme.spacing.spacing12))
    MediaSeekBar(
        progress = progress,
        positionMs = positionMs,
        durationMs = duration,
        enabled = loaded,
        scrubbing = scrubbing,
        scrubValue = scrubValue,
        onScrub = {
            scrubbing = true
            scrubValue = it
        },
        onScrubFinished = {
            onAction(VideoAction.SeekTo((scrubValue * duration).toLong()))
            scrubbing = false
        },
    )
    Spacer(Modifier.height(AppTheme.spacing.spacing10))
    MediaTransportRow(
        loaded = loaded,
        isPlaying = state.playing,
        onStop = { onAction(VideoAction.Stop) },
        onBack10 = { onAction(VideoAction.Back10) },
        onPlayPause = { onAction(VideoAction.TogglePlay) },
        onForward10 = { onAction(VideoAction.Forward10) },
    ) {
        CircleControl(
            vectorResource(IconsRes.drawable.ic_repeat),
            stringResource(Res.string.local_media_cd_loop),
            46.dp,
            enabled = loaded,
            active = state.endAction == VideoEndAction.LOOP,
            modifier = Modifier.testTag(VideoTags.LOOP),
            onClick = { onAction(VideoAction.ToggleLoop) },
        )
    }
    Spacer(Modifier.height(AppTheme.spacing.spacing16))
    MediaVolume(
        volume = state.volume,
        enabled = loaded,
        onVolume = { onAction(VideoAction.SetVolume(it)) },
        showPercent = true,
    )
    Spacer(Modifier.height(AppTheme.spacing.spacing16))
    VideoScreenActions(loaded = loaded, onScreen = onScreen, blank = blank, onAction = onAction)
    Spacer(Modifier.height(AppTheme.spacing.spacing16))
    VideoOptionsCard(
        endAction = state.endAction,
        sound = state.sound,
        enabled = loaded,
        onEndAction = { onAction(VideoAction.SetEndAction(it)) },
        onSound = { onAction(VideoAction.SetSound(it)) },
        phoneSoundAvailable = phoneSoundAvailable,
    )
}

/**
 * Inside the 16:9 box: the clip itself once it has started, its still before
 * then, a play button over a paused picture, and the clock in the corner.
 *
 * The preview is the real file, muted unless the sound is meant to come from
 * the phone — never a mock-up of what the room sees.
 */
@Composable
private fun BoxScope.VideoPreview(
    state: VideoTransportState,
    positionMs: Long,
    cue: VideoCue?,
    thumbnailPath: String?,
    onPlay: () -> Unit,
) {
    val url = state.url
    val started = state.playing || positionMs > 0L
    if (url != null && started) {
        OutputVideoView(
            url = LocalVideoFiles.playable(url),
            cue = cue,
            modifier = Modifier.fillMaxSize(),
            muted = state.sound != VideoSound.PHONE,
            // "This phone" means the phone, even with a TV on its HDMI port or a Cast
            // screen attached — both of which take every app's sound by default.
            soundOnDevice = true,
        )
    } else if (thumbnailPath != null) {
        AsyncImage(
            model = "file://$thumbnailPath",
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
    }
    if (!state.isLoaded) return
    if (!state.playing) PlayOverlay(onPlay)
    Tag(
        text = "${formatTime(positionMs)} / ${formatTime(state.durationMs)}",
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(AppTheme.spacing.spacing08)
            .testTag(VideoTags.TIME),
        allCaps = false,
    )
}

@Composable
private fun BoxScope.PlayOverlay(onPlay: () -> Unit) {
    Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = PAUSED_SCRIM_ALPHA)))
    FloatingActionButton(
        icon = vectorResource(IconsRes.drawable.ic_play_arrow),
        contentDescription = stringResource(Res.string.media_cd_play),
        onClick = onPlay,
        modifier = Modifier.align(Alignment.Center).testTag(VideoTags.PLAY_OVERLAY),
        circular = true,
    )
}
