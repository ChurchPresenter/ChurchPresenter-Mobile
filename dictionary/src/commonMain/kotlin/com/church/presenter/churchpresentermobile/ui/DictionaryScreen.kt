package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.button.SegmentedButton
import com.church.presenter.churchpresentermobile.composables.chip.FilterChip
import com.church.presenter.churchpresentermobile.composables.chip.Tag
import com.church.presenter.churchpresentermobile.composables.feedback.ToastHostState
import com.church.presenter.churchpresentermobile.composables.field.SearchField
import com.church.presenter.churchpresentermobile.composables.menu.Menu
import com.church.presenter.churchpresentermobile.composables.menu.MenuItem
import com.church.presenter.churchpresentermobile.composables.model.ChipColor
import com.church.presenter.churchpresentermobile.composables.model.IconButtonSize
import com.church.presenter.churchpresentermobile.composables.model.IconButtonStyle
import com.church.presenter.churchpresentermobile.composables.model.SegmentedOption
import com.church.presenter.churchpresentermobile.composables.model.SpinnerSize
import com.church.presenter.churchpresentermobile.composables.progress.ProgressSpinner
import com.church.presenter.churchpresentermobile.composables.sheet.BottomSheet
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_close
import com.church.presenter.churchpresentermobile.icons.ic_desktop_windows_outlined
import com.church.presenter.churchpresentermobile.icons.ic_playlist_add
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.BibleBook
import com.church.presenter.churchpresentermobile.model.DictionaryVersesResponse
import com.church.presenter.churchpresentermobile.model.StrongsEntry
import com.church.presenter.churchpresentermobile.network.DictionaryFilter
import com.church.presenter.churchpresentermobile.network.DictionaryService
import com.church.presenter.churchpresentermobile.network.WsSender
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.action_clear
import com.church.presenter.churchpresentermobile.strings.action_go_live
import com.church.presenter.churchpresentermobile.strings.dictionary_appears_in
import com.church.presenter.churchpresentermobile.strings.dictionary_appears_in_count
import com.church.presenter.churchpresentermobile.strings.dictionary_definition
import com.church.presenter.churchpresentermobile.strings.dictionary_filter_all
import com.church.presenter.churchpresentermobile.strings.dictionary_filter_greek
import com.church.presenter.churchpresentermobile.strings.dictionary_filter_hebrew
import com.church.presenter.churchpresentermobile.strings.dictionary_kjv_usage
import com.church.presenter.churchpresentermobile.strings.dictionary_no_entries
import com.church.presenter.churchpresentermobile.strings.dictionary_occurrences
import com.church.presenter.churchpresentermobile.strings.dictionary_occurrences_count
import com.church.presenter.churchpresentermobile.strings.dictionary_ref_book
import com.church.presenter.churchpresentermobile.strings.dictionary_ref_chapter
import com.church.presenter.churchpresentermobile.strings.dictionary_ref_clear
import com.church.presenter.churchpresentermobile.strings.dictionary_ref_verse
import com.church.presenter.churchpresentermobile.strings.dictionary_search_placeholder
import com.church.presenter.churchpresentermobile.strings.dictionary_uses
import com.church.presenter.churchpresentermobile.strings.label_add_to_schedule
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.viewmodel.DictionaryBible
import com.church.presenter.churchpresentermobile.viewmodel.DictionaryViewModel
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

private val strongsRefRegex = Regex("[HG]\\d{1,5}")

/** Digits between thousands separators. */
private const val DIGIT_GROUP = 3

/**
 * Groups an integer with commas: 2606 → "2,606".
 *
 * `internal` rather than private so the grouping itself can be tested without
 * rendering a screen — every occurrence count the operator reads goes through it.
 */
internal fun Int.grouped(): String {
    val s = toString()
    val sb = StringBuilder()
    for ((i, c) in s.withIndex()) {
        if (i > 0 && (s.length - i) % DIGIT_GROUP == 0) sb.append(',')
        sb.append(c)
    }
    return sb.toString()
}

/**
 * Strong's dictionary index (design screens 11a/b) + entry sheet (10a).
 * Search + Hebrew/Greek filter, entry rows with occurrence counts, and a detail
 * bottom sheet with occurrences / root / definition (tappable links) / KJV usage.
 *
 * @param bibleServiceFactory The Bible the reference filter picks from.
 * @param settingsSaveToken Goes up each time Settings are saved, which repeats the search.
 * @param pendingQuery What to search for on arrival, from an entry tapped in the schedule.
 * @param onPendingQueryTaken The search was taken, so the caller can forget it.
 * @param serviceFactory How the tab reaches the desktop; tests pass a fake one.
 */
@Composable
fun DictionaryScreen(
    appSettings: AppSettings,
    eventService: WsSender,
    bibleServiceFactory: (AppSettings) -> DictionaryBible,
    modifier: Modifier = Modifier,
    settingsSaveToken: Int = 0,
    pendingQuery: String? = null,
    onPendingQueryTaken: () -> Unit = {},
    serviceFactory: (AppSettings) -> DictionaryService = { DictionaryService(it, eventService) },
) {
    val viewModel: DictionaryViewModel = viewModel(key = "dictionary") {
        DictionaryViewModel(appSettings, eventService, serviceFactory, bibleServiceFactory)
    }
    val colors = LocalAppColors.current
    val query by viewModel.searchQuery.collectAsState()
    val filter by viewModel.filter.collectAsState()
    val books by viewModel.books.collectAsState()
    val refBook by viewModel.refBook.collectAsState()
    val refChapter by viewModel.refChapter.collectAsState()
    val refVerse by viewModel.refVerse.collectAsState()
    val refVerseCount by viewModel.refVerseCount.collectAsState()
    val entries by viewModel.entries.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val selectedEntry by viewModel.selectedEntry.collectAsState()
    val appearsIn by viewModel.appearsIn.collectAsState()
    val appearsInLoading by viewModel.appearsInLoading.collectAsState()
    val projectedNumber by viewModel.projectedNumber.collectAsState()
    val scheduleAdded by viewModel.scheduleAdded.collectAsState()
    val actionError by viewModel.actionError.collectAsState()

    val toastState = remember { ToastHostState() }

    LaunchedEffect(settingsSaveToken) { if (settingsSaveToken > 0) viewModel.onSettingsSaved() }
    LaunchedEffect(pendingQuery) {
        pendingQuery?.let {
            if (it.isNotBlank()) viewModel.setSearchQuery(it)
            onPendingQueryTaken()
        }
    }
    ActionErrorToast(toastState, actionError, onShown = { viewModel.clearActionError() })

    Box(modifier = modifier.fillMaxSize().background(colors.background)) {
        Column(Modifier.fillMaxSize()) {
            DictionarySearchField(query = query, onQueryChange = { viewModel.setSearchQuery(it) })
            DictionaryFilterTabs(
                filter = filter,
                onSelect = { viewModel.setFilter(it) },
                modifier = Modifier
                    .padding(horizontal = AppTheme.spacing.spacing16)
                    .padding(bottom = AppTheme.spacing.spacing08),
            )
            ReferenceFilterRow(
                books = books,
                selectedBook = refBook,
                selectedChapter = refChapter,
                selectedVerse = refVerse,
                verseCount = refVerseCount,
                onBookSelected = { viewModel.setRefBook(it) },
                onChapterSelected = { viewModel.setRefChapter(it) },
                onVerseSelected = { viewModel.setRefVerse(it) },
                onClear = { viewModel.clearReference() },
                modifier = Modifier
                    .padding(horizontal = AppTheme.spacing.spacing16)
                    .padding(bottom = AppTheme.spacing.spacing08),
            )

            DictionaryResults(
                error = error,
                isLoading = isLoading,
                entries = entries,
                projectedNumber = projectedNumber,
                onSelect = { viewModel.selectEntry(it) },
            )
        }

        BottomToastHost(toastState)
    }

    selectedEntry?.let { entry ->
        EntryDetailSheet(
            entry = entry,
            scheduleAdded = scheduleAdded,
            appearsIn = appearsIn,
            appearsInLoading = appearsInLoading,
            onProject = { viewModel.projectSelected() },
            onAddToSchedule = { viewModel.addSelectedToSchedule() },
            onOpenNumber = { viewModel.selectByNumber(it) },
            onDismiss = { viewModel.clearSelection() },
        )
    }
}

/** Shows [error], an action the desktop refused, for as long as a toast lasts. */
@Composable
private fun ActionErrorToast(toastState: ToastHostState, error: String?, onShown: () -> Unit) {
    LaunchedEffect(error) {
        error?.let {
            toastState.show(it)
            onShown()
        }
    }
}

@Composable
private fun DictionarySearchField(query: String, onQueryChange: (String) -> Unit) {
    SearchField(
        query = query,
        onQueryChange = onQueryChange,
        placeholder = stringResource(Res.string.dictionary_search_placeholder),
        clearContentDescription = stringResource(Res.string.action_clear),
        modifier = Modifier
            .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing12)
            .testTag(UiTags.DICT_SEARCH),
    )
}

/** All / Hebrew / Greek: which testament's lexicon the list draws from. */
@Composable
private fun DictionaryFilterTabs(
    filter: DictionaryFilter,
    onSelect: (DictionaryFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    SegmentedButton(
        options = listOf(
            stringResource(Res.string.dictionary_filter_all),
            stringResource(Res.string.dictionary_filter_hebrew),
            stringResource(Res.string.dictionary_filter_greek),
        ).mapIndexed { segment, label ->
            SegmentedOption(label, modifier = Modifier.testTag(UiTags.dictFilter(segment)))
        },
        selectedIndex = when (filter) {
            DictionaryFilter.ALL -> 0
            DictionaryFilter.HEBREW -> 1
            DictionaryFilter.GREEK -> 2
        },
        onSelect = {
            onSelect(
                when (it) {
                    1 -> DictionaryFilter.HEBREW
                    2 -> DictionaryFilter.GREEK
                    else -> DictionaryFilter.ALL
                },
            )
        },
        modifier = modifier,
    )
}

/** The entry list, or what stands in for it: the error, the first load, or no matches. */
@Composable
private fun DictionaryResults(
    error: String?,
    isLoading: Boolean,
    entries: List<StrongsEntry>,
    projectedNumber: String?,
    onSelect: (StrongsEntry) -> Unit,
) {
    val colors = LocalAppColors.current
    when {
        error != null -> Box(Modifier.fillMaxSize(), Alignment.Center) {
            Text(
                error,
                color = colors.danger,
                style = AppTheme.typography.bodyMedium,
                modifier = Modifier.testTag(UiTags.DICT_ERROR),
            )
        }
        isLoading && entries.isEmpty() -> Box(Modifier.fillMaxSize(), Alignment.Center) {
            ProgressSpinner(
                modifier = Modifier.testTag(UiTags.DICT_LOADING),
                size = SpinnerSize.Large,
            )
        }
        entries.isEmpty() -> Box(Modifier.fillMaxSize(), Alignment.Center) {
            Text(
                stringResource(Res.string.dictionary_no_entries),
                color = colors.muted,
                style = AppTheme.typography.labelLargeRegular,
                modifier = Modifier.testTag(UiTags.DICT_EMPTY),
            )
        }
        else -> LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = AppTheme.spacing.spacing16,
                end = AppTheme.spacing.spacing16,
                bottom = AppTheme.spacing.spacing24,
            ),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
        ) {
            items(entries, key = { it.number }) { entry ->
                EntryRow(
                    entry = entry,
                    isLive = projectedNumber == entry.number,
                    onClick = { onSelect(entry) },
                    modifier = Modifier.testTag(UiTags.dictEntry(entry.number)),
                )
            }
        }
    }
}

/**
 * Cascading Book → Chapter → Verse filter shown under the search bar.
 *
 * The chapter dropdown only appears once a book is chosen, and the verse dropdown
 * only once a chapter is chosen (and its verse count is known). A clear button
 * resets the whole reference filter. Hidden entirely until the book list loads.
 */
@Composable
private fun ReferenceFilterRow(
    books: List<BibleBook>,
    selectedBook: BibleBook?,
    selectedChapter: Int?,
    selectedVerse: Int?,
    verseCount: Int,
    onBookSelected: (BibleBook?) -> Unit,
    onChapterSelected: (Int?) -> Unit,
    onVerseSelected: (Int?) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (books.isEmpty()) return
    val colors = LocalAppColors.current
    Row(
        modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
    ) {
        RefDropdown(
            placeholder = stringResource(Res.string.dictionary_ref_book),
            selectedLabel = selectedBook?.displayName,
            options = books.map { it.displayName },
            onSelect = { onBookSelected(books[it]) },
            tag = UiTags.DICT_REF_BOOK,
        )
        if (selectedBook != null) {
            val chapters = (1..selectedBook.totalChapters).toList()
            RefDropdown(
                placeholder = stringResource(Res.string.dictionary_ref_chapter),
                selectedLabel = selectedChapter?.toString(),
                options = chapters.map { it.toString() },
                onSelect = { onChapterSelected(chapters[it]) },
                tag = UiTags.DICT_REF_CHAPTER,
            )
        }
        if (selectedBook != null && selectedChapter != null && verseCount > 0) {
            Text(
                text = ":",
                color = colors.muted,
                style = AppTheme.typography.bodyLargeSemiBold,
            )
            val verses = (1..verseCount).toList()
            RefDropdown(
                placeholder = stringResource(Res.string.dictionary_ref_verse),
                selectedLabel = selectedVerse?.toString(),
                options = verses.map { it.toString() },
                onSelect = { onVerseSelected(verses[it]) },
                tag = UiTags.DICT_REF_VERSE,
            )
        }
        if (selectedBook != null) {
            IconButton(
                icon = vectorResource(IconsRes.drawable.ic_close),
                contentDescription = stringResource(Res.string.dictionary_ref_clear),
                onClick = onClear,
                modifier = Modifier.testTag(UiTags.DICT_REF_CLEAR),
                size = IconButtonSize.ExtraSmall,
            )
        }
    }
}

/**
 * A filter chip that opens its options, used by [ReferenceFilterRow]. [onSelect] receives
 * the chosen index; [tag] names the pill, and each menu entry under it, for a
 * UI test — the placeholders are `stringResource`s and render empty in the
 * wasmJs test runtime.
 */
@Composable
private fun RefDropdown(
    placeholder: String,
    selectedLabel: String?,
    options: List<String>,
    onSelect: (Int) -> Unit,
    tag: String,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        FilterChip(
            label = selectedLabel ?: placeholder,
            selected = selectedLabel != null,
            onSelectedChange = { expanded = true },
            modifier = Modifier.testTag(tag),
            dropdown = true,
        )
        Menu(expanded = expanded, onDismiss = { expanded = false }) {
            options.forEachIndexed { idx, opt ->
                MenuItem(
                    text = opt,
                    onClick = {
                        onSelect(idx)
                        expanded = false
                    },
                    modifier = Modifier.testTag(UiTags.refOption(tag, idx)),
                    selected = opt == selectedLabel,
                )
            }
        }
    }
}

@Composable
private fun EntryRow(
    entry: StrongsEntry,
    isLive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    val shape = AppTheme.shapes.radius16
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (isLive) colors.accentTint else colors.surface)
            .border(1.dp, if (isLive) colors.accent else colors.borderSubtle, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
    ) {
        Tag(
            text = entry.number,
            color = if (entry.number.startsWith("G")) ChipColor.Song else ChipColor.Bible,
            allCaps = false,
        )
        Column(Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
            ) {
                Text(
                    text = entry.word,
                    color = colors.text,
                    style = AppTheme.typography.bodyLargeSemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (entry.transliteration.isNotBlank()) {
                    Text(
                        text = entry.transliteration,
                        color = colors.muted,
                        style = AppTheme.typography.caption,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (entry.definition.isNotBlank()) {
                Spacer(Modifier.height(AppTheme.spacing.spacing02))
                Text(
                    text = entry.definition,
                    color = colors.muted,
                    style = AppTheme.typography.caption,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (entry.occurrences > 0) {
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.testTag(UiTags.dictEntryUses(entry.number)),
            ) {
                Text(
                    entry.occurrences.grouped(),
                    color = colors.text,
                    style = AppTheme.typography.labelMedium,
                )
                Text(
                    stringResource(Res.string.dictionary_uses),
                    color = colors.dim,
                    style = AppTheme.typography.overlineSpacing04,
                )
            }
        }
    }
}

@Composable
private fun EntryDetailSheet(
    entry: StrongsEntry,
    scheduleAdded: Boolean,
    appearsIn: DictionaryVersesResponse?,
    appearsInLoading: Boolean,
    onProject: () -> Unit,
    onAddToSchedule: () -> Unit,
    onOpenNumber: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalAppColors.current
    BottomSheet(onDismiss = onDismiss) {
        EntryDetail(
            entry = entry,
            scheduleAdded = scheduleAdded,
            appearsIn = appearsIn,
            appearsInLoading = appearsInLoading,
            onProject = onProject,
            onAddToSchedule = onAddToSchedule,
            onOpenNumber = onOpenNumber,
        )
    }
}

/**
 * Everything the entry sheet shows, without the sheet around it.
 *
 * `internal` and separate from [EntryDetailSheet] so a test can compose it
 * directly: a [BottomSheet] brings a scrim, a drag handle and a spring
 * animation that have nothing to do with what this content says, and none of
 * the words below are reachable until that animation settles.
 */
@Composable
internal fun EntryDetail(
    entry: StrongsEntry,
    scheduleAdded: Boolean,
    appearsIn: DictionaryVersesResponse?,
    appearsInLoading: Boolean,
    onProject: () -> Unit,
    onAddToSchedule: () -> Unit,
    onOpenNumber: (String) -> Unit,
) {
    val colors = LocalAppColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(UiTags.DICT_SHEET)
            .verticalScrollWithScrollbar(rememberScrollState())
            .padding(
                start = AppTheme.spacing.spacing20,
                end = AppTheme.spacing.spacing20,
                bottom = AppTheme.spacing.spacing28,
            ),
    ) {
        // Header: solid number pill + language + actions
        Row(verticalAlignment = Alignment.CenterVertically) {
            Tag(
                text = entry.number,
                color = if (entry.number.startsWith("G")) ChipColor.Song else ChipColor.Bible,
                allCaps = false,
            )
            Spacer(Modifier.size(AppTheme.spacing.spacing10))
            Text(
                text = if (entry.isHebrew) {
                    stringResource(Res.string.dictionary_filter_hebrew)
                } else if (entry.isGreek) {
                    stringResource(Res.string.dictionary_filter_greek)
                } else {
                    ""
                },
                color = colors.muted,
                style = AppTheme.typography.caption,
                modifier = Modifier.testTag(UiTags.DICT_SHEET_LANGUAGE),
            )
            Spacer(Modifier.weight(1f))
            IconButton(
                icon = vectorResource(IconsRes.drawable.ic_playlist_add),
                contentDescription = stringResource(Res.string.label_add_to_schedule),
                onClick = onAddToSchedule,
                modifier = Modifier.testTag(UiTags.DICT_SHEET_ADD_TO_SCHEDULE),
                style = if (scheduleAdded) IconButtonStyle.Accent else IconButtonStyle.Tile,
                size = IconButtonSize.Small,
            )
            Spacer(Modifier.size(AppTheme.spacing.spacing08))
            IconButton(
                icon = vectorResource(IconsRes.drawable.ic_desktop_windows_outlined),
                contentDescription = stringResource(Res.string.action_go_live),
                onClick = onProject,
                modifier = Modifier.testTag(UiTags.DICT_SHEET_PROJECT),
                style = IconButtonStyle.Accent,
                size = IconButtonSize.Small,
            )
        }

        Spacer(Modifier.height(AppTheme.spacing.spacing16))
        // Centered word / transliteration / pronunciation
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(entry.word, color = colors.text, style = AppTheme.typography.displayLarge)
            if (entry.transliteration.isNotBlank()) {
                Spacer(Modifier.height(AppTheme.spacing.spacing06))
                Text(
                    entry.transliteration,
                    color = colors.secondary,
                    style = AppTheme.typography.labelLargeMedium,
                    modifier = Modifier.testTag(UiTags.DICT_SHEET_TRANSLITERATION),
                )
            }
            if (entry.pronunciation.isNotBlank()) {
                Text(
                    entry.pronunciation,
                    color = colors.muted,
                    style = AppTheme.typography.caption,
                    modifier = Modifier.testTag(UiTags.DICT_SHEET_PRONUNCIATION),
                )
            }
        }

        Spacer(Modifier.height(AppTheme.spacing.spacing20))
        // Occurrences card. Part of Speech and Root were removed — neither is
        // available in the Strong's data set (Part of Speech has no source; Root
        // was only a heuristic extracted from the definition text).
        MetaCard(
            label = stringResource(Res.string.dictionary_occurrences),
            modifier = Modifier.fillMaxWidth().testTag(UiTags.DICT_SHEET_OCCURRENCES),
        ) {
            Text(
                stringResource(Res.string.dictionary_occurrences_count, entry.occurrences.grouped()),
                color = colors.text,
                style = AppTheme.typography.bodyMediumSemiBold,
            )
        }

        if (entry.definition.isNotBlank()) {
            SectionLabel(stringResource(Res.string.dictionary_definition))
            DefinitionText(entry.definition, entry.number, onOpenNumber)
        }
        if (entry.kjvUsage.isNotBlank()) {
            SectionLabel(stringResource(Res.string.dictionary_kjv_usage))
            Text(
                entry.kjvUsage,
                color = colors.secondary,
                style = AppTheme.typography.bodyMedium,
                modifier = Modifier.testTag(UiTags.DICT_SHEET_KJV_USAGE),
            )
        }

        // Appears in — verses where this Strong's number occurs. The active
        // reference filter (if any) orders its scope first (see ViewModel).
        val verses = appearsIn?.verses.orEmpty()
        if (appearsInLoading && verses.isEmpty()) {
            SectionLabel(stringResource(Res.string.dictionary_appears_in))
            Spacer(Modifier.height(AppTheme.spacing.spacing04))
            ProgressSpinner(
                modifier = Modifier.testTag(UiTags.DICT_SHEET_APPEARS_LOADING),
                size = SpinnerSize.Inline,
            )
        } else if (verses.isNotEmpty()) {
            val shown = verses.size
            val total = appearsIn?.total ?: shown
            Spacer(Modifier.height(AppTheme.spacing.spacing20))
            Row(
                Modifier.fillMaxWidth().testTag(UiTags.DICT_SHEET_APPEARS_IN),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(Res.string.dictionary_appears_in).uppercase(),
                    color = colors.muted,
                    style = AppTheme.typography.overlineSpacing04,
                )
                if (total > shown) {
                    Spacer(Modifier.weight(1f))
                    Text(
                        stringResource(
                            Res.string.dictionary_appears_in_count,
                            shown.grouped(),
                            total.grouped(),
                        ),
                        color = colors.muted,
                        style = AppTheme.typography.labelSmall,
                        modifier = Modifier.testTag(UiTags.DICT_SHEET_APPEARS_COUNT),
                    )
                }
            }
            Spacer(Modifier.height(AppTheme.spacing.spacing06))
            verses.forEach { v ->
                Column(
                    Modifier.fillMaxWidth()
                        .testTag(UiTags.dictAppearsVerse(v.reference))
                        .padding(vertical = AppTheme.spacing.spacing06),
                ) {
                    Text(
                        v.reference,
                        color = colors.accent,
                        style = AppTheme.typography.labelMedium,
                    )
                    if (v.text.isNotBlank()) {
                        Spacer(Modifier.height(AppTheme.spacing.spacing02))
                        Text(
                            v.text,
                            color = colors.secondary,
                            style = AppTheme.typography.caption,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaCard(label: String, modifier: Modifier = Modifier, value: @Composable () -> Unit) {
    val colors = LocalAppColors.current
    Column(
        modifier = modifier
            .clip(AppTheme.shapes.radius12)
            .background(colors.inputBg)
            .padding(horizontal = AppTheme.spacing.spacing12, vertical = AppTheme.spacing.spacing10),
    ) {
        Text(
            label.uppercase(),
            color = colors.muted,
            style = AppTheme.typography.overlineSpacing04,
        )
        Spacer(Modifier.height(AppTheme.spacing.spacing04))
        value()
    }
}

@Composable
private fun SectionLabel(label: String) {
    val colors = LocalAppColors.current
    Spacer(Modifier.height(AppTheme.spacing.spacing20))
    Text(
        label.uppercase(),
        color = colors.muted,
        style = AppTheme.typography.overlineSpacing04,
    )
    Spacer(Modifier.height(AppTheme.spacing.spacing06))
}

/**
 * One stretch of a definition: plain words, or a Strong's number that should be
 * tappable ([link] is the number to open).
 */
internal data class DefinitionRun(val text: String, val link: String? = null)

/**
 * Splits [definition] into the runs [DefinitionText] renders.
 *
 * Which words become links is the whole decision here, and it is the one that
 * can be wrong: a cross-reference that is not tappable is a dead end, and the
 * entry's own number linking back to itself is a loop. Pulled out of the
 * composable so it can be asserted on directly rather than through a rendered
 * `AnnotatedString`.
 */
internal fun definitionRuns(definition: String, ownNumber: String): List<DefinitionRun> {
    val runs = mutableListOf<DefinitionRun>()
    var last = 0
    for (m in strongsRefRegex.findAll(definition)) {
        if (m.range.first > last) runs += DefinitionRun(definition.substring(last, m.range.first))
        val ref = m.value
        runs += if (ref == ownNumber) DefinitionRun(ref) else DefinitionRun(ref, link = ref)
        last = m.range.last + 1
    }
    if (last < definition.length) runs += DefinitionRun(definition.substring(last))
    return runs
}

/** Definition text with tappable H####/G#### Strong's links (excluding the entry's own number). */
@Composable
private fun DefinitionText(definition: String, ownNumber: String, onOpenNumber: (String) -> Unit) {
    val colors = LocalAppColors.current
    val linkStyle = AppTheme.typography.bodyMediumMedium.toSpanStyle().copy(color = colors.accent)
    val annotated = buildAnnotatedString {
        for (run in definitionRuns(definition, ownNumber)) {
            val ref = run.link
            if (ref == null) {
                append(run.text)
            } else {
                withLink(LinkAnnotation.Clickable(tag = ref, linkInteractionListener = { onOpenNumber(ref) })) {
                    withStyle(linkStyle) { append(run.text) }
                }
            }
        }
    }
    Text(
        annotated,
        color = colors.secondary,
        style = AppTheme.typography.bodyMedium,
        modifier = Modifier.testTag(UiTags.DICT_SHEET_DEFINITION),
    )
}
