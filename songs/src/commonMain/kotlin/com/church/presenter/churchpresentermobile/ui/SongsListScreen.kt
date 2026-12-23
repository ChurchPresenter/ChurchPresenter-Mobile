package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.SyncRequestHandler
import com.church.presenter.churchpresentermobile.TabNavigationHandler
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.chip.FilterChip
import com.church.presenter.churchpresentermobile.composables.field.SearchField
import com.church.presenter.churchpresentermobile.composables.list.PullToRefresh
import com.church.presenter.churchpresentermobile.composables.menu.Menu
import com.church.presenter.churchpresentermobile.composables.menu.MenuItem
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_cloud_download
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_arrow_right
import com.church.presenter.churchpresentermobile.model.AppTab
import com.church.presenter.churchpresentermobile.model.Song
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.action_clear
import com.church.presenter.churchpresentermobile.strings.book_filter_all_books
import com.church.presenter.churchpresentermobile.strings.empty_action_get_songs
import com.church.presenter.churchpresentermobile.strings.empty_action_write_song
import com.church.presenter.churchpresentermobile.strings.songs_count
import com.church.presenter.churchpresentermobile.strings.songs_empty_local_library
import com.church.presenter.churchpresentermobile.strings.songs_empty_local_library_body
import com.church.presenter.churchpresentermobile.strings.songs_table_no_match
import com.church.presenter.churchpresentermobile.strings.songs_table_no_songs
import com.church.presenter.churchpresentermobile.strings.songs_table_retry
import com.church.presenter.churchpresentermobile.strings.songs_table_search_placeholder
import com.church.presenter.churchpresentermobile.ui.library.SyncSection
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * Redesigned song list: search field + "ALL SONGS / N songs" overline + song cards
 * (accent number chip + title + book + chevron). Book filtering is preserved by
 * making the overline label a dropdown trigger.
 *
 * Signature is unchanged so [SongsTable] does not need modification.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongsListScreen(
    songs: List<Song>,
    selectedSong: Song?,
    isLoading: Boolean,
    error: String?,
    searchQuery: String,
    selectedBook: String?,
    availableBooks: List<String>,
    hasActiveFilter: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onBookSelected: (String?) -> Unit,
    onSongClick: (Song) -> Unit,
    onRefresh: () -> Unit,
    /** True when the list comes from this device's library rather than a desktop. */
    showsLocalLibrary: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current

    // Default sort: by song number ascending (design shows a numbered list).
    val sortedSongs = remember(songs) {
        songs.sortedWith(compareBy { it.number.toIntOrNull() ?: Int.MAX_VALUE })
    }

    Column(modifier = modifier.fillMaxWidth().background(colors.background)) {
        // ── Error banner ──────────────────────────────────────────────────
        if (error != null) ErrorBanner(error, onRefresh)

        // ── Search ────────────────────────────────────────────────────────
        SearchField(
            query = searchQuery,
            onQueryChange = onSearchQueryChange,
            placeholder = stringResource(Res.string.songs_table_search_placeholder),
            clearContentDescription = stringResource(Res.string.action_clear),
            modifier = Modifier
                .testTag(UiTags.SONGS_SEARCH)
                .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing12),
        )

        // ── Overline: ALL SONGS / book filter  ·  N songs ────────────────
        SongsOverline(
            selectedBook = selectedBook,
            availableBooks = availableBooks,
            count = sortedSongs.size,
            onBookSelected = onBookSelected,
            modifier = Modifier.padding(horizontal = AppTheme.spacing.spacing20, vertical = AppTheme.spacing.spacing08),
        )

        // ── List body ─────────────────────────────────────────────────────
        val listState = rememberLazyListState()
        PullToRefresh(
            refreshing = isLoading,
            onRefresh = onRefresh,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            when {
                sortedSongs.isNotEmpty() -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize().verticalScrollbar(listState),
                        contentPadding = PaddingValues(
                            start = AppTheme.spacing.spacing16,
                            end = AppTheme.spacing.spacing16,
                            top = AppTheme.spacing.spacing04,
                            bottom = AppTheme.spacing.spacing24,
                        ),
                        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
                    ) {
                        items(sortedSongs) { song ->
                            SongCard(
                                song = song,
                                isSelected = selectedSong?.identity == song.identity,
                                onClick = { onSongClick(song) },
                            )
                        }
                    }
                }
                // A local library with nothing in it is not an error — it is a phone that
                // has not been given any songs yet, and the tab says how to fix that.
                showsLocalLibrary && !hasActiveFilter -> EmptyState(
                    modifier = Modifier.testTag(UiTags.SONGS_EMPTY_LOCAL_LIBRARY),
                    title = stringResource(Res.string.songs_empty_local_library),
                    body = stringResource(Res.string.songs_empty_local_library_body),
                    actionLabel = stringResource(Res.string.empty_action_get_songs),
                    actionIcon = vectorResource(IconsRes.drawable.ic_cloud_download),
                    onAction = {
                        SyncRequestHandler.request(SyncSection.SONGS)
                        TabNavigationHandler.navigateTo(AppTab.LIBRARY)
                    },
                    secondaryLabel = stringResource(Res.string.empty_action_write_song),
                    onSecondary = { TabNavigationHandler.navigateTo(AppTab.LIBRARY) },
                )
                !isLoading -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag(
                            if (hasActiveFilter) {
                                UiTags.SONGS_EMPTY_NO_MATCH
                            } else {
                                UiTags.SONGS_EMPTY_NO_SONGS
                            },
                        )
                        .padding(AppTheme.spacing.spacing32),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (hasActiveFilter) {
                            stringResource(Res.string.songs_table_no_match)
                        } else {
                            stringResource(Res.string.songs_table_no_songs)
                        },
                        color = colors.muted,
                        style = AppTheme.typography.labelLargeRegular,
                    )
                }
            }
        }
    }
}

/**
 * What went wrong, and the one thing that might fix it.
 *
 * Sits above the list rather than replacing it: a blip mid-service must not
 * blank a catalogue the operator is working from.
 */
@Composable
private fun ErrorBanner(error: String, onRefresh: () -> Unit) {
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(UiTags.SONGS_ERROR)
            .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing06)
            .clip(AppTheme.shapes.radius12)
            .background(colors.danger.copy(alpha = 0.12f))
            .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing10),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = error,
            color = colors.danger,
            style = AppTheme.typography.caption,
            modifier = Modifier.weight(1f),
        )
        StandardButton(
            text = stringResource(Res.string.songs_table_retry),
            onClick = onRefresh,
            modifier = Modifier.testTag(UiTags.SONGS_RETRY),
            hierarchy = ButtonHierarchy.Tertiary,
            intent = ButtonIntent.Critical,
        )
    }
}

@Composable
private fun SongsOverline(
    selectedBook: String?,
    availableBooks: List<String>,
    count: Int,
    onBookSelected: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    var expanded by remember { mutableStateOf(false) }
    val allBooksLabel = stringResource(Res.string.book_filter_all_books)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Box {
            FilterChip(
                label = selectedBook ?: allBooksLabel,
                selected = selectedBook != null,
                onSelectedChange = { expanded = true },
                modifier = Modifier.testTag(UiTags.SONGS_BOOK_FILTER),
                enabled = availableBooks.isNotEmpty(),
                dropdown = true,
            )
            Menu(expanded = expanded, onDismiss = { expanded = false }) {
                MenuItem(
                    text = allBooksLabel,
                    onClick = {
                        onBookSelected(null)
                        expanded = false
                    },
                    modifier = Modifier.testTag(UiTags.bookOption(null)),
                    selected = selectedBook == null,
                )
                availableBooks.forEach { book ->
                    MenuItem(
                        text = book,
                        onClick = {
                            onBookSelected(book)
                            expanded = false
                        },
                        modifier = Modifier.testTag(UiTags.bookOption(book)),
                        selected = book == selectedBook,
                    )
                }
            }
        }
        Text(
            text = stringResource(Res.string.songs_count, count),
            color = colors.muted,
            style = AppTheme.typography.caption,
            modifier = Modifier.testTag(UiTags.SONGS_COUNT),
        )
    }
}

@Composable
private fun SongCard(
    song: Song,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalAppColors.current
    val shape = AppTheme.shapes.radius16
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(UiTags.songCard(song.number, song.bookName))
            .selectable(selected = isSelected, onClick = onClick)
            .clip(shape)
            .background(if (isSelected) colors.accentTintStrong else colors.surface)
            .border(1.dp, if (isSelected) colors.accent else colors.borderSubtle, shape)
            .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
    ) {
        // Number chip
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(AppTheme.shapes.radius12)
                .background(colors.accentTint)
                .border(1.dp, colors.accent.copy(alpha = 0.5f), AppTheme.shapes.radius12),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = song.number,
                color = colors.accent,
                style = AppTheme.typography.labelSmall,
                maxLines = 1,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                color = colors.text,
                style = AppTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            song.bookName?.takeIf { it.isNotBlank() }?.let { bookName ->
                Text(
                    text = bookName,
                    color = if (isSelected) colors.secondary else colors.muted,
                    style = AppTheme.typography.caption,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Icon(
            imageVector = vectorResource(IconsRes.drawable.ic_keyboard_arrow_right),
            contentDescription = null,
            tint = colors.dim,
            modifier = Modifier.size(20.dp),
        )
    }
}
