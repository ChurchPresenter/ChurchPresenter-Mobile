package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.feedback.ToastHostState
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.model.IconButtonSize
import com.church.presenter.churchpresentermobile.composables.model.IconButtonStyle
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_delete_outlined
import com.church.presenter.churchpresentermobile.icons.ic_image_outlined
import com.church.presenter.churchpresentermobile.icons.ic_playlist_add
import com.church.presenter.churchpresentermobile.icons.ic_visibility
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.present.PhotoLibrary
import com.church.presenter.churchpresentermobile.present.SlideshowState
import com.church.presenter.churchpresentermobile.present.StandaloneEngine
import com.church.presenter.churchpresentermobile.present.StoredPhoto
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.action_add_to_schedule
import com.church.presenter.churchpresentermobile.strings.action_clear_display
import com.church.presenter.churchpresentermobile.strings.cd_delete
import com.church.presenter.churchpresentermobile.strings.pictures_no_items
import com.church.presenter.churchpresentermobile.strings.pictures_pick_from_device
import com.church.presenter.churchpresentermobile.strings.standalone_no_output
import com.church.presenter.churchpresentermobile.ui.BottomToastHost
import com.church.presenter.churchpresentermobile.ui.OnPhotoPickedCallback
import com.church.presenter.churchpresentermobile.ui.PhotoPickerLauncher
import com.church.presenter.churchpresentermobile.ui.addToScheduleWithToast
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.viewmodel.LocalPhotosViewModel
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * Photos from this device, projected by this device.
 *
 * The remote screen browses the desktop's picture folders. Standalone has no
 * desktop and therefore no folders, so this offers the phone's own picker
 * instead and projects straight from what comes back.
 *
 * @param library Shared with the presentation server, which serves the bytes.
 * @param presenter The local presenter.
 */
@Composable
fun LocalPhotosScreen(
    library: PhotoLibrary,
    presenter: StandaloneEngine?,
    modifier: Modifier = Modifier,
    /** Adds a photo to the service's running order; null leaves the button out. */
    onAddToSchedule: ((StoredPhoto) -> Unit)? = null,
    /** A photo to point out, by id, until [onPhotoOpened]: a tap in the schedule drawer. */
    openPhotoId: String? = null,
    onPhotoOpened: () -> Unit = {},
    /** Supplied by tests only; the screen owns its own otherwise. */
    providedViewModel: LocalPhotosViewModel? = null,
) {
    val colors = LocalAppColors.current
    val vm: LocalPhotosViewModel = providedViewModel
        ?: viewModel(key = "local_photos") {
            LocalPhotosViewModel(library, presenter, settings = AppSettings())
        }
    val photos by vm.photos.collectAsState()
    val canProject by vm.canProject.collectAsState()
    val projectingId by vm.projectingId.collectAsState()
    val slideshow by vm.slideshowState.collectAsState()
    val seconds by vm.seconds.collectAsState()
    val shuffle by vm.shuffle.collectAsState()

    val toastState = remember { ToastHostState() }
    val schedule = addToScheduleWithToast(toastState, onAddToSchedule) { it.fileName }
    val grid = rememberLazyGridState()
    var openedId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(openPhotoId) {
        if (openPhotoId != null) {
            openedId = openPhotoId
            val index = photos.indexOfFirst { it.id == openPhotoId }
            if (index >= 0) grid.scrollToItem(index)
            onPhotoOpened()
        }
    }

    Box(modifier) {
        Column(
            modifier = Modifier.fillMaxSize().background(colors.background).padding(AppTheme.spacing.spacing16),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
        ) {
            PhotoActions(
                showClear = projectingId != null,
                onPhotoPicked = vm::addPicked,
                onClear = vm::clearDisplay,
            )

            // Photos are fetched from the phone's own server by both displays, so
            // until it is up there is nothing to project and saying so beats a tap
            // that silently does nothing.
            if (!canProject) {
                Text(
                    text = stringResource(Res.string.standalone_no_output),
                    color = colors.muted,
                    style = AppTheme.typography.caption,
                    modifier = Modifier.testTag(LocalPhotosTags.PHOTOS_NO_SERVER),
                )
            }

            if (photos.isNotEmpty() || slideshow != SlideshowState.STOPPED) {
                SlideshowControls(
                    state = slideshow,
                    seconds = seconds,
                    shuffle = shuffle,
                    canStart = canProject,
                    onStart = vm::startSlideshow,
                    onPause = vm::toggleSlideshowPause,
                    onResume = vm::toggleSlideshowPause,
                    onStop = vm::stopSlideshow,
                    onSeconds = vm::setSeconds,
                    onShuffle = vm::setShuffle,
                )
            }

            MusicSection(presenter)

            if (photos.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(Res.string.pictures_no_items),
                        color = colors.muted,
                        style = AppTheme.typography.bodyMedium,
                        modifier = Modifier.testTag(LocalPhotosTags.PHOTOS_EMPTY),
                    )
                }
                return@Column
            }

            PhotoGrid(
                photos = photos,
                urlFor = { library.urlFor(it.id) },
                projectingId = projectingId,
                openedId = openedId,
                canProject = canProject,
                state = grid,
                onProject = vm::project,
                onRemove = { vm.remove(it.id) },
                onAddToSchedule = schedule,
            )
        }
        BottomToastHost(toastState)
    }
}

@Composable
private fun PhotoGrid(
    photos: List<StoredPhoto>,
    urlFor: (StoredPhoto) -> String?,
    projectingId: String?,
    openedId: String?,
    canProject: Boolean,
    state: LazyGridState,
    onProject: (StoredPhoto) -> Unit,
    onRemove: (StoredPhoto) -> Unit,
    onAddToSchedule: ((StoredPhoto) -> Unit)?,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 110.dp),
        state = state,
        contentPadding = PaddingValues(bottom = AppTheme.spacing.spacing16),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(photos, key = { it.id }) { photo ->
            PhotoTile(
                photo = photo,
                url = urlFor(photo),
                isProjecting = photo.id == projectingId,
                isOpened = photo.id == openedId,
                enabled = canProject,
                onClick = { onProject(photo) },
                onRemove = { onRemove(photo) },
                onAddToSchedule = onAddToSchedule?.let { add -> { add(photo) } },
            )
        }
    }
}

/** Add a photo from the device, and clear the display while one is showing. */
@Composable
private fun PhotoActions(showClear: Boolean, onPhotoPicked: OnPhotoPickedCallback, onClear: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10),
        modifier = Modifier.fillMaxWidth(),
    ) {
        PhotoPickerLauncher(
            onPhotoPicked = onPhotoPicked,
        ) { launch ->
            StandardButton(
                text = stringResource(Res.string.pictures_pick_from_device),
                onClick = launch,
                modifier = Modifier.weight(1f).testTag(LocalPhotosTags.PHOTOS_PICK),
                hierarchy = ButtonHierarchy.Secondary,
                intent = ButtonIntent.Neutral,
                icon = vectorResource(IconsRes.drawable.ic_image_outlined),
                fullWidth = true,
            )
        }
        if (showClear) {
            StandardButton(
                text = stringResource(Res.string.action_clear_display),
                onClick = onClear,
                modifier = Modifier.weight(1f).testTag(LocalPhotosTags.PHOTOS_CLEAR),
                hierarchy = ButtonHierarchy.Secondary,
                intent = ButtonIntent.Neutral,
                icon = vectorResource(IconsRes.drawable.ic_delete_outlined),
                fullWidth = true,
            )
        }
    }
}

@Composable
private fun PhotoTile(
    photo: StoredPhoto,
    url: String?,
    isProjecting: Boolean,
    isOpened: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    onAddToSchedule: (() -> Unit)?,
) {
    val colors = LocalAppColors.current
    val shape = AppTheme.shapes.radius12

    Box(
        modifier = Modifier
            .testTag(LocalPhotosTags.photo(photo.id))
            .aspectRatio(1f)
            .clip(shape)
            .background(colors.surface)
            .border(
                width = if (isProjecting || isOpened) 2.dp else 1.dp,
                color = when {
                    isProjecting -> colors.accent
                    isOpened -> colors.amber
                    else -> colors.borderSubtle
                },
                shape = shape,
            )
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = photo.fileName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            // No server, no thumbnail — name it rather than showing an empty tile.
            Text(
                text = photo.fileName,
                color = colors.muted,
                style = AppTheme.typography.caption,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.Center).padding(AppTheme.spacing.spacing08),
            )
        }

        IconButton(
            icon = vectorResource(IconsRes.drawable.ic_delete_outlined),
            contentDescription = stringResource(Res.string.cd_delete),
            onClick = onRemove,
            modifier = Modifier
                .testTag(LocalPhotosTags.photoRemove(photo.id))
                .align(Alignment.TopEnd)
                .padding(AppTheme.spacing.spacing04),
            style = IconButtonStyle.Tile,
            size = IconButtonSize.ExtraSmall,
        )
        if (onAddToSchedule != null) {
            IconButton(
                icon = vectorResource(IconsRes.drawable.ic_playlist_add),
                contentDescription = stringResource(Res.string.action_add_to_schedule),
                onClick = onAddToSchedule,
                modifier = Modifier
                    .testTag(LocalPhotosTags.photoSchedule(photo.id))
                    .align(Alignment.BottomEnd)
                    .padding(AppTheme.spacing.spacing04),
                style = IconButtonStyle.Tile,
                size = IconButtonSize.ExtraSmall,
            )
        }

        if (isProjecting) {
            Icon(
                imageVector = vectorResource(IconsRes.drawable.ic_visibility),
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier
                    .testTag(LocalPhotosTags.photoLive(photo.id))
                    .align(Alignment.BottomStart)
                    .padding(AppTheme.spacing.spacing08)
                    .size(18.dp),
            )
        }
    }
}
