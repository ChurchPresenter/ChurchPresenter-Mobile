package com.church.presenter.churchpresentermobile.ui.bibles

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.bibleimport.catalog.BibleSource
import com.church.presenter.churchpresentermobile.bibleimport.catalog.CatalogSnapshot
import com.church.presenter.churchpresentermobile.bibleimport.catalog.SourceStatus
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.chip.Tag
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.model.ProgressStatus
import com.church.presenter.churchpresentermobile.composables.model.SpinnerSize
import com.church.presenter.churchpresentermobile.composables.model.TagIntent
import com.church.presenter.churchpresentermobile.composables.progress.LinearProgress
import com.church.presenter.churchpresentermobile.composables.progress.ProgressSpinner
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_check
import com.church.presenter.churchpresentermobile.icons.ic_download
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.bible_catalog_empty_hint
import com.church.presenter.churchpresentermobile.strings.bible_catalog_error_generic
import com.church.presenter.churchpresentermobile.strings.bible_catalog_error_network
import com.church.presenter.churchpresentermobile.strings.bible_catalog_error_rate_limited
import com.church.presenter.churchpresentermobile.strings.bible_catalog_stale_notice
import com.church.presenter.churchpresentermobile.strings.bibles_catalog_failed_title
import com.church.presenter.churchpresentermobile.strings.bibles_catalog_loading
import com.church.presenter.churchpresentermobile.strings.bibles_catalog_updated_days
import com.church.presenter.churchpresentermobile.strings.bibles_catalog_updated_today
import com.church.presenter.churchpresentermobile.strings.bibles_no_match
import com.church.presenter.churchpresentermobile.strings.bibles_row_get
import com.church.presenter.churchpresentermobile.strings.bibles_row_installed
import com.church.presenter.churchpresentermobile.strings.bibles_row_queued
import com.church.presenter.churchpresentermobile.strings.bibles_row_retry
import com.church.presenter.churchpresentermobile.strings.bibles_translations_count
import com.church.presenter.churchpresentermobile.strings.bibles_try_again
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.ui.verticalScrollbar
import com.church.presenter.churchpresentermobile.viewmodel.CatalogRow
import com.church.presenter.churchpresentermobile.viewmodel.RowStatus
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/** The list itself, or what stands in for it: loading, failed, nothing matching. */
@Composable
internal fun CatalogList(
    ui: CatalogUi,
    actions: CatalogActions,
    modifier: Modifier = Modifier,
    horizontalPadding: Int = 16,
) {
    val colors = LocalAppColors.current
    when {
        ui.snapshot.isUnavailable && ui.isLoading -> Box(
            modifier.fillMaxWidth().testTag(BiblesTags.CATALOG_LOADING),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing16),
            ) {
                ProgressSpinner(
                    size = SpinnerSize.Regular,
                )
                Text(
                    stringResource(Res.string.bibles_catalog_loading),
                    color = colors.muted,
                    style = AppTheme.typography.caption,
                )
            }
        }
        ui.snapshot.isUnavailable -> CatalogFailed(ui.snapshot, actions.onRetry, modifier)
        else -> {
            val state = rememberLazyListState()
            LazyColumn(
                state = state,
                modifier = modifier.fillMaxWidth().verticalScrollbar(state),
                contentPadding = PaddingValues(
                    start = horizontalPadding.dp,
                    end = horizontalPadding.dp,
                    bottom = AppTheme.spacing.spacing24,
                ),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
            ) {
                item(key = "overline") { CatalogOverline(ui) }
                if (ui.snapshot.sources.values.any { it is SourceStatus.Stale }) {
                    item(
                        key = "stale",
                    ) { Notice(stringResource(Res.string.bible_catalog_stale_notice), BiblesTags.CATALOG_STALE) }
                }
                val zefaniaLimited = ui.snapshot.sources[BibleSource.ZEFANIA] is SourceStatus.RateLimited
                if (ui.filter.source == BibleSource.ZEFANIA && zefaniaLimited) {
                    item(key = "limited") { Notice(stringResource(Res.string.bible_catalog_error_rate_limited), null) }
                }
                if (ui.view.rows.isEmpty()) {
                    item(key = "none") { NoMatch() }
                }
                items(ui.view.rows, key = { it.bible.key }) { row -> CatalogRowCard(row) { actions.onRow(row) } }
            }
        }
    }
}

/** "1,248 TRANSLATIONS ........ Catalog updated today" — or the source's name when one is chosen. */
@Composable
private fun CatalogOverline(ui: CatalogUi) {
    val colors = LocalAppColors.current
    val label = ui.filter.source?.label ?: stringResource(
        Res.string.bibles_translations_count,
        grouped(ui.view.rows.size),
    )
    val fetchedAt = ui.snapshot.fetchedAtMs
    val days = if (fetchedAt == null) 0L else (ui.nowMs - fetchedAt).coerceAtLeast(0L) / MS_PER_DAY
    Row(
        Modifier.fillMaxWidth().padding(
            start = AppTheme.spacing.spacing04,
            end = AppTheme.spacing.spacing04,
            top = AppTheme.spacing.spacing16,
            bottom = 0.dp,
        ),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Overline(label)
        Text(
            if (days == 0L) {
                stringResource(Res.string.bibles_catalog_updated_today)
            } else {
                stringResource(
                    Res.string.bibles_catalog_updated_days,
                    days.toInt(),
                )
            },
            color = colors.muted,
            style = AppTheme.typography.caption,
        )
    }
}

@Composable
private fun Notice(text: String, tag: String?) {
    val colors = LocalAppColors.current
    Text(
        text,
        color = colors.secondary,
        style = AppTheme.typography.caption,
        modifier = Modifier
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .fillMaxWidth()
            .clip(AppTheme.shapes.radius12)
            .background(colors.warningTint)
            .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing10),
    )
}

@Composable
private fun NoMatch() {
    val colors = LocalAppColors.current
    Column(
        Modifier.fillMaxWidth().testTag(BiblesTags.CATALOG_NO_MATCH).padding(vertical = AppTheme.spacing.spacing48),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(Res.string.bibles_no_match),
            color = colors.text,
            style = AppTheme.typography.labelLarge,
        )
        Text(
            stringResource(Res.string.bible_catalog_empty_hint),
            color = colors.muted,
            style = AppTheme.typography.caption,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = AppTheme.spacing.spacing06),
        )
    }
}

/** No source produced a list: why, and a way to try again. */
@Composable
private fun CatalogFailed(snapshot: CatalogSnapshot, onRetry: () -> Unit, modifier: Modifier) {
    val colors = LocalAppColors.current
    val statuses = snapshot.sources.values
    val reason = when {
        statuses.any { it is SourceStatus.Offline } -> stringResource(Res.string.bible_catalog_error_network)
        statuses.any { it is SourceStatus.RateLimited } -> stringResource(Res.string.bible_catalog_error_rate_limited)
        else -> stringResource(Res.string.bible_catalog_error_generic)
    }
    Column(
        modifier.fillMaxWidth().testTag(BiblesTags.CATALOG_FAILED).padding(AppTheme.spacing.spacing32),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            stringResource(Res.string.bibles_catalog_failed_title),
            color = colors.text,
            style = AppTheme.typography.titleSmall,
        )
        Text(
            reason,
            color = colors.muted,
            style = AppTheme.typography.caption,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = AppTheme.spacing.spacing08, bottom = AppTheme.spacing.spacing20),
        )
        StandardButton(
            text = stringResource(Res.string.bibles_try_again),
            onClick = onRetry,
            modifier = Modifier.testTag(BiblesTags.CATALOG_RETRY),
            hierarchy = ButtonHierarchy.Secondary,
            intent = ButtonIntent.Neutral,
        )
    }
}

/** One translation — design 2a's card: testament tile, name, language and format, trailing action. */
@Composable
internal fun CatalogRowCard(row: CatalogRow, selected: Boolean = false, onClick: () -> Unit) {
    val colors = LocalAppColors.current
    val bible = row.bible
    val installing = row.status is RowStatus.Installing || row.status is RowStatus.Queued
    val highlighted = installing || selected
    val shape = AppTheme.shapes.radius16
    Row(
        Modifier
            .testTag(BiblesTags.catalogRow(bible.key))
            .fillMaxWidth()
            .clip(shape)
            .background(if (highlighted) colors.bibleChosenFill else colors.bibleCardFill)
            .border(1.dp, if (highlighted) colors.bibleChosenEdge else colors.bibleCardEdge, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
    ) {
        TestamentTile(bible.testament)
        Column(Modifier.weight(1f)) {
            Text(
                bible.displayName,
                color = colors.text,
                style = AppTheme.typography.bodyMediumBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                Modifier.padding(top = AppTheme.spacing.spacing06),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06),
            ) {
                Text(
                    bible.languageLabel,
                    color = colors.muted,
                    style = AppTheme.typography.caption,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Tag(bible.source.format.label, allCaps = false)
            }
        }
        RowAction(row)
    }
}

@Composable
private fun RowAction(row: CatalogRow) {
    val colors = LocalAppColors.current
    val tag = BiblesTags.rowAction(row.bible.key)
    when (val status = row.status) {
        RowStatus.Installed -> Tag(
            text = stringResource(Res.string.bibles_row_installed),
            modifier = Modifier.testTag(tag),
            intent = TagIntent.Success,
            icon = vectorResource(IconsRes.drawable.ic_check),
        )
        is RowStatus.Installing -> Column(Modifier.testTag(tag).width(72.dp)) {
            Text(
                "${(status.fraction * PERCENT).toInt()}%",
                color = colors.accent,
                style = AppTheme.typography.labelSmall,
                modifier = Modifier.padding(bottom = AppTheme.spacing.spacing06),
            )
            LinearProgress(status.fraction, ProgressStatus.Running)
        }
        RowStatus.Queued -> Tag(
            text = stringResource(Res.string.bibles_row_queued),
            modifier = Modifier.testTag(tag),
        )
        RowStatus.Failed -> Tag(
            text = stringResource(Res.string.bibles_row_retry),
            modifier = Modifier.testTag(tag),
            intent = TagIntent.Danger,
        )
        RowStatus.Available -> Tag(
            // eBible's catalogue publishes no sizes, so those rows say what the button does.
            text = if (row.bible.sizeBytes > 0) {
                sizeLabel(row.bible.sizeBytes)
            } else {
                stringResource(Res.string.bibles_row_get)
            },
            modifier = Modifier.testTag(tag),
            icon = vectorResource(IconsRes.drawable.ic_download),
            allCaps = false,
        )
    }
}

private const val MS_PER_DAY = 24L * 60 * 60 * 1000

private const val PERCENT = 100
