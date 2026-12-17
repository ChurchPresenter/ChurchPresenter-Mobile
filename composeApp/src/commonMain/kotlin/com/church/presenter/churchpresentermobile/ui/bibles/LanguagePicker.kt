package com.church.presenter.churchpresentermobile.ui.bibles

import com.church.presenter.churchpresentermobile.strings.action_clear
import com.church.presenter.churchpresentermobile.composables.field.SearchField
import androidx.compose.runtime.getValue
import com.church.presenter.churchpresentermobile.composables.chip.ActionChip
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_check
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_arrow_down
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_arrow_up
import com.church.presenter.churchpresentermobile.icons.ic_language_outlined
import org.jetbrains.compose.resources.vectorResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.strings.bibles_all_languages
import com.church.presenter.churchpresentermobile.strings.bibles_done
import com.church.presenter.churchpresentermobile.strings.bibles_language
import com.church.presenter.churchpresentermobile.strings.bibles_on_this_device
import com.church.presenter.churchpresentermobile.strings.bibles_search_languages
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.verticalScrollbar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextOverflow
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.viewmodel.CatalogView
import com.church.presenter.churchpresentermobile.viewmodel.LanguageOption
import org.jetbrains.compose.resources.stringResource

/** "Language  All languages ........ 1,248 ⌄" */
@Composable
internal fun LanguageButton(
    view: CatalogView,
    language: String?,
    open: Boolean,
    height: Int = 42,
    onClick: () -> Unit,
) {
    val colors = LocalAppColors.current
    val shape = RoundedCornerShape(12.dp)
    val chosen = view.languages.firstOrNull { it.code == language }
    val name = if (language == null) stringResource(Res.string.bibles_all_languages) else chosen?.name ?: language
    val count = chosen?.count ?: view.sourceTotal
    Row(
        Modifier
            .testTag(BiblesTags.LANGUAGE_BUTTON)
            .fillMaxWidth()
            .height(height.dp)
            .clip(shape)
            .background(colors.searchFill)
            .border(1.dp, if (open) colors.accent else colors.cardEdge, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = AppTheme.spacing.spacing16),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10),
    ) {
        Icon(
            vectorResource(IconsRes.drawable.ic_language_outlined),
            contentDescription = null,
            tint = colors.muted,
            modifier = Modifier.size(16.dp),
        )
        Text(
            stringResource(Res.string.bibles_language),
            color = if (colors.isDark) colors.muted else colors.dim,
            style = AppTheme.typography.labelSmall,
        )
        Text(
            name,
            color = colors.text,
            style = AppTheme.typography.bodyMediumBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            grouped(count),
            color = if (colors.isDark) colors.muted else colors.dim,
            style = AppTheme.typography.labelSmall,
        )
        Icon(
            vectorResource(
                if (open) IconsRes.drawable.ic_keyboard_arrow_up
                else IconsRes.drawable.ic_keyboard_arrow_down,
            ),
            contentDescription = null,
            tint = colors.muted,
            modifier = Modifier.size(14.dp),
        )
    }
}

/** The language picker — design 2e, a tall sheet over the catalogue. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LanguageSheet(view: CatalogView, language: String?, onPick: (String?) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = LocalAppColors.current.sheetBackground,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        LanguagePicker(
            view = view,
            language = language,
            onPick = { onPick(it); onDismiss() },
            onDone = onDismiss,
            modifier = Modifier.padding(
                horizontal = AppTheme.spacing.spacing16,
            ).padding(bottom = AppTheme.spacing.spacing20).navigationBarsPadding(),
        )
    }
}

/**
 * The picker's content, shared by the phone's sheet and the tablet's dropdown (5a).
 *
 * @param onDone Null hides the header — the tablet dropdown has none.
 */
@Composable
internal fun LanguagePicker(
    view: CatalogView,
    language: String?,
    onPick: (String?) -> Unit,
    onDone: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    var filter by remember { mutableStateOf("") }
    val languages = view.languages.drop(1)
    val needle = filter.trim()
    val shown = languages.filter {
        needle.isEmpty() ||
            it.name.contains(needle, ignoreCase = true) ||
            it.code.orEmpty().contains(needle, ignoreCase = true)
    }
    Column(modifier.testTag(BiblesTags.LANGUAGE_SHEET)) {
        if (onDone != null) {
            Row(
                Modifier.fillMaxWidth().padding(
                    start = AppTheme.spacing.spacing04,
                    end = AppTheme.spacing.spacing04,
                    bottom = AppTheme.spacing.spacing16,
                ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(Res.string.bibles_language),
                    color = colors.text,
                    style = AppTheme.typography.titleSmall,
                )
                StandardButton(
                    text = stringResource(Res.string.bibles_done),
                    onClick = onDone,
                    modifier = Modifier.testTag(BiblesTags.LANGUAGE_DONE),
                    hierarchy = ButtonHierarchy.Tertiary,
                )
            }
        }
        SearchField(
            query = filter,
            onQueryChange = { filter = it },
            placeholder = stringResource(Res.string.bibles_search_languages, languages.size),
            clearContentDescription = stringResource(Res.string.action_clear),
            modifier = Modifier.testTag(BiblesTags.CATALOG_SEARCH),
        )
        if (onDone != null && view.deviceLanguages.isNotEmpty() && filter.isBlank()) {
            Overline(
                stringResource(Res.string.bibles_on_this_device),
                Modifier.padding(
                    start = AppTheme.spacing.spacing04,
                    top = AppTheme.spacing.spacing16,
                    bottom = AppTheme.spacing.spacing06,
                ),
            )
            Row(
                Modifier.padding(horizontal = AppTheme.spacing.spacing04),
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
            ) {
                view.deviceLanguages.forEach { option ->
                    ActionChip(label = option.name, onClick = { onPick(option.code) })
                }
            }
            Overline(
                stringResource(Res.string.bibles_all_languages),
                Modifier.padding(
                    start = AppTheme.spacing.spacing04,
                    top = AppTheme.spacing.spacing16,
                    bottom = AppTheme.spacing.spacing04,
                ),
            )
        } else {
            Box(Modifier.height(8.dp))
        }
        val state = rememberLazyListState()
        LazyColumn(state = state, modifier = Modifier.weight(1f, fill = false).verticalScrollbar(state)) {
            if (filter.isBlank()) {
                item(key = "all") {
                    LanguageRow(
                        LanguageOption(null, stringResource(Res.string.bibles_all_languages), view.sourceTotal),
                        language == null,
                    ) { onPick(null) }
                }
            }
            items(
                shown,
                key = { it.code.orEmpty() },
            ) { option -> LanguageRow(option, option.code == language) { onPick(option.code) } }
        }
    }
}

@Composable
private fun LanguageRow(option: LanguageOption, chosen: Boolean, onClick: () -> Unit) {
    val colors = LocalAppColors.current
    Row(
        Modifier
            .testTag(BiblesTags.language(option.code))
            .semantics { selected = chosen }
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(if (chosen) colors.chosenFill else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
    ) {
        Box(Modifier.width(16.dp)) {
            if (chosen) Icon(
                vectorResource(IconsRes.drawable.ic_check),
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(14.dp),
            )
        }
        Text(
            option.name,
            color = if (chosen) colors.accent else colors.text,
            style = if (chosen) AppTheme.typography.labelLarge else AppTheme.typography.labelLargeMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(grouped(option.count), color = colors.muted, style = AppTheme.typography.labelSmall)
    }
}
