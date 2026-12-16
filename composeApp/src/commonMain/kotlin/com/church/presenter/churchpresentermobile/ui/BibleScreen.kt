package com.church.presenter.churchpresentermobile.ui

import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.strings.action_clear
import com.church.presenter.churchpresentermobile.composables.field.SearchField
import com.church.presenter.churchpresentermobile.ui.bibles.BibleTabEmpty
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.ui.bibles.BibleTranslationPicker
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_arrow_right
import org.jetbrains.compose.resources.vectorResource
import androidx.compose.material3.ExperimentalMaterial3Api
import com.church.presenter.churchpresentermobile.composables.surface.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.church.presenter.churchpresentermobile.library.LocalBibleRepository
import com.church.presenter.churchpresentermobile.ui.bibles.BiblesPage
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import androidx.lifecycle.viewmodel.compose.viewModel
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.bible_chapters_count
import com.church.presenter.churchpresentermobile.strings.bible_no_books
import com.church.presenter.churchpresentermobile.strings.bible_no_match
import com.church.presenter.churchpresentermobile.strings.bible_retry
import com.church.presenter.churchpresentermobile.strings.bible_search_placeholder
import com.church.presenter.churchpresentermobile.strings.toast_bible_added_to_schedule
import com.church.presenter.churchpresentermobile.strings.toast_bible_live
import com.church.presenter.churchpresentermobile.strings.toast_failed_to_add_bible_schedule
import com.church.presenter.churchpresentermobile.strings.toast_failed_to_project_bible
import com.church.presenter.churchpresentermobile.strings.toast_request_denied
import com.church.presenter.churchpresentermobile.strings.toast_request_rejected
import com.church.presenter.churchpresentermobile.strings.toast_request_rejected_reason
import com.church.presenter.churchpresentermobile.strings.toast_session_blocked
import com.church.presenter.churchpresentermobile.strings.toast_waiting_for_desktop
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.BibleBook
import com.church.presenter.churchpresentermobile.model.ToastEvent
import com.church.presenter.churchpresentermobile.network.ServerEventService
import com.church.presenter.churchpresentermobile.viewmodel.BibleViewModel
import org.jetbrains.compose.resources.stringResource

/**
 * Coordinator for the Bible tab.
 *
 * Owns the [BibleViewModel] and switches between:
 * - [BibleBooksScreen] — searchable list of all Bible books (root)
 * - [BibleDetailScreen] — chapter grid → verse list (when a book is selected)
 *
 * On a phone those are alternatives, one level at a time, and the toolbar
 * title, back-arrow and tab visibility are controlled by the parent App scaffold
 * via [onNavigationChanged] and [onRegisterBackAction]. With [twoPane] set all
 * three levels are on screen at once — books, chapters, verses — and this screen
 * draws its own pane headers.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BibleScreen(
    appSettings: AppSettings,
    isDemoMode: Boolean = false,
    settingsSaveToken: Int,
    onNavigationChanged: (book: BibleBook?, chapter: Int?) -> Unit,
    onRegisterBackAction: (action: (() -> Unit)?) -> Unit,
    pendingNavBookName: String? = null,
    pendingNavChapter: Int? = null,
    pendingNavVerses: Set<Int> = emptySet(),
    onPendingNavHandled: () -> Unit = {},
    onScheduleRefresh: () -> Unit = {},
    /** Lay the three levels out side by side rather than one at a time. */
    twoPane: Boolean = false,
    /** Opens the schedule drawer. Only used in [twoPane], which owns its header. */
    onMenu: (() -> Unit)? = null,
    /** Opens settings. Only used in [twoPane], which owns its header. */
    onSettings: (() -> Unit)? = null,
    providedViewModel: BibleViewModel? = null,
    /** Translations on this device, for the selector above the books. Null hides the selector. */
    bibles: LocalBibleRepository? = null,
    /** Opens the Bibles screen on a page. Null where Bibles cannot be downloaded (the web). */
    onOpenBibles: ((BiblesPage) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    // Use the session-scoped ViewModel passed from App.kt when available.
    // The internal fallback is only here so the composable still works in
    // isolation (e.g. Compose Previews or tests).
    val vm: BibleViewModel = providedViewModel
        ?: viewModel(key = isDemoMode.toString()) {
            BibleViewModel(appSettings, ServerEventService(appSettings), isDemoMode)
        }

    LaunchedEffect(settingsSaveToken) { if (settingsSaveToken > 0) vm.onSettingsSaved(settingsSaveToken) }
    val books               by vm.books.collectAsState()
    val bookSearchQuery     by vm.bookSearchQuery.collectAsState()
    val selectedBook        by vm.selectedBook.collectAsState()
    val selectedChapter     by vm.selectedChapter.collectAsState()
    val verses              by vm.verses.collectAsState()
    val isLoading           by vm.isLoading.collectAsState()
    val error               by vm.error.collectAsState()
    val isProjecting        by vm.isProjecting.collectAsState()
    val pendingRequests     by vm.pendingRequests.collectAsState()
    val isHolding           by vm.isHolding.collectAsState()
    val selectedVerseIndices by vm.selectedVerseIndices.collectAsState()
    val projectedVerseIndex  by vm.projectedVerseIndex.collectAsState()
    val splitsLongVerses    by vm.splitsLongVerses.collectAsState()
    val projectedHalf       by vm.projectedHalf.collectAsState()
    val isMultiSelectMode   by vm.isMultiSelectMode.collectAsState()
    val hasNoLocalBibles    by vm.hasNoLocalBibles.collectAsState()
    val scheduleAdded       by vm.scheduleAdded.collectAsState()
    val scheduleRefreshTrigger by vm.scheduleRefreshTrigger.collectAsState()
    val toastEvent          by vm.toastEvent.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(scheduleRefreshTrigger) { if (scheduleRefreshTrigger > 0) onScheduleRefresh() }
    BibleToasts(toastEvent, snackbarHostState, vm::toastShown)

    ReportBibleNavigation(
        selectedBook, selectedChapter, onNavigationChanged, onRegisterBackAction, vm::navigateBack,
    )

    // Intercept the system back button when a book (or chapter) is open. Not in
    // two panes: every level is already on screen, so there is no previous one
    // for back to return to.
    AppBackHandler(enabled = selectedBook != null && !twoPane, onBack = vm::navigateBack)

    FollowScheduleNavigation(
        pendingNavBookName, pendingNavChapter, pendingNavVerses, vm::navigateToBookAndChapter, onPendingNavHandled,
    )

    val colors = LocalAppColors.current

    if (hasNoLocalBibles) {
        BibleTabEmpty(onOpenBibles, modifier)
        return
    }

    // The three levels, each named once, because the phone shows one at a time and
    // the tablet shows all three at once.
    val booksPane: @Composable () -> Unit = {
        BibleBooksScreen(
            books, bookSearchQuery, vm::setBookSearchQuery, vm::selectBook, isLoading,
            Modifier.fillMaxSize(),
            header = { bibles?.let { BibleTranslationPicker(it, twoPane, onOpenBibles) } },
        )
    }
    val chaptersPane: @Composable (BibleBook, Int) -> Unit = { book, columns ->
        ChaptersGrid(book, vm::selectChapter, Modifier.fillMaxSize(), selectedChapter, columns)
    }
    val versesPane: @Composable (BibleBook, Int) -> Unit = { book, chapter ->
        BibleVersesPane(
            book = book,
            selectedChapter = chapter,
            verses = verses,
            isProjecting = isProjecting,
            selectedVerseIndices = selectedVerseIndices,
            projectedVerseIndex = projectedVerseIndex,
            onChapterSelect = vm::selectChapter,
            onVerseToggleSelection = vm::toggleVerseSelection,
            onToggleProjecting = vm::toggleProjecting,
            onAddToSchedule = vm::addToSchedule,
            pendingRequests = pendingRequests,
            modifier = Modifier.fillMaxSize(),
            isLoading = isLoading,
            isHolding = isHolding,
            isMultiSelectMode = isMultiSelectMode,
            onToggleMultiSelect = vm::toggleMultiSelectMode,
            onToggleHold = vm::toggleHold,
            onClearDisplay = vm::clearDisplay,
            splitsLongVerses = splitsLongVerses,
            projectedHalf = projectedHalf,
            onVerseHalfTap = vm::selectVerseHalf,
        )
    }
    val errorBanner: @Composable () -> Unit = { BibleErrorBanner(error, vm::refresh) }

    Box(modifier = modifier.fillMaxSize().background(colors.background)) {
        BibleLevels(
            twoPane, selectedBook, selectedChapter, isLoading, vm::refresh,
            errorBanner, booksPane, chaptersPane, versesPane, onMenu, onSettings,
        )
        ToastHost(snackbarHostState)
    }
}

/** Shows each toast the ViewModel raises, once, in this tab's own wording. */
@Composable
private fun BibleToasts(
    toastEvent: ToastEvent?,
    hostState: SnackbarHostState,
    onShown: () -> Unit,
) {
    val message = toastEvent?.bibleToastMessage()
    LaunchedEffect(toastEvent) {
        if (message != null) {
            hostState.showSnackbar(message = message, duration = SnackbarDuration.Short)
            onShown()
        }
    }
}

/**
 * Tells the App scaffold how deep into the Bible the operator is, so its header
 * can name the place and its back arrow can climb out of it.
 *
 * The callbacks are held through [rememberUpdatedState] because the effects key
 * on the *position*, not on the lambdas: a recomposition that hands over fresh
 * lambdas must not re-report a navigation that has not changed.
 */
@Composable
private fun ReportBibleNavigation(
    book: BibleBook?,
    chapter: Int?,
    onNavigationChanged: (BibleBook?, Int?) -> Unit,
    onRegisterBackAction: ((() -> Unit)?) -> Unit,
    onBack: () -> Unit,
) {
    val currentOnNavigationChanged by rememberUpdatedState(onNavigationChanged)
    LaunchedEffect(book, chapter) {
        currentOnNavigationChanged(book, chapter)
    }

    val currentOnRegisterBackAction by rememberUpdatedState(onRegisterBackAction)
    val currentOnBack by rememberUpdatedState(onBack)
    DisposableEffect(book) {
        if (book != null) {
            currentOnRegisterBackAction { currentOnBack() }
        } else {
            currentOnRegisterBackAction(null)
        }
        onDispose { currentOnRegisterBackAction(null) }
    }
}

/** The books request having failed, said where the Retry that fixes it is. */
@Composable
private fun BibleErrorBanner(error: String?, onRetry: () -> Unit) {
    if (error == null) return
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.danger.copy(alpha = 0.12f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = error,
            color = colors.danger,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f)
        )
        StandardButton(
            text = stringResource(Res.string.bible_retry),
            onClick = onRetry,
            hierarchy = ButtonHierarchy.Tertiary,
            intent = ButtonIntent.Critical,
        )
    }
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
internal fun ToastEvent.bibleToastMessage(): String = when (this) {
    is ToastEvent.BibleLive                 -> stringResource(Res.string.toast_bible_live)
    is ToastEvent.BibleAddedToSchedule      -> stringResource(Res.string.toast_bible_added_to_schedule, reference)
    is ToastEvent.FailedToProjectBible      -> stringResource(Res.string.toast_failed_to_project_bible, reason)
    is ToastEvent.FailedToAddBibleSchedule  -> stringResource(Res.string.toast_failed_to_add_bible_schedule, reason)
    is ToastEvent.RequestDenied             -> stringResource(Res.string.toast_request_denied)
    is ToastEvent.SessionBlocked            -> stringResource(Res.string.toast_session_blocked)
    is ToastEvent.WaitingForDesktop         -> stringResource(Res.string.toast_waiting_for_desktop)
    is ToastEvent.RequestRejected           -> stringResource(Res.string.toast_request_rejected, httpStatus.toString())
    is ToastEvent.RequestRejectedWithReason -> stringResource(Res.string.toast_request_rejected_reason, reason)
    else                                    -> ""
}

/** Opens the book and chapter a schedule row asked for, once, then says it is done. */
@Composable
private fun FollowScheduleNavigation(
    bookName: String?,
    chapter: Int?,
    verses: Set<Int>,
    navigate: (bookName: String, chapter: Int, verses: Set<Int>) -> Unit,
    onHandled: () -> Unit,
) {
    LaunchedEffect(bookName, chapter) {
        if (bookName == null || chapter == null) return@LaunchedEffect
        navigate(bookName, chapter, verses)
        onHandled()
    }
}

/**
 * Searchable list of Bible books.
 * Pure UI composable — no ViewModel dependency.
 */
@Composable
fun BibleBooksScreen(
    books: List<BibleBook>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onBookSelect: (BibleBook) -> Unit,
    isLoading: Boolean = false,
    modifier: Modifier = Modifier,
    /** Drawn above the search — the translation selector, where there is one. */
    header: @Composable () -> Unit = {},
) {
    val colors = LocalAppColors.current
    Column(modifier = modifier.fillMaxSize().background(colors.background)) {
        header()
        SearchField(
            query = searchQuery,
            onQueryChange = onSearchQueryChange,
            placeholder = stringResource(Res.string.bible_search_placeholder),
            clearContentDescription = stringResource(Res.string.action_clear),
            modifier = Modifier
                .testTag(UiTags.BIBLE_SEARCH)
                .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing12),
        )

        when {
            books.isEmpty() && searchQuery.isNotEmpty() -> Box(
                modifier = Modifier.fillMaxSize().testTag(UiTags.BIBLE_NO_MATCH),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(Res.string.bible_no_match),
                    color = colors.muted,
                    fontSize = 15.sp
                )
            }
            books.isEmpty() && !isLoading -> Box(
                modifier = Modifier.fillMaxSize().testTag(UiTags.BIBLE_NO_BOOKS),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(Res.string.bible_no_books),
                    color = colors.muted,
                    fontSize = 15.sp
                )
            }
            books.isNotEmpty() -> {
                val listState = rememberLazyListState()
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().verticalScrollbar(listState)
                ) {
                    items(books) { book ->
                        BibleBookRow(book = book, onSelect = { onBookSelect(book) })
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun BibleBookRow(book: BibleBook, onSelect: () -> Unit) {
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(UiTags.bibleBook(book.displayName))
            .background(if (colors.isDark) androidx.compose.ui.graphics.Color.Transparent else colors.surface)
            .clickable { onSelect() }
            .height(60.dp)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = book.displayName,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = colors.text,
            modifier = Modifier.weight(1f)
        )
        if (book.totalChapters > 0) {
            Text(
                text = stringResource(Res.string.bible_chapters_count, book.totalChapters),
                fontSize = 13.sp,
                color = colors.dim
            )
        }
        Icon(
            imageVector = vectorResource(IconsRes.drawable.ic_keyboard_arrow_right),
            contentDescription = null,
            tint = colors.dim,
            modifier = Modifier.size(20.dp)
        )
    }
}
