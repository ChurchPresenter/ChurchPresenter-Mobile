package com.church.presenter.churchpresentermobile.shell

import androidx.compose.runtime.Composable
import com.church.presenter.churchpresentermobile.model.AppTab
import com.church.presenter.churchpresentermobile.model.BibleBook
import com.church.presenter.churchpresentermobile.model.MoreDestination
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.announcements_title
import com.church.presenter.churchpresentermobile.strings.app_title
import com.church.presenter.churchpresentermobile.strings.bible_chapter_label
import com.church.presenter.churchpresentermobile.strings.media_title
import com.church.presenter.churchpresentermobile.strings.tab_bible
import com.church.presenter.churchpresentermobile.strings.tab_library
import com.church.presenter.churchpresentermobile.strings.tab_more
import com.church.presenter.churchpresentermobile.strings.tab_presentation
import com.church.presenter.churchpresentermobile.strings.tab_songs
import com.church.presenter.churchpresentermobile.ui.ScreenHeader
import com.church.presenter.churchpresentermobile.ui.moreDestinationTitle
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The header over the tab on show: the open song's or chapter's, or else the tab's own.
 *
 * A phone has it across the top of the window. A tablet has it inside the content column, because the
 * rail owns the left edge.
 */
@Composable
internal fun AppHeader(scope: ShellScope, pane: PaneActions) {
    val navigation = scope.navigation
    val song = navigation.song.takeIf { navigation.inSongDetail }
    val book = navigation.bibleBook.takeIf { navigation.inBibleDetail }
    when {
        song != null -> ScreenHeader(
            title = song.title,
            subtitle = song.bookName?.takeIf { it.isNotBlank() },
            onBack = { navigation.songBack?.invoke() },
            onSettings = pane.onSettings,
        )
        book != null -> BibleDetailHeader(book, navigation.bibleChapter, navigation.bibleBack, pane)
        // Both draw their own.
        scope.calendarOpen -> Unit
        navigation.selectedTab == AppTab.LIBRARY && navigation.libraryEditor != null -> Unit
        navigation.inMoreDetail -> ScreenHeader(
            title = moreDestinationTitle(navigation.moreDestination),
            onBack = { navigation.moreDestination = null },
            // The dictionary's design has no gear; Q&A's does.
            onSettings = if (navigation.moreDestination == MoreDestination.QA) pane.onSettings else null,
        )
        else -> ScreenHeader(
            title = stringResource(tabTitle(navigation.selectedTab)),
            onMenu = pane.onMenu,
            onSettings = pane.onSettings,
        )
    }
}

@Composable
private fun BibleDetailHeader(book: BibleBook, chapter: Int?, onBack: (() -> Unit)?, pane: PaneActions) {
    val chapterLabel = stringResource(Res.string.bible_chapter_label)
    ScreenHeader(
        title = if (chapter != null) "${book.displayName} · $chapterLabel $chapter" else book.displayName,
        subtitle = if (chapter == null) "Select a chapter" else null,
        onBack = { onBack?.invoke() },
        onSettings = pane.onSettings,
    )
}

private fun tabTitle(tab: AppTab): StringResource = when (tab) {
    AppTab.LIBRARY -> Res.string.tab_library
    AppTab.ANNOUNCEMENTS -> Res.string.announcements_title
    AppTab.SONGS -> Res.string.tab_songs
    AppTab.BIBLE -> Res.string.tab_bible
    AppTab.MEDIA -> Res.string.media_title
    AppTab.PRESENTATION -> Res.string.tab_presentation
    AppTab.MORE -> Res.string.tab_more
    else -> Res.string.app_title
}
