package com.church.presenter.churchpresentermobile.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.calendar.PickerBook
import com.church.presenter.churchpresentermobile.calendar.findBook
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.chip.FilterChip
import com.church.presenter.churchpresentermobile.composables.field.TextField
import com.church.presenter.churchpresentermobile.composables.model.IconButtonSize
import com.church.presenter.churchpresentermobile.composables.model.IconButtonStyle
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_add
import com.church.presenter.churchpresentermobile.model.PresetSummary
import com.church.presenter.churchpresentermobile.model.RowKind
import com.church.presenter.churchpresentermobile.model.Song
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.calendar_duration
import com.church.presenter.churchpresentermobile.strings.calendar_ministry_hint
import com.church.presenter.churchpresentermobile.strings.calendar_no_matches
import com.church.presenter.churchpresentermobile.strings.calendar_no_presets
import com.church.presenter.churchpresentermobile.strings.calendar_no_songs
import com.church.presenter.churchpresentermobile.strings.calendar_tap_add
import com.church.presenter.churchpresentermobile.strings.calendar_tap_verse_hint
import com.church.presenter.churchpresentermobile.strings.calendar_what_happens
import com.church.presenter.churchpresentermobile.strings.calendar_who_or_note
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

private const val VERSE_COLUMNS = 7
private const val MAX_VERSES_SHOWN = 60

/** One card in a picker list: a kind badge, the title, a line under it, and a `+` on the right. */
@Composable
internal fun PickerCard(
    kind: String,
    title: String,
    subtitle: String,
    selected: Boolean,
    onSelect: () -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    CalendarCard(modifier = modifier, selected = selected, onClick = onSelect) {
        KindBadge(kind, size = 28.dp)
        Column(modifier = Modifier.weight(1f)) {
            TitleText(title, style = AppTheme.typography.bodyMediumSemiBold)
            if (subtitle.isNotEmpty()) MutedText(subtitle)
        }
        IconButton(
            icon = vectorResource(IconsRes.drawable.ic_add),
            contentDescription = stringResource(Res.string.calendar_tap_add),
            onClick = onAdd,
            style = IconButtonStyle.Accent,
            size = IconButtonSize.ExtraSmall,
        )
    }
}

/** The song list as lazy items: a library can hold thousands, and composing them all at once ran out of memory. */
internal fun LazyListScope.songItems(
    songs: List<Song>,
    query: String,
    selected: Song?,
    onSelect: (Song) -> Unit,
    onAdd: (Song) -> Unit,
) {
    val filtered = filterSongs(songs, query)
    when {
        songs.isEmpty() -> item { HintText(stringResource(Res.string.calendar_no_songs)) }
        filtered.isEmpty() -> item { HintText(stringResource(Res.string.calendar_no_matches)) }
    }
    items(filtered, key = { it.identity }) { song ->
        PickerCard(
            kind = RowKind.SONG,
            title = songLabel(song),
            subtitle = song.bookName.orEmpty(),
            selected = selected?.identity == song.identity,
            onSelect = { onSelect(song) },
            onAdd = { onAdd(song) },
            modifier = Modifier.testTag(PickerTags.song(songLabel(song))),
        )
    }
}

internal fun songLabel(song: Song): String {
    val title = song.secondaryTitle?.takeIf { it.isNotBlank() }?.let { "${song.title} · $it" } ?: song.title
    return if (song.number.isNotBlank() && song.number != "0") "${song.number} - $title" else title
}

internal fun filterSongs(songs: List<Song>, query: String): List<Song> {
    val needle = query.trim().lowercase()
    if (needle.isEmpty()) return songs
    return songs.filter { song ->
        song.title.lowercase().contains(needle) || song.number.lowercase().startsWith(needle) ||
            song.author.orEmpty().lowercase().contains(needle) ||
            song.secondaryTitle.orEmpty().lowercase().contains(needle)
    }
}

/** Book chips, then the chapter grid, then the verses of the picked chapter when they are known. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BibleTab(
    books: List<PickerBook>,
    query: String,
    book: PickerBook?,
    chapter: Int?,
    verseCount: Int?,
    verseFrom: Int?,
    verseTo: Int?,
    onBook: (PickerBook) -> Unit,
    onChapter: (Int) -> Unit,
    onVerse: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10)) {
        if (book == null) {
            val shown = books.filter { query.isBlank() || findBook(query, listOf(it)) != null }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06),
            ) {
                shown.forEach { book ->
                    FilterChip(
                        label = book.name,
                        selected = false,
                        onSelectedChange = { onBook(book) },
                        modifier = Modifier.testTag(PickerTags.book(book.number)),
                    )
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06),
            ) {
                FilterChip(
                    label = book.name,
                    selected = true,
                    onSelectedChange = { onBook(book) },
                    modifier = Modifier.testTag(PickerTags.book(book.number)),
                )
                if (chapter != null) {
                    FilterChip(
                        label = chapter.toString(),
                        selected = true,
                        onSelectedChange = { onChapter(chapter) },
                        modifier = Modifier.testTag(PickerTags.OPEN_CHAPTER),
                    )
                }
                Text(
                    text = stringResource(Res.string.calendar_tap_verse_hint),
                    color = colors.muted,
                    style = AppTheme.typography.caption,
                    modifier = Modifier.weight(1f).padding(start = AppTheme.spacing.spacing06),
                    maxLines = 2,
                )
            }
            if (chapter == null) {
                NumberGrid(book.chapters, null, null, PickerTags::chapter, onChapter)
            } else if (verseCount != null) {
                NumberGrid(verseCount, verseFrom, verseTo, PickerTags::verse, onVerse)
            } else {
                NumberGrid(MAX_VERSES_SHOWN, verseFrom, verseTo, PickerTags::verse, onVerse)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NumberGrid(count: Int, from: Int?, to: Int?, tagFor: (Int) -> String, onTap: (Int) -> Unit) {
    val colors = LocalAppColors.current
    FlowRow(
        maxItemsInEachRow = VERSE_COLUMNS,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06),
    ) {
        for (n in 1..count) {
            val inRange = from != null && n >= from && n <= (to ?: from)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .testTag(tagFor(n))
                    .clip(AppTheme.shapes.radius08)
                    .background(if (inRange) colors.accentTint else colors.surface)
                    .border(1.dp, if (inRange) colors.accent else colors.borderSubtle, AppTheme.shapes.radius08)
                    .clickable { onTap(n) }
                    .padding(vertical = AppTheme.spacing.spacing10),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    n.toString(),
                    color = if (inRange) colors.accent else colors.text,
                    style = AppTheme.typography.labelMedium,
                )
            }
        }
        // Empty cells finish a short last row, so its numbers keep the width of those above.
        repeat((VERSE_COLUMNS - count % VERSE_COLUMNS) % VERSE_COLUMNS) { Spacer(Modifier.weight(1f)) }
    }
}

/** What happens · who · how long, with the row read back as a card. */
@Composable
internal fun MinistryTab(
    what: String,
    who: String,
    duration: String,
    onWhat: (String) -> Unit,
    onWho: (String) -> Unit,
    onDuration: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12)) {
        TextField(
            value = what,
            onValueChange = onWhat,
            modifier = Modifier.testTag(PickerTags.MINISTRY_WHAT),
            label = stringResource(Res.string.calendar_what_happens),
        )
        TextField(
            value = who,
            onValueChange = onWho,
            modifier = Modifier.testTag(PickerTags.MINISTRY_WHO),
            label = stringResource(Res.string.calendar_who_or_note),
        )
        TextField(
            value = duration,
            onValueChange = onDuration,
            modifier = Modifier.testTag(PickerTags.MINISTRY_DURATION),
            label = stringResource(Res.string.calendar_duration),
            placeholder = "3:30",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        if (what.isNotBlank()) {
            CalendarCard {
                KindBadge(RowKind.MINISTRY, size = 28.dp)
                Column(modifier = Modifier.weight(1f)) {
                    TitleText(what, style = AppTheme.typography.bodyMediumSemiBold)
                    MutedText(listOf(who, duration).filter { it.isNotBlank() }.joinToString(" · "))
                }
                Text(
                    text = stringResource(Res.string.calendar_tap_add).uppercase(),
                    color = LocalAppColors.current.accent,
                    style = AppTheme.typography.overlineSpacing00,
                )
            }
        }
        HintText(stringResource(Res.string.calendar_ministry_hint))
    }
}

internal fun LazyListScope.presetItems(
    presets: List<PresetSummary>,
    query: String,
    selected: PresetSummary?,
    onSelect: (PresetSummary) -> Unit,
    onAdd: (PresetSummary) -> Unit,
) {
    val filtered = presets.filter { query.isBlank() || it.name.contains(query.trim(), ignoreCase = true) }
    when {
        presets.isEmpty() -> item { HintText(stringResource(Res.string.calendar_no_presets)) }
        filtered.isEmpty() -> item { HintText(stringResource(Res.string.calendar_no_matches)) }
    }
    items(filtered, key = { it.id }) { preset ->
        PickerCard(
            kind = preset.kind,
            title = preset.name,
            subtitle = preset.detail,
            selected = selected?.id == preset.id,
            modifier = Modifier.testTag(PickerTags.preset(preset.id)),
            onSelect = { onSelect(preset) },
            onAdd = { onAdd(preset) },
        )
    }
}

@Composable
internal fun HintText(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        color = LocalAppColors.current.muted,
        style = AppTheme.typography.caption,
        modifier = modifier.padding(vertical = AppTheme.spacing.spacing04),
    )
}
