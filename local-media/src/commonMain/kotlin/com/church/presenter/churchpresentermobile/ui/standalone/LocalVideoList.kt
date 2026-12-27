package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.chip.Tag
import com.church.presenter.churchpresentermobile.composables.dialog.AlertDialog
import com.church.presenter.churchpresentermobile.composables.menu.Menu
import com.church.presenter.churchpresentermobile.composables.menu.MenuItem
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.model.IconButtonSize
import com.church.presenter.churchpresentermobile.composables.model.ProgressStatus
import com.church.presenter.churchpresentermobile.composables.progress.LinearProgress
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_add
import com.church.presenter.churchpresentermobile.icons.ic_delete_outline_outlined
import com.church.presenter.churchpresentermobile.icons.ic_folder_outlined
import com.church.presenter.churchpresentermobile.icons.ic_photo_library_outlined
import com.church.presenter.churchpresentermobile.icons.ic_playlist_add
import com.church.presenter.churchpresentermobile.icons.ic_video_library_outlined
import com.church.presenter.churchpresentermobile.model.LocalVideo
import com.church.presenter.churchpresentermobile.model.VideoEndAction
import com.church.presenter.churchpresentermobile.network.PickedMediaFile
import com.church.presenter.churchpresentermobile.present.MAX_VIDEO_IMPORT_BYTES
import com.church.presenter.churchpresentermobile.present.VIDEO_IMPORT_EXTENSIONS
import com.church.presenter.churchpresentermobile.present.VideoLibrary
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.action_cancel
import com.church.presenter.churchpresentermobile.strings.library_delete
import com.church.presenter.churchpresentermobile.strings.local_media_add_video
import com.church.presenter.churchpresentermobile.strings.local_media_cd_delete
import com.church.presenter.churchpresentermobile.strings.local_media_delete_body
import com.church.presenter.churchpresentermobile.strings.local_media_delete_title
import com.church.presenter.churchpresentermobile.strings.local_media_empty_body
import com.church.presenter.churchpresentermobile.strings.local_media_empty_title
import com.church.presenter.churchpresentermobile.strings.local_media_fixing_sideways
import com.church.presenter.churchpresentermobile.strings.local_media_from_files
import com.church.presenter.churchpresentermobile.strings.local_media_from_photos
import com.church.presenter.churchpresentermobile.strings.local_media_importing
import com.church.presenter.churchpresentermobile.strings.local_media_loaded
import com.church.presenter.churchpresentermobile.strings.local_media_loops
import com.church.presenter.churchpresentermobile.strings.local_media_unsupported
import com.church.presenter.churchpresentermobile.strings.local_media_videos
import com.church.presenter.churchpresentermobile.strings.local_media_videos_summary
import com.church.presenter.churchpresentermobile.strings.media_add_to_schedule
import com.church.presenter.churchpresentermobile.ui.MediaFilePicker
import com.church.presenter.churchpresentermobile.ui.PhotosVideoPicker
import com.church.presenter.churchpresentermobile.ui.formatTime
import com.church.presenter.churchpresentermobile.ui.photosLibraryIsSeparate
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.viewmodel.LocalMediaViewModel
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

private const val PERCENT = 100
private const val SELECTED_FILL_ALPHA = 0.06f
private const val SELECTED_BORDER_ALPHA = 0.45f

/** Collects the list half's state and hands it to [LocalVideoListPane]. */
@Composable
internal fun ColumnScope.LocalVideoList(
    viewModel: LocalMediaViewModel,
    library: VideoLibrary,
    onAddToSchedule: ((LocalVideo) -> Unit)?,
    canCast: Boolean,
) {
    val videos by viewModel.videos.collectAsState()
    val state by viewModel.transportState.collectAsState()
    val importProgress by viewModel.importProgress.collectAsState()
    val fixProgress by viewModel.fixProgress.collectAsState()
    LocalVideoListPane(
        videos = videos,
        loadedId = state.video?.id,
        loopingId = state.video?.id?.takeIf { state.endAction == VideoEndAction.LOOP },
        supported = viewModel.isSupported,
        importProgress = importProgress,
        fixProgress = fixProgress,
        thumbnailPath = library::thumbnailPath,
        onSelect = viewModel::select,
        onDelete = viewModel::delete,
        onPicked = { viewModel.import(it, readyForTv = canCast) },
        onPickError = viewModel::showMessage,
        onAddToSchedule = onAddToSchedule,
    )
}

/**
 * The videos on this phone: a header with how many and how much space they
 * take, the Add button, and one row per clip — a 16:9 still with its length,
 * its name, and format · resolution · size, so the right clip is easy to find
 * under pressure. Tapping a row loads it into the player; Live is still a
 * separate, deliberate tap.
 */
@Composable
internal fun ColumnScope.LocalVideoListPane(
    videos: List<LocalVideo>,
    loadedId: String?,
    loopingId: String?,
    supported: Boolean,
    importProgress: Float?,
    thumbnailPath: (LocalVideo) -> String?,
    onSelect: (LocalVideo) -> Unit,
    onDelete: (LocalVideo) -> Unit,
    onPicked: (PickedMediaFile) -> Unit,
    onPickError: (String) -> Unit,
    onAddToSchedule: ((LocalVideo) -> Unit)? = null,
    fixProgress: Float? = null,
) {
    val colors = LocalAppColors.current
    var pendingDelete by remember { mutableStateOf<LocalVideo?>(null) }
    pendingDelete?.let { video ->
        DeleteVideoDialog(
            video,
            onConfirm = {
                onDelete(video)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(Res.string.local_media_videos).uppercase(),
            color = colors.muted,
            style = AppTheme.typography.overline,
            modifier = Modifier.weight(1f),
        )
        if (videos.isNotEmpty()) {
            Text(
                stringResource(
                    Res.string.local_media_videos_summary,
                    videos.size,
                    formatBytes(videos.sumOf { it.sizeBytes }),
                ),
                color = colors.muted,
                style = AppTheme.typography.labelSmall,
            )
        }
    }
    Spacer(Modifier.height(AppTheme.spacing.spacing10))
    if (!supported) {
        Text(
            stringResource(Res.string.local_media_unsupported),
            color = colors.muted,
            style = AppTheme.typography.caption,
        )
        return
    }
    AddVideoButton(importProgress, onPicked, onPickError, fixProgress = fixProgress)
    Spacer(Modifier.height(AppTheme.spacing.spacing12))
    if (videos.isEmpty()) {
        EmptyVideos()
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08)) {
        videos.forEach { video ->
            VideoRow(
                video = video,
                thumbnailPath = thumbnailPath(video),
                loaded = video.id == loadedId,
                looping = video.id == loopingId,
                onClick = { onSelect(video) },
                onDelete = { pendingDelete = video },
                onAddToSchedule = onAddToSchedule?.let { add -> { add(video) } },
            )
        }
    }
}

/**
 * Add video. Where the platform keeps the camera roll out of the file picker's
 * reach (iOS), a tap asks which: the photo library or Files. Elsewhere it opens
 * the file picker straight away, which already lists the gallery.
 *
 * `internal`, with [asksWhere] passed in, so the question can be tested where it is never asked.
 */
@Composable
internal fun AddVideoButton(
    importProgress: Float?,
    onPicked: (PickedMediaFile) -> Unit,
    onPickError: (String) -> Unit,
    fixProgress: Float?,
    asksWhere: Boolean = photosLibraryIsSeparate,
) {
    val onFile = onlyWhenPicked(onPicked)
    MediaFilePicker(
        onFilePicked = onFile,
        onError = onPickError,
        maxBytes = MAX_VIDEO_IMPORT_BYTES,
        extensions = VIDEO_IMPORT_EXTENSIONS,
    ) { openFiles ->
        PhotosVideoPicker(
            onFilePicked = onFile,
            onError = onPickError,
            maxBytes = MAX_VIDEO_IMPORT_BYTES,
        ) { openPhotos ->
            var choosing by remember { mutableStateOf(false) }
            Box {
                AddVideoRow(importProgress, fixProgress) {
                    if (asksWhere) choosing = true else openFiles()
                }
                Menu(expanded = choosing, onDismiss = { choosing = false }) {
                    MenuItem(
                        text = stringResource(Res.string.local_media_from_photos),
                        onClick = {
                            choosing = false
                            openPhotos()
                        },
                        modifier = Modifier.testTag(VideoTags.ADD_FROM_PHOTOS),
                        icon = vectorResource(IconsRes.drawable.ic_photo_library_outlined),
                    )
                    MenuItem(
                        text = stringResource(Res.string.local_media_from_files),
                        onClick = {
                            choosing = false
                            openFiles()
                        },
                        modifier = Modifier.testTag(VideoTags.ADD_FROM_FILES),
                        icon = vectorResource(IconsRes.drawable.ic_folder_outlined),
                    )
                }
            }
        }
    }
    if (importProgress != null) {
        Spacer(Modifier.height(AppTheme.spacing.spacing08))
        LinearProgress(
            progress = fixProgress ?: importProgress,
            status = ProgressStatus.Running,
        )
    }
}

/** A picker's answer, passed on unless nothing was chosen. `internal` for a test: no picker runs there. */
internal fun onlyWhenPicked(onPicked: (PickedMediaFile) -> Unit): (PickedMediaFile?) -> Unit = { it?.let(onPicked) }

@Composable
private fun AddVideoRow(importProgress: Float?, fixProgress: Float?, onClick: () -> Unit) {
    StandardButton(
        text = when {
            importProgress == null -> stringResource(Res.string.local_media_add_video)
            fixProgress != null ->
                stringResource(Res.string.local_media_fixing_sideways, (fixProgress * PERCENT).toInt())
            else -> stringResource(Res.string.local_media_importing, (importProgress * PERCENT).toInt())
        },
        onClick = onClick,
        modifier = Modifier.testTag(VideoTags.ADD),
        hierarchy = ButtonHierarchy.Secondary,
        intent = ButtonIntent.Neutral,
        icon = vectorResource(IconsRes.drawable.ic_add),
        enabled = importProgress == null,
        fullWidth = true,
    )
}

@Composable
private fun EmptyVideos() {
    val colors = LocalAppColors.current
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = AppTheme.spacing.spacing24).testTag(VideoTags.EMPTY),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            vectorResource(IconsRes.drawable.ic_video_library_outlined),
            contentDescription = null,
            tint = colors.dim,
            modifier = Modifier.size(36.dp),
        )
        Spacer(Modifier.height(AppTheme.spacing.spacing10))
        Text(
            stringResource(Res.string.local_media_empty_title),
            color = colors.text,
            style = AppTheme.typography.labelLarge,
        )
        Spacer(Modifier.height(AppTheme.spacing.spacing04))
        Text(
            stringResource(Res.string.local_media_empty_body),
            color = colors.muted,
            style = AppTheme.typography.caption,
        )
    }
}

@Composable
private fun VideoRow(
    video: LocalVideo,
    thumbnailPath: String?,
    loaded: Boolean,
    looping: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onAddToSchedule: (() -> Unit)?,
) {
    val colors = LocalAppColors.current
    val shape = AppTheme.shapes.radius16
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (loaded) colors.accent.copy(alpha = SELECTED_FILL_ALPHA) else colors.surface)
            .border(1.dp, if (loaded) colors.accent.copy(alpha = SELECTED_BORDER_ALPHA) else colors.border, shape)
            .testTag(VideoTags.row(video.id))
            .clickable(onClick = onClick)
            .padding(AppTheme.spacing.spacing10),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
    ) {
        VideoThumb(thumbnailPath, if (looping) "∞ ${formatTime(video.durationMs)}" else formatTime(video.durationMs))
        Column(Modifier.weight(1f)) {
            Text(
                video.title,
                color = colors.text,
                style = AppTheme.typography.bodyMediumSemiBold,
                // Two lines: the tablet's list pane is narrow, and "Countdown - 5 …"
                // does not tell one countdown from another.
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                videoDetails(video, looping, stringResource(Res.string.local_media_loops)),
                color = colors.muted,
                style = AppTheme.typography.caption,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (loaded) {
                Text(
                    "● " + stringResource(Res.string.local_media_loaded),
                    color = colors.accent,
                    style = AppTheme.typography.labelSmall,
                )
            }
        }
        Row {
            if (onAddToSchedule != null) {
                IconButton(
                    icon = vectorResource(IconsRes.drawable.ic_playlist_add),
                    contentDescription = stringResource(Res.string.media_add_to_schedule),
                    onClick = onAddToSchedule,
                    modifier = Modifier.testTag(VideoTags.schedule(video.id)),
                    size = IconButtonSize.ExtraSmall,
                )
            }
            IconButton(
                icon = vectorResource(IconsRes.drawable.ic_delete_outline_outlined),
                contentDescription = stringResource(Res.string.local_media_cd_delete),
                onClick = onDelete,
                modifier = Modifier.testTag(VideoTags.delete(video.id)),
                size = IconButtonSize.ExtraSmall,
            )
        }
    }
}

@Composable
private fun VideoThumb(path: String?, duration: String) {
    Box(
        modifier = Modifier
            .size(width = 96.dp, height = 54.dp)
            .clip(AppTheme.shapes.radius08)
            .background(Color.Black),
    ) {
        if (path != null) {
            AsyncImage(
                model = "file://$path",
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Tag(
            text = duration,
            modifier = Modifier.align(Alignment.BottomEnd).padding(AppTheme.spacing.spacing04),
            allCaps = false,
        )
    }
}

@Composable
private fun DeleteVideoDialog(video: LocalVideo, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        title = stringResource(Res.string.local_media_delete_title),
        onDismissRequest = onDismiss,
        confirm = {
            StandardButton(
                text = stringResource(Res.string.library_delete),
                onClick = onConfirm,
                modifier = Modifier.testTag(VideoTags.DELETE_CONFIRM),
                hierarchy = ButtonHierarchy.Tertiary,
                intent = ButtonIntent.Critical,
            )
        },
        text = stringResource(Res.string.local_media_delete_body, video.title),
        dismiss = {
            StandardButton(
                text = stringResource(Res.string.action_cancel),
                onClick = onDismiss,
                modifier = Modifier.testTag(VideoTags.DELETE_CANCEL),
                hierarchy = ButtonHierarchy.Tertiary,
                intent = ButtonIntent.Neutral,
            )
        },
    )
}
