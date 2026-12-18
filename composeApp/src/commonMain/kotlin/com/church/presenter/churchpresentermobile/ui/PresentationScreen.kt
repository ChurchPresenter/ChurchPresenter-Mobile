package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import com.church.presenter.churchpresentermobile.composables.chip.Tag
import com.church.presenter.churchpresentermobile.composables.feedback.ToastHostState
import com.church.presenter.churchpresentermobile.composables.list.PullToRefresh
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.model.ProgressStatus
import com.church.presenter.churchpresentermobile.composables.model.TagIntent
import com.church.presenter.churchpresentermobile.composables.model.UploadOverlayLabels
import com.church.presenter.churchpresentermobile.composables.progress.UploadOverlay
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_block
import com.church.presenter.churchpresentermobile.icons.ic_description_outlined
import com.church.presenter.churchpresentermobile.icons.ic_upload_file
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.Presentation
import com.church.presenter.churchpresentermobile.model.PresentationSlide
import com.church.presenter.churchpresentermobile.model.ToastEvent
import com.church.presenter.churchpresentermobile.network.ServerEventService
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.action_cancel
import com.church.presenter.churchpresentermobile.strings.cd_waiting_for_desktop
import com.church.presenter.churchpresentermobile.strings.presentation_loading_error
import com.church.presenter.churchpresentermobile.strings.presentation_no_items
import com.church.presenter.churchpresentermobile.strings.presentation_retry
import com.church.presenter.churchpresentermobile.strings.presentation_slide_desc
import com.church.presenter.churchpresentermobile.strings.presentation_slide_live
import com.church.presenter.churchpresentermobile.strings.presentation_slides
import com.church.presenter.churchpresentermobile.strings.presentation_upload_file
import com.church.presenter.churchpresentermobile.strings.presentation_uploading
import com.church.presenter.churchpresentermobile.strings.toast_failed_to_select_presentation
import com.church.presenter.churchpresentermobile.strings.toast_presentation_failed_to_add_schedule
import com.church.presenter.churchpresentermobile.strings.toast_upload_failed
import com.church.presenter.churchpresentermobile.strings.toast_upload_file_too_large
import com.church.presenter.churchpresentermobile.strings.toast_upload_reload_failed
import com.church.presenter.churchpresentermobile.strings.toast_upload_server_error
import com.church.presenter.churchpresentermobile.strings.toast_upload_unsupported
import com.church.presenter.churchpresentermobile.strings.toast_waiting_for_desktop
import com.church.presenter.churchpresentermobile.strings.upload_blocked_toast
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.viewmodel.DesktopRequest
import com.church.presenter.churchpresentermobile.viewmodel.PresentationsViewModel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import kotlin.math.roundToInt
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

private const val SLIDE_COLUMNS = 2

/**
 * Presentations tab screen. Shows each presentation's slides as a scrollable list.
 * Tapping a slide selects that presentation on the server.
 *
 * @param appSettings              Shared [AppSettings] used to create and configure [PresentationsViewModel].
 * @param settingsSaveToken        Incremented each time settings are saved; triggers a service rebuild + reload.
 * @param imageLoader              Coil [ImageLoader] configured with the app's HTTP client (SSL bypass).
 * @param pendingNavPresentationId When non-null, the screen loads this presentation by ID and scrolls to it.
 * @param onPendingNavHandled      Called once the pending navigation has been applied so the parent can clear it.
 * @param modifier                 The modifier to apply to this composable.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PresentationScreen(
    appSettings: AppSettings,
    isDemoMode: Boolean = false,
    settingsSaveToken: Int,
    imageLoader: ImageLoader,
    pendingNavPresentationId: String? = null,
    onPendingNavHandled: () -> Unit = {},
    onScheduleRefresh: () -> Unit = {},
    canUploadFiles: Boolean = false,
    providedViewModel: PresentationsViewModel? = null,
    modifier: Modifier = Modifier,
) {
    val viewModel: PresentationsViewModel = providedViewModel
        ?: viewModel(key = isDemoMode.toString()) {
            PresentationsViewModel(appSettings, ServerEventService(appSettings), isDemoMode)
        }

    PresentationNavigationEffects(
        settingsSaveToken = settingsSaveToken,
        pendingNavPresentationId = pendingNavPresentationId,
        onSettingsSaved = { viewModel.onSettingsSaved() },
        onNavigate = { id ->
            viewModel.navigateTo(id)
            onPendingNavHandled()
        },
    )

    val presentations by viewModel.presentations.collectAsState()
    val selectedPresentation by viewModel.selectedPresentation.collectAsState()
    val selectedSlideIndex by viewModel.selectedSlideIndex.collectAsState()
    val pendingScrollToId by viewModel.pendingScrollToId.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val isProjecting by viewModel.isProjecting.collectAsState()
    val pendingRequests by viewModel.pendingRequests.collectAsState()
    val isUploading by viewModel.isUploading.collectAsState()
    val uploadProgress by viewModel.uploadProgress.collectAsState()
    val scheduleRefreshTrigger by viewModel.scheduleRefreshTrigger.collectAsState()
    val toastEvent by viewModel.toastEvent.collectAsState()

    val toastState = remember { ToastHostState() }
    val coroutineScope = rememberCoroutineScope()
    val uploadBlockedMsg = stringResource(Res.string.upload_blocked_toast)

    val listState = rememberLazyListState()

    PresentationEffects(
        toastEvent = toastEvent,
        toastState = toastState,
        onToastShown = { viewModel.toastShown() },
        scheduleRefreshTrigger = scheduleRefreshTrigger,
        onScheduleRefresh = onScheduleRefresh,
        pendingScrollToId = pendingScrollToId,
        presentations = presentations,
        listState = listState,
        onScrollHandled = { viewModel.onPendingScrollHandled() },
    )

    val colors = LocalAppColors.current
    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
            // ── Error banner ──────────────────────────────────────────────
            if (error != null) {
                PresentationErrorBanner(error = error, onRetry = { viewModel.loadPresentations() })
            }

            // ── Content ───────────────────────────────────────────────────
            PullToRefresh(
                refreshing = isLoading,
                onRefresh = { viewModel.loadPresentations() },
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                PresentationContent(
                    presentations = presentations,
                    isLoading = isLoading,
                    listState = listState,
                    selectedPresentation = selectedPresentation,
                    selectedSlideIndex = selectedSlideIndex,
                    imageLoader = imageLoader,
                    appSettings = appSettings,
                    onSlideTap = { presentation, slideIndex ->
                        viewModel.selectPresentation(presentation, slideIndex)
                    },
                )
            }
        } // end Column

        // ── Action buttons (bottom-right, above snackbar) ─────────────────
        PresentationActionButtons(
            canUploadFiles = canUploadFiles,
            isUploading = isUploading,
            projectBusy = DesktopRequest.PROJECT in pendingRequests,
            scheduleBusy = DesktopRequest.SCHEDULE in pendingRequests,
            isProjecting = isProjecting,
            onToggleProjecting = {
                if (isProjecting) {
                    viewModel.clearDisplay()
                } else {
                    val pres = selectedPresentation
                    val idx = selectedSlideIndex
                    if (pres != null && idx != null) viewModel.selectPresentation(pres, idx)
                }
            },
            onAddToSchedule = { viewModel.addToSchedule() },
            onFilePicked = { file ->
                if (file != null) viewModel.uploadPresentationFile(file)
            },
            onPickerError = { message -> viewModel.reportError(message) },
            onUploadBlocked = {
                coroutineScope.launch {
                    toastState.show(uploadBlockedMsg)
                }
            },
            modifier = Modifier.align(Alignment.BottomEnd),
        )

        TopToastHost(toastState)

        // Non-dismissible upload overlay — shown until the upload completes
        if (isUploading) {
            PresentationUploadOverlay(progress = uploadProgress)
        }
    } // end Box
}

/**
 * Reacts to settings changes (rebuild the service and reload) and to schedule
 * navigation (load the specific presentation by ID).
 */
@Composable
private fun PresentationNavigationEffects(
    settingsSaveToken: Int,
    pendingNavPresentationId: String?,
    onSettingsSaved: () -> Unit,
    onNavigate: (String) -> Unit,
) {
    LaunchedEffect(settingsSaveToken) {
        if (settingsSaveToken > 0) onSettingsSaved()
    }

    LaunchedEffect(pendingNavPresentationId) {
        if (!pendingNavPresentationId.isNullOrBlank()) onNavigate(pendingNavPresentationId)
    }
}

/**
 * Shows the view model's toast, forwards a schedule refresh to the parent, and
 * scrolls [listState] to the header of the presentation [pendingScrollToId]
 * names once the list updates.
 */
@Composable
private fun PresentationEffects(
    toastEvent: ToastEvent?,
    toastState: ToastHostState,
    onToastShown: () -> Unit,
    scheduleRefreshTrigger: Int,
    onScheduleRefresh: () -> Unit,
    pendingScrollToId: String?,
    presentations: List<Presentation>,
    listState: LazyListState,
    onScrollHandled: () -> Unit,
) {
    val toastMessage = toastEvent?.presentationToastMessage()
    LaunchedEffect(toastEvent) {
        if (toastMessage != null) {
            toastState.show(toastMessage)
            onToastShown()
        }
    }

    LaunchedEffect(scheduleRefreshTrigger) {
        if (scheduleRefreshTrigger > 0) onScheduleRefresh()
    }

    LaunchedEffect(pendingScrollToId, presentations) {
        val targetId = pendingScrollToId ?: return@LaunchedEffect
        if (presentations.isNotEmpty()) {
            val targetIndex = presentations.indexOfFirst { it.id == targetId }
            if (targetIndex >= 0) {
                // Each presentation occupies (1 header + N slide rows + 1 divider) items.
                // The header is always the first item for that presentation — scroll to it.
                var flatIndex = 0
                for (i in 0 until targetIndex) {
                    val p = presentations[i]
                    flatIndex += 1 + (p.slides?.size?.let { (it + 1) / SLIDE_COLUMNS } ?: 0) + 1
                }
                listState.animateScrollToItem(flatIndex)
            }
            onScrollHandled()
        }
    }
}

@Composable
private fun PresentationErrorBanner(error: String?, onRetry: () -> Unit) {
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
            text = error ?: stringResource(Res.string.presentation_loading_error),
            color = colors.danger,
            style = AppTheme.typography.caption,
            modifier = Modifier.weight(1f).testTag(UiTags.PRESENTATION_ERROR),
        )
        StandardButton(
            text = stringResource(Res.string.presentation_retry),
            onClick = onRetry,
            modifier = Modifier.testTag(UiTags.PRESENTATION_RETRY),
            hierarchy = ButtonHierarchy.Tertiary,
            intent = ButtonIntent.Critical,
        )
    }
}

@Composable
private fun PresentationContent(
    presentations: List<Presentation>,
    isLoading: Boolean,
    listState: LazyListState,
    selectedPresentation: Presentation?,
    selectedSlideIndex: Int?,
    imageLoader: ImageLoader,
    appSettings: AppSettings,
    onSlideTap: (Presentation, Int) -> Unit,
) {
    val colors = LocalAppColors.current
    when {
        presentations.isNotEmpty() -> {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
            ) {
                presentations.forEach { presentation ->
                    // ── Presentation header ───────────────────────
                    item(key = "header_${presentation.id}") {
                        PresentationHeader(
                            presentation = presentation,
                            isSelected = presentation == selectedPresentation,
                            modifier = Modifier.testTag(
                                UiTags.presentationHeader(presentation.displayId),
                            ),
                        )
                    }

                    // ── Slide grid rows ───────────────────────────
                    val rows = presentation.slides.orEmpty().chunked(SLIDE_COLUMNS)
                    items(
                        items = rows,
                        key = { row -> "slide_${presentation.id}_${row.first().slideIndex}" },
                    ) { rowSlides ->
                        SlideRow(
                            presentationId = presentation.displayId,
                            slides = rowSlides,
                            selectedPresentationId = selectedPresentation?.id,
                            thisPresentationId = presentation.id,
                            selectedSlideIndex = selectedSlideIndex,
                            imageLoader = imageLoader,
                            apiKey = appSettings.apiKey,
                            deviceId = appSettings.deviceId,
                            onSlideTap = { slideIndex -> onSlideTap(presentation, slideIndex) },
                        )
                    }

                    item(key = "divider_${presentation.id}") {
                        Spacer(modifier = Modifier.size(AppTheme.spacing.spacing08))
                    }
                }
            }
        }
        !isLoading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(Res.string.presentation_no_items),
                    color = colors.muted,
                    style = AppTheme.typography.labelLargeRegular,
                    modifier = Modifier.testTag(UiTags.PRESENTATION_EMPTY),
                )
            }
        }
        // else: isLoading with no data — PTR indicator handles visual feedback
    }
}

/**
 * The Go Live / schedule buttons plus the upload FAB. When uploads are blocked
 * the real [PresentationFilePicker] is never composed, so the OS document picker
 * cannot be presented under any timing condition.
 */
@Composable
private fun PresentationActionButtons(
    canUploadFiles: Boolean,
    isUploading: Boolean,
    projectBusy: Boolean,
    scheduleBusy: Boolean,
    isProjecting: Boolean,
    onToggleProjecting: () -> Unit,
    onAddToSchedule: () -> Unit,
    onFilePicked: OnFilePickedCallback,
    onPickerError: (String) -> Unit,
    onUploadBlocked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (canUploadFiles) {
        PresentationFilePicker(
            onFilePicked = onFilePicked,
            onError = onPickerError,
        ) { launchPicker ->
            ContentActionButtons(
                projectBusy = projectBusy,
                scheduleBusy = scheduleBusy,
                isProjecting = isProjecting,
                onToggleProjecting = onToggleProjecting,
                onAddToSchedule = onAddToSchedule,
                modifier = modifier,
                extraLeadingContent = {
                    // Upload Presentation FAB — picker is live
                    if (isUploading) {
                        // Uploading: the same button, waiting, so it cannot start a second upload.
                        FloatingActionButton(
                            icon = vectorResource(IconsRes.drawable.ic_upload_file),
                            contentDescription = stringResource(Res.string.presentation_upload_file),
                            intent = ButtonIntent.Neutral,
                            onClick = {},
                            modifier = Modifier.testTag(UiTags.PRESENTATION_UPLOADING),
                            loading = true,
                            loadingDescription = stringResource(Res.string.cd_waiting_for_desktop),
                        )
                    } else {
                        FloatingActionButton(
                            icon = vectorResource(IconsRes.drawable.ic_upload_file),
                            contentDescription = stringResource(Res.string.presentation_upload_file),
                            intent = ButtonIntent.Neutral,
                            onClick = { launchPicker() },
                            modifier = Modifier.testTag(UiTags.PRESENTATION_UPLOAD),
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
                    contentDescription = stringResource(Res.string.presentation_upload_file),
                    intent = ButtonIntent.Neutral,
                    modifier = Modifier.testTag(UiTags.PRESENTATION_UPLOAD_BLOCKED),
                    onClick = onUploadBlocked,
                )
            },
        )
    }
}

@Composable
private fun PresentationUploadOverlay(progress: Float?) {
    UploadOverlay(
        title = stringResource(Res.string.presentation_uploading),
        progress = progress,
        status = ProgressStatus.Running,
        labels = UploadOverlayLabels(
            retry = stringResource(Res.string.presentation_retry),
            cancel = stringResource(Res.string.action_cancel),
        ),
        onRetry = {},
        onCancel = {},
        detail = progress?.let { "${(it * PERCENT).roundToInt()}%" },
    )
}

/**
 * Resolves a [ToastEvent] to a localised display string.
 *
 * `internal` and named after the tab it belongs to: three tabs each had a
 * private extension of the same name, and none of them could be tested. The
 * branch that matters is the last one — an event this tab does not handle
 * resolves to an empty string, which shows as an empty snackbar.
 */
@Composable
internal fun ToastEvent.presentationToastMessage(): String = when (this) {
    is ToastEvent.FailedToSelectPresentation ->
        stringResource(Res.string.toast_failed_to_select_presentation, reason)
    is ToastEvent.FailedToAddPresentationSchedule ->
        stringResource(Res.string.toast_presentation_failed_to_add_schedule, reason)
    is ToastEvent.UploadUnsupported -> stringResource(Res.string.toast_upload_unsupported)
    is ToastEvent.UploadFileTooLarge -> stringResource(Res.string.toast_upload_file_too_large)
    is ToastEvent.UploadServerError -> stringResource(Res.string.toast_upload_server_error, msg)
    is ToastEvent.UploadFailed -> stringResource(Res.string.toast_upload_failed, reason)
    is ToastEvent.UploadReloadFailed -> stringResource(Res.string.toast_upload_reload_failed, reason)
    is ToastEvent.WaitingForDesktop -> stringResource(Res.string.toast_waiting_for_desktop)
    else -> ""
}

// ── Sub-composables ────────────────────────────────────────────────────────────

@Composable
private fun PresentationHeader(
    presentation: Presentation,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = AppTheme.spacing.spacing16,
                end = AppTheme.spacing.spacing16,
                top = AppTheme.spacing.spacing10,
                bottom = AppTheme.spacing.spacing08,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
    ) {
        Icon(
            imageVector = vectorResource(IconsRes.drawable.ic_description_outlined),
            contentDescription = null,
            tint = if (isSelected) colors.accent else colors.muted,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = presentation.displayName,
            style = AppTheme.typography.labelSmall,
            color = colors.text,
        )
        if (presentation.totalSlides > 0) {
            Text(
                text = "· ${presentation.totalSlides} ${stringResource(Res.string.presentation_slides)}",
                style = AppTheme.typography.caption,
                color = colors.muted,
            )
        }
    }
}

@OptIn(ExperimentalTime::class)
@Composable
private fun SlideRow(
    presentationId: String,
    slides: List<PresentationSlide>,
    selectedPresentationId: String?,
    thisPresentationId: String?,
    selectedSlideIndex: Int?,
    imageLoader: ImageLoader,
    apiKey: String,
    deviceId: String,
    onSlideTap: (slideIndex: Int) -> Unit,
) {
    val colors = LocalAppColors.current
    val isThisPresSelected = thisPresentationId != null && thisPresentationId == selectedPresentationId

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background)
            .padding(horizontal = AppTheme.spacing.spacing12, vertical = AppTheme.spacing.spacing04),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
    ) {
        val context = LocalPlatformContext.current
        val epochDay = Clock.System.now().toEpochMilliseconds() / 86_400_000L
        slides.forEach { slide ->
            val isSlideSelected = isThisPresSelected && slide.slideIndex == selectedSlideIndex
            val request = ImageRequest.Builder(context)
                .data(slide.thumbnailUrl)
                .httpHeaders(apiImageHeaders(apiKey, deviceId))
                .diskCacheKey("${slide.thumbnailUrl}_d$epochDay")
                .size(500, 500)
                .scale(Scale.FILL)
                .crossfade(true)
                .build()

            Box(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 500.dp)
                    .aspectRatio(SCREEN_ASPECT_RATIO)
                    .clip(AppTheme.shapes.radius08)
                    .then(
                        if (isSlideSelected) {
                            Modifier.border(2.5.dp, colors.accent, AppTheme.shapes.radius08)
                        } else {
                            Modifier
                        },
                    )
                    .testTag(UiTags.presentationSlide(presentationId, slide.slideIndex))
                    // The live slide is marked by a border and a chip; saying
                    // "selected" states the same thing to a screen reader.
                    .semantics { selected = isSlideSelected }
                    .clickable { onSlideTap(slide.slideIndex) },
            ) {
                SubcomposeAsyncImage(
                    model = request,
                    contentDescription = stringResource(Res.string.presentation_slide_desc, slide.slideIndex + 1),
                    imageLoader = imageLoader,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    val state by painter.state.collectAsState()
                    when (state) {
                        is AsyncImagePainter.State.Loading,
                        AsyncImagePainter.State.Empty,
                        -> {
                            Box(
                                modifier = Modifier.fillMaxSize().background(colors.surface),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${slide.slideIndex + 1}",
                                    style = AppTheme.typography.titleMedium,
                                    color = colors.dim,
                                )
                            }
                        }
                        is AsyncImagePainter.State.Error -> {
                            Box(modifier = Modifier.fillMaxSize().background(colors.danger.copy(alpha = 0.12f)))
                        }
                        else -> SubcomposeAsyncImageContent()
                    }
                }
                // ── "▶ LIVE" chip on the selected slide ──────────────────
                if (isSlideSelected) {
                    Tag(
                        text = stringResource(Res.string.presentation_slide_live),
                        modifier = Modifier.align(Alignment.TopEnd).padding(AppTheme.spacing.spacing04),
                        intent = TagIntent.Success,
                    )
                }
            }
        }
        // Fill gap when last row has fewer slides than SLIDE_COLUMNS
        if (slides.size < SLIDE_COLUMNS) {
            Spacer(modifier = Modifier.weight((SLIDE_COLUMNS - slides.size).toFloat()))
        }
    }
}

private const val PERCENT = 100
