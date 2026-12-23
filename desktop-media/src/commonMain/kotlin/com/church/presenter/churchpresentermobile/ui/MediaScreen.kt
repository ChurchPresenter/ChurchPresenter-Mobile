package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.feedback.ToastHostState
import com.church.presenter.churchpresentermobile.composables.surface.VerticalDivider
import com.church.presenter.churchpresentermobile.model.VideoCue
import com.church.presenter.churchpresentermobile.model.normalizeUrl
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.media_title
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.viewmodel.MediaViewModel
import com.church.presenter.churchpresentermobile.viewmodel.isShowing
import com.church.presenter.churchpresentermobile.viewmodel.previewsHere
import org.jetbrains.compose.resources.stringResource

/**
 * A position or duration as `m:ss`.
 *
 * `internal` so the clock the operator reads can be tested without a desktop
 * playing anything: a negative or absent position is reported by the desktop as
 * 0 or -1, and both have to read as the start rather than as "-1:-1".
 */
fun formatTime(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSec = ms / 1000
    val m = totalSec / 60
    val s = totalSec % 60
    return "$m:${s.toString().padStart(2, '0')}"
}

/**
 * Media tab — a *control surface* for media playing on the desktop, and a preview of a
 * video uploaded from this phone. Shows the live now-playing state and transport controls,
 * and lets the user send a network URL / uploaded file live or to the schedule.
 */
@Composable
fun MediaScreen(
    viewModel: MediaViewModel,
    canUploadFiles: Boolean,
    maxUploadMb: Int,
    modifier: Modifier = Modifier,
    /** Put the player and the send/load controls side by side. */
    twoPane: Boolean = false,
    /** Opens the schedule drawer. Only used in [twoPane], which owns its header. */
    onMenu: (() -> Unit)? = null,
    /** Opens settings. Only used in [twoPane], which owns its header. */
    onSettings: (() -> Unit)? = null,
    /** Plays a video on this phone, following a cue; muted or not. */
    videoPlayer: @Composable (url: String, cue: VideoCue?, muted: Boolean, modifier: Modifier) -> Unit =
        { _, _, _, _ -> },
) {
    val url by viewModel.url.collectAsState()
    val message by viewModel.message.collectAsState()
    val playback by viewModel.playback.collectAsState()
    val uploaded by viewModel.uploaded.collectAsState()
    val previewMedia by viewModel.preview.media.collectAsState()
    val previewPlayer by viewModel.preview.player.collectAsState()
    val previewCue by viewModel.preview.cue.collectAsState()
    val uploading by viewModel.uploading.collectAsState()
    val uploadProgress by viewModel.uploadProgress.collectAsState()
    val source by viewModel.source.collectAsState()
    val toastState = remember { ToastHostState() }

    val isLive = playback?.isLive == true
    val isPlaying = playback?.isPlaying == true
    val previewing = previewsHere(previewPlayer, playback, source)
    // The video the player is about, and its controls drive: the one here, or the desktop's.
    val shown = if (previewing) previewPlayer else playback
    val durationMs = shown?.durationMs ?: 0L
    val positionMs = shown?.positionMs ?: 0L
    // Out of sight, a preview must not play on.
    DisposableEffect(viewModel) { onDispose { viewModel.preview.pause() } }

    // Local scrub state so the seek bar doesn't jump while the user is dragging it.
    var scrubbing by remember { mutableStateOf(false) }
    var scrubValue by remember { mutableFloatStateOf(0f) }
    val progress = when {
        scrubbing -> scrubValue
        durationMs > 0L -> (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
        else -> 0f
    }

    MediaMessages(message, toastState, viewModel::clearMessage)

    // Read by both halves — the send actions name the URL the player composed,
    // so it cannot live inside either one.
    val composedUrl = normalizeUrl(url)

    // ── The two halves, each named once ──────────────────────────────────
    // A phone scrolls through both in one column; a tablet puts the player on
    // the left and everything that loads or sends media on the right.
    val playerPane: @Composable ColumnScope.() -> Unit = {
        MediaPlayerPane(
            playback = shown,
            source = source,
            composedUrl = composedUrl,
            uploaded = uploaded,
            progress = progress,
            scrubbing = scrubbing,
            scrubValue = scrubValue,
            onScrub = {
                scrubbing = true
                scrubValue = it
            },
            onScrubFinished = {
                viewModel.seekTo((scrubValue * durationMs).toLong())
                scrubbing = false
            },
            onStop = viewModel::stopPlayback,
            onBack10 = viewModel::seekBackward,
            onPlayPause = viewModel::playPause,
            onForward10 = viewModel::seekForward,
            onMute = viewModel::muteToggle,
            onVolume = viewModel::setVolume,
            previewing = previewing,
            video = previewMedia
                ?.takeIf { previewing || uploaded?.let { playback?.isShowing(it) } == true }
                ?.let { media ->
                    ShownVideo(media.still) { videoModifier ->
                        videoPlayer(media.url, previewCue, !previewing || shown?.muted == true, videoModifier)
                    }
                },
        )
    }
    val sendPane: @Composable ColumnScope.() -> Unit = {
        MediaSendPane(
            playback = playback,
            source = source,
            url = url,
            composedUrl = composedUrl,
            uploaded = uploaded,
            uploading = uploading,
            uploadProgress = uploadProgress,
            canUploadFiles = canUploadFiles,
            maxUploadMb = maxUploadMb,
            onAddToSchedule = viewModel::addToSchedule,
            onGoLive = viewModel::goLive,
            onClearScreen = viewModel::clearScreen,
            onSourceChange = viewModel::setSource,
            onUrlChange = viewModel::setUrl,
            onFilePicked = viewModel::uploadPicked,
            onPickError = viewModel::showMessage,
        )
    }

    if (twoPane) {
        MediaTwoPane(
            onMenu = onMenu,
            onSettings = onSettings,
            player = playerPane,
            send = sendPane,
            toastState = toastState,
            modifier = modifier,
        )
        return
    }

    MediaOnePane(player = playerPane, send = sendPane, toastState = toastState, modifier = modifier)
}

/** Shows each message once. */
@Composable
private fun MediaMessages(message: String?, toastState: ToastHostState, onShown: () -> Unit) {
    LaunchedEffect(message) {
        message?.let {
            toastState.show(it)
            onShown()
        }
    }
}

/** The phone's arrangement: the player, then everything that loads or sends media, in one scroll. */
@Composable
private fun MediaOnePane(
    player: @Composable ColumnScope.() -> Unit,
    send: @Composable ColumnScope.() -> Unit,
    toastState: ToastHostState,
    modifier: Modifier,
) {
    Box(modifier = modifier.fillMaxSize().background(AppTheme.colors.background)) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing16),
        ) {
            player()
            Spacer(Modifier.height(AppTheme.spacing.spacing20))
            send()
            Spacer(Modifier.height(AppTheme.spacing.spacing24))
        }

        BottomToastHost(toastState)
    }
}

/** Height of the strip the shell's top-right gear and mode badge occupy, as a [ScreenHeader] would. */
private val ShellControlsClearance = 48.dp

/**
 * The tablet's arrangement for the Media tab: the player on the left, and
 * everything that loads or sends media on the right.
 *
 * The split is by what the control *does*, not by hierarchy: the left half acts
 * on media that is already playing — scrub, pause, volume — and the right half
 * decides what plays next and where it goes. On a phone the second half sits
 * below the first, a scroll away from the transport an operator is watching.
 *
 * Only the right half scrolls. The player's own height is fixed by its 16:9
 * artwork, and a transport row that could scroll out of reach is exactly what the
 * phone layout already goes out of its way to prevent.
 *
 * `internal` for the same reason [MediaPlayerPane] is: so the arrangement can be
 * framed from plain data rather than from a live MediaViewModel.
 */
@Composable
fun MediaTwoPane(
    player: @Composable ColumnScope.() -> Unit,
    send: @Composable ColumnScope.() -> Unit,
    toastState: ToastHostState,
    modifier: Modifier = Modifier,
    onMenu: (() -> Unit)? = null,
    onSettings: (() -> Unit)? = null,
) {
    val colors = LocalAppColors.current
    Box(modifier = modifier.fillMaxSize().background(colors.background)) {
        Row(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                ScreenHeader(
                    title = stringResource(Res.string.media_title),
                    onMenu = onMenu,
                    onSettings = onSettings,
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing16),
                ) {
                    player()
                }
            }

            VerticalDivider(fullHeight = true)

            Column(
                modifier = Modifier
                    .width(MediaSendPaneWidth)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing16),
            ) {
                // The shell floats the window's gear and mode badge over the top-right
                // corner, which is this pane's top. Leave a header's worth of room so
                // the first control — Add video, the source picker — is not under them.
                Spacer(Modifier.statusBarsPadding().height(ShellControlsClearance))
                send()
                Spacer(Modifier.height(AppTheme.spacing.spacing24))
            }
        }

        BottomToastHost(toastState)
    }
}
