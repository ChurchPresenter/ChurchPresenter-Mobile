package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.model.SpinnerSize
import com.church.presenter.churchpresentermobile.composables.progress.ProgressSpinner
import com.church.presenter.churchpresentermobile.composables.surface.HorizontalDivider
import com.church.presenter.churchpresentermobile.model.BibleBook
import com.church.presenter.churchpresentermobile.model.BibleVerse
import com.church.presenter.churchpresentermobile.model.splitVerse
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.bible_multi_select_count
import com.church.presenter.churchpresentermobile.strings.bible_no_verses
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.viewmodel.DesktopRequest
import org.jetbrains.compose.resources.stringResource

/**
 * Shows either a chapter-number grid (when [selectedChapter] is null)
 * or a scrollable verse list with multi-select and a FAB speed dial.
 *
 * Verses are always tappable — tapping toggles them in/out of [selectedVerseIndices].
 * While [isProjecting] is true, tapping a verse also immediately projects it.
 * The verse currently on screen is marked by [projectedVerseIndex].
 */
@Composable
fun BibleDetailScreen(
    book: BibleBook,
    selectedChapter: Int?,
    verses: List<BibleVerse>,
    isLoading: Boolean = false,
    isProjecting: Boolean,
    isHolding: Boolean = false,
    selectedVerseIndices: Set<Int>,
    projectedVerseIndex: Int?,
    isMultiSelectMode: Boolean = false,
    onToggleMultiSelect: () -> Unit = {},
    onChapterSelect: (Int) -> Unit,
    onVerseToggleSelection: (Int) -> Unit,
    onToggleProjecting: () -> Unit,
    onToggleHold: () -> Unit = {},
    onClearDisplay: () -> Unit = {},
    onAddToSchedule: () -> Unit,
    modifier: Modifier = Modifier,
    /** Requests still waiting on the desktop; their buttons spin and take no taps. */
    pendingRequests: Set<DesktopRequest> = emptySet(),
) {
    if (selectedChapter != null) {
        BibleVersesPane(
            book = book,
            selectedChapter = selectedChapter,
            verses = verses,
            isLoading = isLoading,
            isProjecting = isProjecting,
            isHolding = isHolding,
            selectedVerseIndices = selectedVerseIndices,
            projectedVerseIndex = projectedVerseIndex,
            isMultiSelectMode = isMultiSelectMode,
            onToggleMultiSelect = onToggleMultiSelect,
            onChapterSelect = onChapterSelect,
            onVerseToggleSelection = onVerseToggleSelection,
            onToggleProjecting = onToggleProjecting,
            onToggleHold = onToggleHold,
            onClearDisplay = onClearDisplay,
            onAddToSchedule = onAddToSchedule,
            modifier = modifier,
            pendingRequests = pendingRequests,
        )
    } else {
        ChaptersGrid(
            book = book,
            onChapterSelect = onChapterSelect,
            modifier = modifier,
        )
    }
}

/**
 * The verses of the open chapter, with the swipe-between-chapters pager and the
 * action stack over them.
 *
 * Split out of [BibleDetailScreen] because the tablet lays the same three levels
 * out at once — books, chapters, verses — and needs the verses on their own,
 * without the chapter grid that the phone shows *instead of* them.
 */
@Composable
fun BibleVersesPane(
    book: BibleBook,
    selectedChapter: Int,
    verses: List<BibleVerse>,
    isProjecting: Boolean,
    selectedVerseIndices: Set<Int>,
    projectedVerseIndex: Int?,
    onChapterSelect: (Int) -> Unit,
    onVerseToggleSelection: (Int) -> Unit,
    onToggleProjecting: () -> Unit,
    onAddToSchedule: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    isHolding: Boolean = false,
    isMultiSelectMode: Boolean = false,
    onToggleMultiSelect: () -> Unit = {},
    onToggleHold: () -> Unit = {},
    onClearDisplay: () -> Unit = {},
    /** Requests still waiting on the desktop; their buttons spin and take no taps. */
    pendingRequests: Set<DesktopRequest> = emptySet(),
    /** Whether long verses are drawn as two halves, each tappable on its own. */
    splitsLongVerses: Boolean = false,
    /** The half of the projected verse on screen, when it is a long one. */
    projectedHalf: Int? = null,
    /** The half that goes up next, as (verse index, half), when the operator tapped one. */
    chosenHalf: Pair<Int, Int>? = null,
    onVerseHalfTap: (index: Int, half: Int) -> Unit = { index, _ -> onVerseToggleSelection(index) },
) {
    val colors = LocalAppColors.current
    run {
        val totalChapters = if (book.totalChapters > 0) book.totalChapters else 150
        val pagerState = rememberPagerState(
            initialPage = (selectedChapter - 1).coerceIn(0, totalChapters - 1),
        ) { totalChapters }

        // Always holds the latest selectedChapter value inside coroutines
        val currentChapterRef = rememberUpdatedState(selectedChapter)

        // Sync pager to the chapter when it changes externally (e.g. schedule nav)
        LaunchedEffect(selectedChapter) {
            val target = (selectedChapter - 1).coerceIn(0, totalChapters - 1)
            if (pagerState.currentPage != target) {
                pagerState.animateScrollToPage(target)
            }
        }

        // Load a new chapter when the user swipes to a different page
        LaunchedEffect(pagerState) {
            snapshotFlow { pagerState.settledPage }.collect { page ->
                val newChapter = page + 1
                if (newChapter != currentChapterRef.value) {
                    onChapterSelect(newChapter)
                }
            }
        }

        Box(modifier = modifier.fillMaxSize()) {
            // ── Swipeable chapter pages ────────────────────────────────────
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val isCurrentPage = page + 1 == currentChapterRef.value
                if (isCurrentPage && (!isLoading || verses.isNotEmpty())) {
                    VersesList(
                        verses = verses,
                        isProjecting = isProjecting,
                        isMultiSelectMode = isMultiSelectMode,
                        selectedVerseIndices = selectedVerseIndices,
                        projectedVerseIndex = projectedVerseIndex,
                        onVerseToggle = onVerseToggleSelection,
                        modifier = Modifier.fillMaxSize(),
                        splitsLongVerses = splitsLongVerses,
                        projectedHalf = projectedHalf,
                        chosenHalf = chosenHalf,
                        onVerseHalfTap = onVerseHalfTap,
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize().background(colors.background),
                        contentAlignment = Alignment.Center,
                    ) {
                        ProgressSpinner(
                            size = SpinnerSize.Large,
                        )
                    }
                }
            }

            // ── Action buttons (bottom-right, overlaid on the pager) ──────
            ContentActionButtons(
                isProjecting = isProjecting,
                onToggleProjecting = onToggleProjecting,
                onAddToSchedule = onAddToSchedule,
                modifier = Modifier.align(Alignment.BottomEnd),
                isHolding = isHolding,
                onToggleHold = onToggleHold,
                onClearDisplay = onClearDisplay,
                onToggleMultiSelect = onToggleMultiSelect,
                projectBusy = DesktopRequest.PROJECT in pendingRequests,
                scheduleBusy = DesktopRequest.SCHEDULE in pendingRequests,
            )
        }
    }
}

/**
 * The chapter numbers of [book].
 *
 * `internal` because the tablet puts it in a pane of its own beside the books
 * and the verses, where the phone shows it instead of them.
 *
 * @param selectedChapter Drawn as the open chapter. Null on a phone, where
 *   picking a chapter replaces this grid and there is nothing to mark.
 * @param columns How many chapters per row. Stated by the caller rather than
 *   derived from the width: the phone's four and the tablet pane's two are both
 *   design decisions, and an adaptive minimum that produced two in a 180dp pane
 *   also produced five on a large phone, where four is what the design says.
 */
@Composable
fun ChaptersGrid(
    book: BibleBook,
    onChapterSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    selectedChapter: Int? = null,
    columns: Int = 4,
) {
    val colors = LocalAppColors.current
    val count = if (book.totalChapters > 0) book.totalChapters else 150
    val gridState = rememberLazyGridState()
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        state = gridState,
        modifier = modifier
            .fillMaxSize()
            .testTag(UiTags.BIBLE_CHAPTERS_GRID)
            .background(colors.background)
            .verticalScrollbar(gridState),
        contentPadding = PaddingValues(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing16),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
    ) {
        items(count) { index ->
            val chapter = index + 1
            val isSelected = chapter == selectedChapter
            val shape = AppTheme.shapes.radius12
            Box(
                modifier = Modifier
                    .height(52.dp)
                    .testTag(UiTags.bibleChapter(chapter))
                    .clip(shape)
                    .background(if (isSelected) colors.accentTint else colors.surface)
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) colors.accent else colors.borderSubtle,
                        shape = shape,
                    )
                    .clickable { onChapterSelect(chapter) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "$chapter",
                    style = if (isSelected) AppTheme.typography.labelLarge else AppTheme.typography.labelLargeMedium,
                    color = if (isSelected) colors.accent else colors.text,
                )
            }
        }
    }
}

@Composable
private fun VersesList(
    verses: List<BibleVerse>,
    isProjecting: Boolean,
    isMultiSelectMode: Boolean,
    selectedVerseIndices: Set<Int>,
    projectedVerseIndex: Int?,
    onVerseToggle: (Int) -> Unit,
    modifier: Modifier = Modifier,
    splitsLongVerses: Boolean = false,
    projectedHalf: Int? = null,
    /** The half that goes up next, as (verse index, half), when the operator tapped one. */
    chosenHalf: Pair<Int, Int>? = null,
    onVerseHalfTap: (index: Int, half: Int) -> Unit = { index, _ -> onVerseToggle(index) },
) {
    val colors = LocalAppColors.current
    if (verses.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize().testTag(UiTags.BIBLE_NO_VERSES).background(colors.background),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(Res.string.bible_no_verses),
                color = colors.muted,
                style = AppTheme.typography.labelLargeRegular,
            )
        }
        return
    }

    Column(modifier = modifier.fillMaxSize().background(colors.background)) {
        if (isMultiSelectMode && selectedVerseIndices.isNotEmpty()) {
            Text(
                text = stringResource(Res.string.bible_multi_select_count, selectedVerseIndices.size),
                style = AppTheme.typography.labelSmall,
                color = colors.accent,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(UiTags.BIBLE_MULTI_SELECT_COUNT)
                    .background(colors.accentTint)
                    .padding(horizontal = AppTheme.spacing.spacing20, vertical = AppTheme.spacing.spacing08),
            )
        }

        val listState = rememberLazyListState()
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScrollbar(listState),
            contentPadding = PaddingValues(bottom = 200.dp), // clear FABs above snackbar
        ) {
            itemsIndexed(verses) { index, verse ->
                val isProjected = isProjecting && projectedVerseIndex == index
                val isSelected = index in selectedVerseIndices
                val nextHalf = chosenHalf?.takeIf { it.first == index }?.second ?: 0
                VerseRow(
                    index = index,
                    verse = verse,
                    isSelected = isSelected,
                    isProjected = isProjected,
                    splits = splitsLongVerses,
                    markedHalf = when {
                        isProjected -> projectedHalf ?: 0
                        isSelected && !isMultiSelectMode -> nextHalf
                        else -> null
                    },
                    onToggle = { onVerseToggle(index) },
                    onHalfTap = { half -> onVerseHalfTap(index, half) },
                )
                HorizontalDivider()
            }
        }
    }
}

/**
 * One verse of the chapter.
 *
 * A verse long enough to be two slides (see `splitVerse`) is drawn as its two
 * halves with a rule between them, and each half is its own tap target, so the
 * operator can put up either one directly. It is still one verse to select,
 * range and schedule. Only where [splits] — standalone, where this device makes
 * the slides; the desktop shows a verse whole.
 *
 * @param markedHalf The half on screen, or the one that goes up next when the verse is only selected.
 *   Null when the verse is neither, or is one of several picked, where it counts as a whole.
 */
@Composable
private fun VerseRow(
    index: Int,
    verse: BibleVerse,
    isSelected: Boolean,
    isProjected: Boolean,
    splits: Boolean,
    markedHalf: Int?,
    onToggle: () -> Unit,
    onHalfTap: (Int) -> Unit,
) {
    val colors = LocalAppColors.current
    val halves = remember(verse.displayText, splits) {
        if (splits) splitVerse(verse.displayText.trim()) else listOf(verse.displayText)
    }
    val isSplit = halves.size > 1
    val highlighted = isProjected || isSelected
    // A split verse tints only its marked half: the one the room is seeing, or is about to.
    // The strong tint, because the plain one is as light as the page itself in the light theme.
    val rowTinted = highlighted && !(isSplit && markedHalf != null)
    val leftBorderColor = if (highlighted) colors.accent else Color.Transparent
    val textColor = if (highlighted) colors.text else colors.secondary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(UiTags.bibleVerse(index))
            .selectable(selected = highlighted, onClick = if (isSplit) ({ onHalfTap(0) }) else onToggle)
            .background(if (rowTinted) colors.accentTintStrong else colors.background)
            .drawBehind { drawRect(color = leftBorderColor, size = Size(3.dp.toPx(), size.height)) }
            .padding(horizontal = AppTheme.spacing.spacing20, vertical = AppTheme.spacing.spacing12),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing16),
    ) {
        Text(
            text = "${verse.number}",
            style = AppTheme.typography.labelSmall,
            color = colors.accent,
            modifier = Modifier.padding(top = AppTheme.spacing.spacing02).widthIn(min = 18.dp),
        )
        if (!isSplit) {
            VerseText(verse.displayText, textColor)
        } else {
            Column(modifier = Modifier.weight(1f)) {
                halves.forEachIndexed { half, text ->
                    if (half > 0) HorizontalDivider()
                    val marked = markedHalf == half
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(UiTags.bibleVerseHalf(index, half))
                            .selectable(selected = marked, onClick = { onHalfTap(half) })
                            .background(if (marked) colors.accentTintStrong else Color.Transparent)
                            .padding(vertical = AppTheme.spacing.spacing04),
                    ) {
                        VerseText(text, textColor)
                    }
                }
            }
        }
    }
}

@Composable
private fun VerseText(text: String, color: Color) {
    Text(text = text, style = AppTheme.typography.bodyMedium, color = color)
}
