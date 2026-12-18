package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.ImageLoader
import coil3.compose.AsyncImagePainter
import coil3.compose.LocalPlatformContext
import coil3.compose.SubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Scale
import com.church.presenter.churchpresentermobile.composables.button.FloatingActionButton
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.feedback.ToastHostState
import com.church.presenter.churchpresentermobile.composables.list.PullToRefresh
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.model.ProgressStatus
import com.church.presenter.churchpresentermobile.composables.model.SpinnerSize
import com.church.presenter.churchpresentermobile.composables.model.UploadOverlayLabels
import com.church.presenter.churchpresentermobile.composables.progress.ProgressSpinner
import com.church.presenter.churchpresentermobile.composables.progress.UploadOverlay
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_add_photo_alternate
import com.church.presenter.churchpresentermobile.icons.ic_block
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.PictureImage
import com.church.presenter.churchpresentermobile.model.PicturesFolder
import com.church.presenter.churchpresentermobile.network.ServerEventService
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.action_cancel
import com.church.presenter.churchpresentermobile.strings.cd_waiting_for_desktop
import com.church.presenter.churchpresentermobile.strings.pictures_loading_error
import com.church.presenter.churchpresentermobile.strings.pictures_no_items
import com.church.presenter.churchpresentermobile.strings.pictures_photos
import com.church.presenter.churchpresentermobile.strings.pictures_pick_from_device
import com.church.presenter.churchpresentermobile.strings.pictures_retry
import com.church.presenter.churchpresentermobile.strings.pictures_uploading
import com.church.presenter.churchpresentermobile.strings.upload_blocked_toast
import com.church.presenter.churchpresentermobile.strings.upload_overlay_photo_counter
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.viewmodel.DesktopRequest
import com.church.presenter.churchpresentermobile.viewmodel.PicturesViewModel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import kotlin.math.roundToInt
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

private const val GRID_COLUMNS = 3

/**
 * Pictures tab screen. Loads images from GET /api/pictures and displays them in a scrollable
 * 3-column grid. Tapping an image sends it to the display via POST /api/pictures/select.
 *
 * @param appSettings          Shared [AppSettings] used to create and configure [PicturesViewModel].
 * @param settingsSaveToken    Incremented by the parent each time settings are saved; triggers
 *   [PicturesViewModel.onSettingsSaved] so images reload against the new server.
 * @param imageLoader          Coil [ImageLoader] configured with the app's SSL-bypass HTTP client.
 * @param pendingNavFolderId   When non-null, the screen will load this specific folder on arrival.
 * @param pendingNavImageIndex When non-null, the screen will scroll to and highlight this image index.
 * @param onPendingNavHandled  Called once the pending navigation has been applied so the parent
 *   can clear the values and avoid re-triggering.
 * @param providedViewModel    Session-scoped [PicturesViewModel] passed from the root App composable
 *   so the state survives tab switches. Falls back to a locally-scoped instance for previews/tests.
 * @param modifier             The modifier to apply to this composable.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PicturesScreen(
    appSettings: AppSettings,
    isDemoMode: Boolean = false,
    settingsSaveToken: Int,
    imageLoader: ImageLoader,
    pendingNavFolderId: String? = null,
    pendingNavImageIndex: Int? = null,
    onPendingNavHandled: () -> Unit = {},
    onScheduleRefresh: () -> Unit = {},
    canUploadFiles: Boolean = false,
    providedViewModel: PicturesViewModel? = null,
    modifier: Modifier = Modifier,
) {
    // Use the session-scoped ViewModel passed from App.kt when available.
    // The internal fallback is only here so the composable still works in
    // isolation (e.g. Compose Previews or tests).
    val viewModel: PicturesViewModel = providedViewModel
        ?: viewModel(key = isDemoMode.toString()) {
            PicturesViewModel(appSettings, ServerEventService(appSettings), isDemoMode)
        }

    PicturesNavigationEffects(
        settingsSaveToken = settingsSaveToken,
        pendingNavFolderId = pendingNavFolderId,
        pendingNavImageIndex = pendingNavImageIndex,
        onSettingsSaved = { viewModel.onSettingsSaved() },
        onNavigate = { folderId, imageIndex ->
            viewModel.navigateTo(folderId, imageIndex)
            onPendingNavHandled()
        },
    )

    val folder by viewModel.folder.collectAsState()
    val selectedImage by viewModel.selectedImage.collectAsState()
    val pendingScrollIndex by viewModel.pendingScrollIndex.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val isProjecting by viewModel.isProjecting.collectAsState()
    val pendingRequests by viewModel.pendingRequests.collectAsState()
    val isUploading by viewModel.isUploading.collectAsState()
    val uploadProgress by viewModel.uploadProgress.collectAsState()
    val uploadPhotoIndex by viewModel.uploadPhotoIndex.collectAsState()
    val uploadPhotoTotal by viewModel.uploadPhotoTotal.collectAsState()
    val scheduleRefreshTrigger by viewModel.scheduleRefreshTrigger.collectAsState()

    LaunchedEffect(scheduleRefreshTrigger) {
        if (scheduleRefreshTrigger > 0) onScheduleRefresh()
    }

    val toastState = remember { ToastHostState() }
    val coroutineScope = rememberCoroutineScope()
    val uploadBlockedMsg = stringResource(Res.string.upload_blocked_toast)

    // Grid state for programmatic scrolling when navigating from schedule
    val gridState = rememberLazyGridState()

    PicturesScrollEffect(
        pendingScrollIndex = pendingScrollIndex,
        folder = folder,
        gridState = gridState,
        onSelect = { image -> viewModel.selectPicture(image) },
        onScrollHandled = { viewModel.onPendingScrollHandled() },
    )

    val colors = LocalAppColors.current
    Box(modifier = modifier.fillMaxSize().background(colors.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // ── Error banner ──────────────────────────────────────────────
            if (error != null) {
                PicturesErrorBanner(error = error, onRetry = { viewModel.loadPictures() })
            }

            // ── Content ───────────────────────────────────────────────────
            PullToRefresh(
                refreshing = isLoading,
                onRefresh = { viewModel.loadPictures(folder?.folderId) },
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                PicturesContent(
                    folder = folder,
                    isLoading = isLoading,
                    gridState = gridState,
                    selectedImage = selectedImage,
                    imageLoader = imageLoader,
                    appSettings = appSettings,
                    onSelect = { image -> viewModel.selectPicture(image) },
                )
            }
        } // end Column

        // ── Action buttons (bottom-right, above snackbar) ─────────────────
        PicturesActionButtons(
            canUploadFiles = canUploadFiles,
            isUploading = isUploading,
            projectBusy = DesktopRequest.PROJECT in pendingRequests,
            scheduleBusy = DesktopRequest.SCHEDULE in pendingRequests,
            isProjecting = isProjecting,
            onToggleProjecting = {
                if (isProjecting) {
                    viewModel.clearDisplay()
                } else {
                    selectedImage?.let { viewModel.selectPicture(it) }
                }
            },
            onAddToSchedule = { viewModel.addToSchedule() },
            onPhotoPicked = { photos ->
                if (photos.isNotEmpty()) viewModel.uploadDevicePhotos(photos)
            },
            onUploadBlocked = {
                coroutineScope.launch {
                    toastState.show(uploadBlockedMsg)
                }
            },
            modifier = Modifier.align(Alignment.BottomEnd),
        )

        // Non-dismissible upload overlay — shown until the upload completes
        TopToastHost(toastState)

        if (isUploading) {
            PicturesUploadOverlay(
                progress = uploadProgress,
                photoIndex = uploadPhotoIndex,
                photoTotal = uploadPhotoTotal,
            )
        }
    } // end Box
}

/** Scrolls to and selects the image a schedule navigation asked for, once the folder has arrived. */
@Composable
private fun PicturesScrollEffect(
    pendingScrollIndex: Int?,
    folder: PicturesFolder?,
    gridState: LazyGridState,
    onSelect: (PictureImage) -> Unit,
    onScrollHandled: () -> Unit,
) {
    LaunchedEffect(pendingScrollIndex, folder) {
        val idx = pendingScrollIndex ?: return@LaunchedEffect
        val currentFolder = folder ?: return@LaunchedEffect
        val image = currentFolder.allImages.find { it.index == idx }
        val listPos = if (image != null) currentFolder.allImages.indexOf(image) else -1
        if (listPos >= 0) {
            // +1 because the first grid item is the folder-header span row
            gridState.animateScrollToItem(listPos + 1)
        }
        if (image != null) onSelect(image)
        onScrollHandled()
    }
}

/**
 * The effects that react to the screen's inputs: a settings save rebuilds the service and reloads,
 * and a schedule navigation loads the folder and scrolls to the image.
 */
@Composable
private fun PicturesNavigationEffects(
    settingsSaveToken: Int,
    pendingNavFolderId: String?,
    pendingNavImageIndex: Int?,
    onSettingsSaved: () -> Unit,
    onNavigate: (folderId: String?, imageIndex: Int?) -> Unit,
) {
    LaunchedEffect(settingsSaveToken) {
        if (settingsSaveToken > 0) onSettingsSaved()
    }
    LaunchedEffect(pendingNavFolderId, pendingNavImageIndex) {
        if (pendingNavFolderId != null || pendingNavImageIndex != null) {
            onNavigate(pendingNavFolderId, pendingNavImageIndex)
        }
    }
}

@Composable
private fun PicturesErrorBanner(error: String?, onRetry: () -> Unit) {
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing06)
            .clip(AppTheme.shapes.radius12)
            .background(colors.danger.copy(alpha = 0.12f))
            .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing10),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = error ?: stringResource(Res.string.pictures_loading_error),
            color = colors.danger,
            style = AppTheme.typography.caption,
            modifier = Modifier.weight(1f).testTag(UiTags.PICTURES_ERROR),
        )
        StandardButton(
            text = stringResource(Res.string.pictures_retry),
            onClick = onRetry,
            modifier = Modifier.testTag(UiTags.PICTURES_RETRY),
            hierarchy = ButtonHierarchy.Tertiary,
            intent = ButtonIntent.Critical,
        )
    }
}

@Composable
private fun PicturesContent(
    folder: PicturesFolder?,
    isLoading: Boolean,
    gridState: LazyGridState,
    selectedImage: PictureImage?,
    imageLoader: ImageLoader,
    appSettings: AppSettings,
    onSelect: (PictureImage) -> Unit,
) {
    val colors = LocalAppColors.current
    // Captured in a local val so the non-null smart cast holds inside
    // all item/items lambdas, even if the StateFlow emits null mid-frame.
    val currentFolder = folder
    when {
        currentFolder != null && currentFolder.allImages.isNotEmpty() -> {
            LazyVerticalGrid(
                columns = GridCells.Fixed(GRID_COLUMNS),
                state = gridState,
                modifier = Modifier.fillMaxSize().padding(horizontal = AppTheme.spacing.spacing12),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing04),
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing04),
            ) {
                // ── Folder header (overline) ──────────────────────
                item(span = { GridItemSpan(maxLineSpan) }) {
                    OverlineRow(
                        label = currentFolder.displayName,
                        trailing = "${currentFolder.totalImages} ${stringResource(Res.string.pictures_photos)}",
                        modifier = Modifier
                            .padding(
                                start = AppTheme.spacing.spacing08,
                                end = AppTheme.spacing.spacing08,
                                top = AppTheme.spacing.spacing04,
                                bottom = AppTheme.spacing.spacing08,
                            )
                            .testTag(UiTags.PICTURES_FOLDER),
                    )
                }

                // ── Image grid ────────────────────────────────────
                items(
                    items = currentFolder.allImages,
                    key = { it.index },
                ) { image ->
                    PictureCell(
                        image = image,
                        imageLoader = imageLoader,
                        apiKey = appSettings.apiKey,
                        deviceId = appSettings.deviceId,
                        isSelected = selectedImage?.let { sel ->
                            if (sel.fileName != null && image.fileName != null) {
                                sel.fileName == image.fileName
                            } else {
                                sel.index == image.index
                            }
                        } ?: false,
                        onTap = { onSelect(image) },
                        modifier = Modifier.testTag(UiTags.pictureCell(image.index)),
                    )
                }
            }
        }
        !isLoading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(Res.string.pictures_no_items),
                    color = colors.muted,
                    style = AppTheme.typography.labelLargeRegular,
                    modifier = Modifier.testTag(UiTags.PICTURES_EMPTY),
                )
            }
        }
        // else: isLoading with no data — PTR indicator handles visual feedback
    }
}

/**
 * The Go Live / schedule buttons plus the "from device" FAB. When uploads are
 * blocked the real [PhotoPickerLauncher] is never composed, so the OS photo
 * picker cannot be presented under any timing condition.
 */
@Composable
private fun PicturesActionButtons(
    canUploadFiles: Boolean,
    isUploading: Boolean,
    projectBusy: Boolean,
    scheduleBusy: Boolean,
    isProjecting: Boolean,
    onToggleProjecting: () -> Unit,
    onAddToSchedule: () -> Unit,
    onPhotoPicked: OnPhotoPickedCallback,
    onUploadBlocked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (canUploadFiles) {
        PhotoPickerLauncher(onPhotoPicked = onPhotoPicked) { launchPicker ->
            ContentActionButtons(
                projectBusy = projectBusy,
                scheduleBusy = scheduleBusy,
                isProjecting = isProjecting,
                onToggleProjecting = onToggleProjecting,
                onAddToSchedule = onAddToSchedule,
                modifier = modifier,
                extraLeadingContent = {
                    // From Device FAB — picker is live
                    if (isUploading) {
                        // Uploading: the same button, waiting, so it cannot start a second upload.
                        FloatingActionButton(
                            icon = vectorResource(IconsRes.drawable.ic_add_photo_alternate),
                            contentDescription = stringResource(Res.string.pictures_pick_from_device),
                            intent = ButtonIntent.Neutral,
                            onClick = {},
                            modifier = Modifier.testTag(UiTags.PICTURES_UPLOADING),
                            loading = true,
                            loadingDescription = stringResource(Res.string.cd_waiting_for_desktop),
                        )
                    } else {
                        FloatingActionButton(
                            icon = vectorResource(IconsRes.drawable.ic_add_photo_alternate),
                            contentDescription = stringResource(Res.string.pictures_pick_from_device),
                            intent = ButtonIntent.Neutral,
                            onClick = { launchPicker() },
                            modifier = Modifier.testTag(UiTags.PICTURES_PICK),
                        )
                    }
                },
            )
        }
    } else {
        // Upload blocked — render a standalone FAB with NO picker wired up.
        // Tapping it shows the "upload disabled" snackbar; the OS picker is
        // never registered and therefore can never be presented.
        ContentActionButtons(
            projectBusy = projectBusy,
            scheduleBusy = scheduleBusy,
            isProjecting = isProjecting,
            onToggleProjecting = onToggleProjecting,
            onAddToSchedule = onAddToSchedule,
            modifier = modifier,
            extraLeadingContent = {
                FloatingActionButton(
                    icon = vectorResource(IconsRes.drawable.ic_block),
                    contentDescription = stringResource(Res.string.pictures_pick_from_device),
                    intent = ButtonIntent.Neutral,
                    modifier = Modifier.testTag(UiTags.PICTURES_PICK_BLOCKED),
                    onClick = onUploadBlocked,
                )
            },
        )
    }
}

@Composable
private fun PicturesUploadOverlay(progress: Float?, photoIndex: Int, photoTotal: Int) {
    val detail = if (photoTotal > 1) {
        stringResource(Res.string.upload_overlay_photo_counter, photoIndex, photoTotal)
    } else {
        null
    }
    UploadOverlay(
        title = stringResource(Res.string.pictures_uploading),
        progress = progress,
        status = ProgressStatus.Running,
        labels = UploadOverlayLabels(
            retry = stringResource(Res.string.pictures_retry),
            cancel = stringResource(Res.string.action_cancel),
        ),
        onRetry = {},
        onCancel = {},
        detail = listOfNotNull(progress?.let { "${(it * PERCENT).roundToInt()}%" }, detail)
            .joinToString(" · ")
            .ifEmpty { null },
    )
}

@OptIn(ExperimentalTime::class)
@Composable
private fun PictureCell(
    image: PictureImage,
    imageLoader: ImageLoader,
    apiKey: String,
    deviceId: String,
    isSelected: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    val selectedBorderColor = colors.accent
    val context = LocalPlatformContext.current

    // Epoch day (increments every 24 h) used as a cache-buster: images cached
    // under key "<url>_d<day>" are automatically stale the next day.
    val epochDay = Clock.System.now().toEpochMilliseconds() / 86_400_000L

    // Build an explicit ImageRequest capping the decode size at 500×500 px.
    // The API-key header is required — the /api/pictures/.../images endpoint is
    // behind checkApiKey, so without it Coil gets a 401 and shows nothing.
    val request = ImageRequest.Builder(context)
        .data(image.thumbnailUrl)
        .httpHeaders(apiImageHeaders(apiKey, deviceId))
        .diskCacheKey("${image.thumbnailUrl}_d$epochDay")
        .size(500, 500)
        .scale(Scale.FILL)
        .crossfade(true)
        .build()

    SubcomposeAsyncImage(
        model = request,
        contentDescription = image.fileName,
        imageLoader = imageLoader,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .sizeIn(maxWidth = 500.dp, maxHeight = 500.dp)
            .aspectRatio(1f)
            .clip(AppTheme.shapes.radius08)
            // The highlight on the picture being shown is a border color, which
            // no test can read. Saying "selected" out loud states the same thing
            // to a screen reader and to a test.
            .semantics { selected = isSelected }
            .clickable { onTap() }
            .then(
                if (isSelected) {
                    Modifier.border(3.dp, selectedBorderColor, AppTheme.shapes.radius08)
                } else {
                    Modifier
                },
            ),
    ) {
        val state by painter.state.collectAsState()
        when (state) {
            is AsyncImagePainter.State.Loading,
            AsyncImagePainter.State.Empty,
            -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.surface),
                    contentAlignment = Alignment.Center,
                ) {
                    ProgressSpinner(
                        size = SpinnerSize.Inline,
                    )
                }
            }
            is AsyncImagePainter.State.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.danger.copy(alpha = 0.12f)),
                )
            }
            else -> SubcomposeAsyncImageContent()
        }
    }
}

private const val PERCENT = 100
