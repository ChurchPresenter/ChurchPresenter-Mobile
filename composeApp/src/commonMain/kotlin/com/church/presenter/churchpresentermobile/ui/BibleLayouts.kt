package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.church.presenter.churchpresentermobile.composables.list.PullToRefresh
import com.church.presenter.churchpresentermobile.composables.surface.HorizontalDivider
import com.church.presenter.churchpresentermobile.composables.surface.VerticalDivider
import com.church.presenter.churchpresentermobile.model.BibleBook
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.bible_chapter_label
import com.church.presenter.churchpresentermobile.strings.bible_chapters_overline
import com.church.presenter.churchpresentermobile.strings.bible_pane_empty_body
import com.church.presenter.churchpresentermobile.strings.bible_pane_empty_title
import com.church.presenter.churchpresentermobile.strings.tab_bible
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import org.jetbrains.compose.resources.stringResource

/*
 * The Bible tab's two arrangements of its three levels — books, chapters, verses —
 * and the switch between them. Apart from [BibleScreen], which wires the ViewModel
 * up, so that file stays about the wiring.
 */

/** The three levels in whichever arrangement the window calls for: side by side, or one at a time. */
@Composable
internal fun BibleLevels(
    twoPane: Boolean,
    book: BibleBook?,
    chapter: Int?,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    errorBanner: @Composable () -> Unit,
    booksPane: @Composable () -> Unit,
    chaptersPane: @Composable (BibleBook, Int) -> Unit,
    versesPane: @Composable (BibleBook, Int) -> Unit,
    onMenu: (() -> Unit)?,
    onSettings: (() -> Unit)?,
) {
    if (twoPane) {
        BibleThreePane(
            book = book,
            chapter = chapter,
            errorBanner = errorBanner,
            booksPane = booksPane,
            chaptersPane = chaptersPane,
            versesPane = versesPane,
            onMenu = onMenu,
            onSettings = onSettings,
        )
    } else {
        BibleOnePane(
            book = book,
            chapter = chapter,
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            errorBanner = errorBanner,
            booksPane = booksPane,
            chaptersPane = chaptersPane,
            versesPane = versesPane,
        )
    }
}

/**
 * The phone's arrangement: one level at a time, with the header's back arrow to
 * climb out of it.
 *
 * Separate from [BibleScreen] only so the coordinator above stays about wiring
 * the ViewModel up rather than about layout — the two arrangements sit side by
 * side and read as the alternatives they are.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BibleOnePane(
    book: BibleBook?,
    chapter: Int?,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    errorBanner: @Composable () -> Unit,
    booksPane: @Composable () -> Unit,
    chaptersPane: @Composable (BibleBook, Int) -> Unit,
    versesPane: @Composable (BibleBook, Int) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        errorBanner()
        PullToRefresh(
            refreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            when {
                book != null && chapter != null -> versesPane(book, chapter)
                book != null -> chaptersPane(book, PHONE_CHAPTER_COLUMNS)
                else -> booksPane()
            }
        }
    }
}

/**
 * The tablet's arrangement for the Bible tab: books, chapters and verses in
 * three panes rather than three screens.
 *
 * The phone walks down those levels one at a time and climbs back with the
 * header's back arrow. Here there is nothing to climb back to, so each pane
 * carries its own heading — the tab's over the books, the reference over the
 * verses — and the two panes to the right stand empty until a book, then a
 * chapter, is picked.
 *
 * @param errorBanner Drawn inside the books pane rather than across all three:
 *   it is the books request that failed, and its Retry reloads that list.
 *
 * `internal` rather than private so the screenshot suite can frame the
 * arrangement with plain data — reaching it through [BibleScreen] would mean
 * standing up a ViewModel and a WebSocket to photograph three `Column`s.
 */
@Composable
internal fun BibleThreePane(
    book: BibleBook?,
    chapter: Int?,
    errorBanner: @Composable () -> Unit,
    booksPane: @Composable () -> Unit,
    chaptersPane: @Composable (BibleBook, Int) -> Unit,
    versesPane: @Composable (BibleBook, Int) -> Unit,
    modifier: Modifier = Modifier,
    onMenu: (() -> Unit)? = null,
    onSettings: (() -> Unit)? = null,
) {
    Row(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.width(BibleBooksPaneWidth).fillMaxHeight()) {
            ScreenHeader(
                title = stringResource(Res.string.tab_bible),
                onMenu = onMenu,
                onSettings = onSettings,
            )
            errorBanner()
            Box(modifier = Modifier.weight(1f)) { booksPane() }
        }

        VerticalDivider(fullHeight = true)

        // Kept in place, empty, rather than appearing when a book is picked:
        // a pane that materialises mid-tap shifts the verses out from under the
        // finger already reaching for them.
        Column(
            modifier = Modifier
                .width(BibleChaptersPaneWidth)
                .fillMaxHeight(),
        ) {
            // No horizontal padding here: the grid below brings its own, and
            // padding the pane as well left two chapter cells unable to fit.
            OverlineRow(
                label = stringResource(Res.string.bible_chapters_overline),
                modifier = Modifier.padding(
                    start = AppTheme.spacing.spacing16,
                    end = AppTheme.spacing.spacing16,
                    top = AppTheme.spacing.spacing24,
                    bottom = AppTheme.spacing.spacing10,
                ),
            )
            if (book != null) {
                Box(modifier = Modifier.weight(1f)) { chaptersPane(book, PANE_CHAPTER_COLUMNS) }
            }
        }

        VerticalDivider(fullHeight = true)

        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            if (book != null && chapter != null) {
                ScreenHeader(
                    title = "${book.displayName} · ${stringResource(Res.string.bible_chapter_label)} $chapter",
                )
                HorizontalDivider()
                Box(modifier = Modifier.weight(1f)) { versesPane(book, chapter) }
            } else {
                EmptyState(
                    title = stringResource(Res.string.bible_pane_empty_title),
                    body = stringResource(Res.string.bible_pane_empty_body),
                    modifier = Modifier.fillMaxWidth().weight(1f),
                )
            }
        }
    }
}

/**
 * Chapters per row, on a phone and in the tablet's chapter pane.
 *
 * Two numbers rather than one adaptive rule: the phone shows the grid *instead
 * of* the books and gets the width for four, while the pane is a narrow column
 * between the books and the verses and fits two.
 */
private const val PHONE_CHAPTER_COLUMNS = 4
private const val PANE_CHAPTER_COLUMNS = 2
