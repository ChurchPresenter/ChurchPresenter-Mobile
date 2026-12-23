package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.button.FloatingActionButton
import com.church.presenter.churchpresentermobile.composables.chip.Tag
import com.church.presenter.churchpresentermobile.composables.model.TagIntent
import com.church.presenter.churchpresentermobile.composables.selection.Slider
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_forward10
import com.church.presenter.churchpresentermobile.icons.ic_pause
import com.church.presenter.churchpresentermobile.icons.ic_play_arrow
import com.church.presenter.churchpresentermobile.icons.ic_replay10
import com.church.presenter.churchpresentermobile.icons.ic_stop
import com.church.presenter.churchpresentermobile.icons.ic_volume_off
import com.church.presenter.churchpresentermobile.icons.ic_volume_up
import com.church.presenter.churchpresentermobile.model.MediaPlaybackState
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.media_cd_back10
import com.church.presenter.churchpresentermobile.strings.media_cd_forward10
import com.church.presenter.churchpresentermobile.strings.media_cd_mute
import com.church.presenter.churchpresentermobile.strings.media_cd_pause
import com.church.presenter.churchpresentermobile.strings.media_cd_play
import com.church.presenter.churchpresentermobile.strings.media_cd_stop
import com.church.presenter.churchpresentermobile.strings.media_local_ready
import com.church.presenter.churchpresentermobile.strings.media_no_media_loaded
import com.church.presenter.churchpresentermobile.strings.media_on_screen
import com.church.presenter.churchpresentermobile.strings.media_pick_to_upload
import com.church.presenter.churchpresentermobile.strings.media_playing
import com.church.presenter.churchpresentermobile.strings.media_playing_on_desktop
import com.church.presenter.churchpresentermobile.strings.media_subtitle_empty
import com.church.presenter.churchpresentermobile.strings.media_subtitle_url
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.viewmodel.MediaSource
import com.church.presenter.churchpresentermobile.viewmodel.UploadedMedia
import com.church.presenter.churchpresentermobile.viewmodel.mediaKindFrom
import com.church.presenter.churchpresentermobile.viewmodel.mediaTitleFrom
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import kotlin.math.roundToInt

/** The artwork box's shape. */
private const val ARTWORK_ASPECT = 16f / 9f

/** How dark a paused picture gets, so the play button stands out on it. */
private const val PAUSED_SCRIM_ALPHA = 0.35f

/** A transport glyph, as a fraction of the button it sits in. */
private const val GLYPH_TO_BUTTON = 0.42f

/** How strongly an active toggle's circle is tinted. */
private const val ACTIVE_FILL_ALPHA = 0.14f

private const val PERCENT_SCALE = 100f

/**
 * Everything that acts on media the desktop has already loaded: its picture, what it
 * is called, the seek bar, the transport row and the volume.
 *
 * Takes the [MediaPlaybackState] whole rather than a dozen unpacked flags. Every
 * value below comes off it, and passing it as one keeps "what the desktop says
 * is playing" a single thing that is either there or not.
 *
 * @param previewing [playback] is the preview on this phone, not the desktop.
 * @param video The video this phone can show. Null for what it has no file of, and then there is no
 *   box: it would only ever be black.
 */
@Composable
internal fun ColumnScope.MediaPlayerPane(
    playback: MediaPlaybackState?,
    source: MediaSource,
    composedUrl: String,
    uploaded: UploadedMedia?,
    progress: Float,
    scrubbing: Boolean,
    scrubValue: Float,
    onScrub: (Float) -> Unit,
    onScrubFinished: () -> Unit,
    onStop: () -> Unit,
    onBack10: () -> Unit,
    onPlayPause: () -> Unit,
    onForward10: () -> Unit,
    onMute: () -> Unit,
    onVolume: (Float) -> Unit,
    previewing: Boolean = false,
    video: ShownVideo? = null,
) {
    val loaded = playback?.isLoaded == true
    val isLive = playback?.isLive == true

    if (video != null) {
        MediaArtwork(isLive = isLive, modifier = Modifier.testTag(UiTags.MEDIA_PICTURE)) {
            VideoBox(
                video,
                playing = playback?.isPlaying == true,
                started = (playback?.positionMs ?: 0L) > 0L,
                onPlayPause,
            )
        }
        Spacer(Modifier.height(AppTheme.spacing.spacing16))
    }
    MediaNowPlaying(
        playback = playback,
        source = source,
        composedUrl = composedUrl,
        uploaded = uploaded,
        // The picture carries it when there is one.
        showsOnScreen = isLive && video == null,
        previewing = previewing,
    )

    Spacer(Modifier.height(AppTheme.spacing.spacing12))
    MediaSeekBar(
        progress = progress,
        positionMs = playback?.positionMs ?: 0L,
        durationMs = playback?.durationMs ?: 0L,
        enabled = loaded,
        scrubbing = scrubbing,
        scrubValue = scrubValue,
        onScrub = onScrub,
        onScrubFinished = onScrubFinished,
    )

    Spacer(Modifier.height(AppTheme.spacing.spacing10))
    MediaTransport(
        loaded = loaded,
        isPlaying = playback?.isPlaying == true,
        muted = playback?.muted == true,
        onStop = onStop,
        onBack10 = onBack10,
        onPlayPause = onPlayPause,
        onForward10 = onForward10,
        onMute = onMute,
    )

    Spacer(Modifier.height(AppTheme.spacing.spacing16))
    MediaVolume(volume = playback?.volume ?: 1f, enabled = loaded, onVolume = onVolume)
}

/** A video this phone can show: [still] until it plays, then [player]. */
internal class ShownVideo(val still: ImageBitmap, val player: @Composable (Modifier) -> Unit)

/** The video itself, with a play button over it while it is not playing. */
@Composable
private fun BoxScope.VideoBox(video: ShownVideo, playing: Boolean, started: Boolean, onPlay: () -> Unit) {
    if (playing || started) {
        video.player(Modifier.fillMaxSize())
    } else {
        Image(
            bitmap = video.still,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
        )
    }
    if (playing) return
    Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = PAUSED_SCRIM_ALPHA)))
    FloatingActionButton(
        icon = vectorResource(IconsRes.drawable.ic_play_arrow),
        contentDescription = stringResource(Res.string.media_cd_play),
        onClick = onPlay,
        modifier = Modifier.align(Alignment.Center).testTag(UiTags.MEDIA_PLAY_OVERLAY),
        circular = true,
    )
}

/**
 * The 16:9 box at the top of a player that has a picture to show, which is [content].
 *
 * The frame turns red with [isLive], matching the ON SCREEN pill, so the one thing
 * the room can see is unmistakable at a glance.
 */
@Composable
fun MediaArtwork(
    isLive: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = LocalAppColors.current
    val shape = AppTheme.shapes.radius16
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(ARTWORK_ASPECT)
            .clip(shape)
            .background(Color.Black)
            .border(
                width = if (isLive) 2.dp else 1.dp,
                color = if (isLive) colors.danger else colors.border,
                shape = shape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        content()
        if (isLive) OnScreenTag(Modifier.align(Alignment.TopStart).padding(AppTheme.spacing.spacing12))
    }
}

/** Says the room can see this now. */
@Composable
private fun OnScreenTag(modifier: Modifier = Modifier) {
    Tag(
        text = stringResource(Res.string.media_on_screen),
        modifier = modifier.testTag(UiTags.MEDIA_ON_SCREEN),
        intent = TagIntent.Danger,
    )
}

/**
 * What is loaded, and where it came from.
 *
 * Four cases in each line, and they are not the same four: the title falls back
 * to the URL's own file name, while the subtitle is the one that says whether
 * this is playing on the desktop already or only picked here.
 */
@Composable
private fun MediaNowPlaying(
    playback: MediaPlaybackState?,
    source: MediaSource,
    composedUrl: String,
    uploaded: UploadedMedia?,
    showsOnScreen: Boolean,
    previewing: Boolean,
) {
    val colors = LocalAppColors.current
    val loaded = playback?.isLoaded == true
    val playingLabel = stringResource(Res.string.media_playing)
    val hasUpload = source == MediaSource.UPLOAD && uploaded != null
    val hasUrl = source == MediaSource.URL && composedUrl.isNotBlank()

    val title = when {
        loaded -> playback.title.ifBlank { playingLabel }
        hasUpload -> uploaded.title
        hasUrl -> mediaTitleFrom(composedUrl)
        else -> stringResource(Res.string.media_no_media_loaded)
    }
    val subtitle = when {
        previewing -> stringResource(Res.string.media_local_ready)
        loaded -> stringResource(Res.string.media_playing_on_desktop)
        hasUpload -> stringResource(Res.string.media_local_ready)
        source == MediaSource.UPLOAD -> stringResource(Res.string.media_pick_to_upload)
        hasUrl -> stringResource(Res.string.media_subtitle_url, mediaKindFrom(composedUrl))
        else -> stringResource(Res.string.media_subtitle_empty)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            color = colors.text,
            style = AppTheme.typography.bodyLargeSemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).testTag(UiTags.MEDIA_TITLE),
        )
        if (showsOnScreen) OnScreenTag()
    }
    Spacer(Modifier.height(AppTheme.spacing.spacing06))
    Text(
        subtitle,
        color = colors.muted,
        style = AppTheme.typography.caption,
        modifier = Modifier.testTag(UiTags.MEDIA_SUBTITLE),
    )
}

/**
 * The scrub bar and the two times under it.
 *
 * While [scrubbing] the position shown is the thumb's, not the desktop's: the
 * desktop keeps reporting where it actually is, and letting that through would
 * drag the thumb back out from under the finger.
 */
@Composable
fun MediaSeekBar(
    progress: Float,
    positionMs: Long,
    durationMs: Long,
    enabled: Boolean,
    scrubbing: Boolean,
    scrubValue: Float,
    onScrub: (Float) -> Unit,
    onScrubFinished: () -> Unit,
) {
    val colors = LocalAppColors.current
    Slider(
        value = progress,
        modifier = Modifier.testTag(UiTags.MEDIA_SEEK),
        enabled = enabled && durationMs > 0L,
        onValueChange = onScrub,
        onValueChangeFinished = onScrubFinished,
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        val shownPos = if (scrubbing) (scrubValue * durationMs).toLong() else positionMs
        Text(
            formatTime(shownPos),
            color = colors.secondary,
            style = AppTheme.typography.caption,
            modifier = Modifier.testTag(UiTags.MEDIA_POSITION),
        )
        Text(
            formatTime(durationMs),
            color = colors.muted,
            style = AppTheme.typography.caption,
            modifier = Modifier.testTag(UiTags.MEDIA_DURATION),
        )
    }
}

/** Stop, back ten, play/pause, forward ten, mute. */
@Composable
private fun MediaTransport(
    loaded: Boolean,
    isPlaying: Boolean,
    muted: Boolean,
    onStop: () -> Unit,
    onBack10: () -> Unit,
    onPlayPause: () -> Unit,
    onForward10: () -> Unit,
    onMute: () -> Unit,
) {
    MediaTransportRow(
        loaded = loaded,
        isPlaying = isPlaying,
        onStop = onStop,
        onBack10 = onBack10,
        onPlayPause = onPlayPause,
        onForward10 = onForward10,
    ) {
        CircleControl(
            vectorResource(if (muted) IconsRes.drawable.ic_volume_off else IconsRes.drawable.ic_volume_up),
            stringResource(Res.string.media_cd_mute),
            46.dp,
            enabled = loaded,
            modifier = Modifier.testTag(UiTags.MEDIA_MUTE),
            onClick = onMute,
        )
    }
}

/**
 * Stop, back ten, play/pause, forward ten — and one more control at the end:
 * mute for the desktop's player, loop for the phone's own.
 */
@Composable
fun MediaTransportRow(
    loaded: Boolean,
    isPlaying: Boolean,
    onStop: () -> Unit,
    onBack10: () -> Unit,
    onPlayPause: () -> Unit,
    onForward10: () -> Unit,
    trailing: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing16, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleControl(
            vectorResource(IconsRes.drawable.ic_stop),
            stringResource(Res.string.media_cd_stop),
            46.dp,
            enabled = loaded,
            modifier = Modifier.testTag(UiTags.MEDIA_STOP),
            onClick = onStop,
        )
        CircleControl(
            vectorResource(IconsRes.drawable.ic_replay10),
            stringResource(Res.string.media_cd_back10),
            52.dp,
            enabled = loaded,
            modifier = Modifier.testTag(UiTags.MEDIA_BACK_10),
            onClick = onBack10,
        )
        // Big play/pause — the one control reached for without looking.
        FloatingActionButton(
            icon = vectorResource(if (isPlaying) IconsRes.drawable.ic_pause else IconsRes.drawable.ic_play_arrow),
            contentDescription = stringResource(if (isPlaying) Res.string.media_cd_pause else Res.string.media_cd_play),
            onClick = onPlayPause,
            modifier = Modifier.testTag(UiTags.MEDIA_PLAY_PAUSE),
            enabled = loaded,
            circular = true,
        )
        CircleControl(
            vectorResource(IconsRes.drawable.ic_forward10),
            stringResource(Res.string.media_cd_forward10),
            52.dp,
            enabled = loaded,
            modifier = Modifier.testTag(UiTags.MEDIA_FORWARD_10),
            onClick = onForward10,
        )
        trailing()
    }
}

/**
 * The volume slider. [showPercent] adds the number at the end, for the phone's
 * own player, where the operator is setting what the room hears rather than
 * nudging a desktop's mixer.
 */
@Composable
fun MediaVolume(
    volume: Float,
    enabled: Boolean,
    onVolume: (Float) -> Unit,
    showPercent: Boolean = false,
) {
    val colors = LocalAppColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10),
    ) {
        Icon(
            vectorResource(IconsRes.drawable.ic_volume_up),
            contentDescription = null,
            tint = colors.muted,
            modifier = Modifier.size(18.dp),
        )
        Slider(
            value = volume,
            enabled = enabled,
            onValueChange = onVolume,
            modifier = Modifier.weight(1f).testTag(UiTags.MEDIA_VOLUME),
        )
        if (showPercent) {
            Text(
                "${(volume * PERCENT_SCALE).roundToInt()}%",
                color = colors.muted,
                style = AppTheme.typography.labelSmall,
                textAlign = TextAlign.End,
                modifier = Modifier.width(40.dp),
            )
        }
    }
}

/**
 * A round icon button, dimmed and inert when there is nothing loaded to act on.
 * [active] marks a toggle that is on — loop, here — in the accent colour.
 */
@Composable
fun CircleControl(
    icon: ImageVector,
    label: String,
    diameter: Dp,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = LocalAppColors.current
    Box(
        modifier = modifier
            .size(diameter)
            .clip(AppTheme.shapes.full)
            .background(if (active) colors.accent.copy(alpha = ACTIVE_FILL_ALPHA) else colors.surface)
            .border(1.dp, if (active) colors.accent else colors.border, AppTheme.shapes.full)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = when {
                !enabled -> colors.dim
                active -> colors.accent
                else -> colors.secondary
            },
            modifier = Modifier.size(diameter * GLYPH_TO_BUTTON),
        )
    }
}
