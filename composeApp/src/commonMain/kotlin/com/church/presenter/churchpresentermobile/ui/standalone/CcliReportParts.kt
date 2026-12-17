package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.report_bible_verses
import com.church.presenter.churchpresentermobile.strings.report_busiest_period
import com.church.presenter.churchpresentermobile.strings.report_songs_presented
import com.church.presenter.churchpresentermobile.strings.report_songs_summary
import com.church.presenter.churchpresentermobile.strings.report_top_books
import com.church.presenter.churchpresentermobile.strings.report_top_songs
import com.church.presenter.churchpresentermobile.strings.report_total_plays
import com.church.presenter.churchpresentermobile.strings.report_unique_songs
import com.church.presenter.churchpresentermobile.strings.report_unique_verses
import com.church.presenter.churchpresentermobile.strings.report_verses
import com.church.presenter.churchpresentermobile.strings.report_verses_summary
import com.church.presenter.churchpresentermobile.model.BookSummary
import com.church.presenter.churchpresentermobile.model.SongSummary
import com.church.presenter.churchpresentermobile.model.VerseSummary
import com.church.presenter.churchpresentermobile.ui.OverlineRow
import com.church.presenter.churchpresentermobile.ui.theme.AppColors
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.viewmodel.ReportData
import com.church.presenter.churchpresentermobile.viewmodel.ReportTab
import org.jetbrains.compose.resources.stringResource

/** How faint the tint behind a colored tile or bar is. */
private const val TINT_ALPHA = 0.12f

/** Between an author and a songbook, a translation and a date. */
private const val SEPARATOR = " · "

/** Songs are drawn in the accent, verses in the schedule's Bible blue — the same split the schedule uses. */
internal val AppColors.verseTint: Color get() = scheduleBibleFg

/** One number with its caption, tinted for what it counts. */
@Composable
internal fun StatTile(value: String, label: String, tint: Color, modifier: Modifier = Modifier, tag: String? = null) {
    val colors = LocalAppColors.current
    val shape = RoundedCornerShape(13.dp)
    Column(
        modifier = modifier
            .then(tag?.let { Modifier.testTag(it) } ?: Modifier)
            // One node — "36 Total plays" — for a screen reader and for a test alike.
            .semantics(mergeDescendants = true) {}
            .clip(shape)
            .background(tint.copy(alpha = TINT_ALPHA))
            .border(1.dp, tint.copy(alpha = TINT_ALPHA * 2), shape)
            .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing12),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06),
    ) {
        Text(value, color = tint, style = AppTheme.typography.displaySmall)
        Text(label, color = colors.muted, style = AppTheme.typography.caption)
    }
}

/** The totals for the open view. */
@Composable
internal fun ReportTiles(report: ReportData) {
    val colors = LocalAppColors.current
    when (report.filters.tab) {
        ReportTab.SONGS -> Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08)) {
            StatTile(
                value = report.songPlays.toString(),
                label = stringResource(Res.string.report_total_plays),
                tint = colors.accent,
                modifier = Modifier.weight(1f),
                tag = ReportTags.SONG_PLAYS,
            )
            StatTile(
                value = report.songs.size.toString(),
                label = stringResource(Res.string.report_unique_songs),
                tint = colors.accent,
                modifier = Modifier.weight(1f),
                tag = ReportTags.UNIQUE_SONGS,
            )
        }
        ReportTab.BIBLE -> Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08)) {
            StatTile(
                value = report.versePlays.toString(),
                label = stringResource(Res.string.report_total_plays),
                tint = colors.verseTint,
                modifier = Modifier.weight(1f),
                tag = ReportTags.VERSE_PLAYS,
            )
            StatTile(
                value = report.verses.size.toString(),
                label = stringResource(Res.string.report_unique_verses),
                tint = colors.verseTint,
                modifier = Modifier.weight(1f),
                tag = ReportTags.UNIQUE_VERSES,
            )
        }
        ReportTab.ACTIVITY -> Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08)) {
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08)) {
                StatTile(
                    value = report.songPlays.toString(),
                    label = stringResource(Res.string.report_songs_presented),
                    tint = colors.accent,
                    modifier = Modifier.weight(1f),
                    tag = ReportTags.SONG_PLAYS,
                )
                StatTile(
                    value = report.versePlays.toString(),
                    label = stringResource(Res.string.report_bible_verses),
                    tint = colors.verseTint,
                    modifier = Modifier.weight(1f),
                    tag = ReportTags.VERSE_PLAYS,
                )
            }
            StatTile(
                value = report.busiest?.let { "${it.label} · ${it.total}" } ?: "—",
                label = stringResource(Res.string.report_busiest_period),
                tint = colors.warning,
                modifier = Modifier.fillMaxWidth(),
                tag = ReportTags.BUSIEST,
            )
        }
    }
}

/** The phone's song list: rank, title, author · book, count, and when it was first and last used. */
@Composable
internal fun SongCards(songs: List<SongSummary>) {
    val colors = LocalAppColors.current
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10)) {
        OverlineRow(label = stringResource(Res.string.report_top_songs))
        songs.forEachIndexed { index, song ->
            val credit = song.credit
            Column(
                modifier = Modifier
                    .testTag(ReportTags.song(index + 1))
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(14.dp))
                    .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing12),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
                    verticalAlignment = Alignment.Top,
                ) {
                    RankNumber(index + 1)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing04),
                    ) {
                        Text(
                            text = credit.title,
                            color = colors.text,
                            style = AppTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val byline = listOf(credit.author, credit.songbook).filter { it.isNotBlank() }
                        Text(
                            text = byline.joinToString(SEPARATOR),
                            color = colors.muted,
                            style = AppTheme.typography.caption,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(song.count.toString(), color = colors.accent, style = AppTheme.typography.titleMedium)
                }
            }
        }
    }
}

/** The phone's verse list: rank, reference, translation and dates, count. */
@Composable
internal fun VerseRows(verses: List<VerseSummary>) {
    val colors = LocalAppColors.current
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08)) {
        OverlineRow(label = stringResource(Res.string.report_verses))
        verses.forEachIndexed { index, verse ->
            Row(
                modifier = Modifier
                    .testTag(ReportTags.verse(index + 1))
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(13.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(13.dp))
                    .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing12),
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RankNumber(index + 1)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing04),
                ) {
                    Text(
                        text = verse.credit.reference,
                        color = colors.text,
                        style = AppTheme.typography.bodyMediumSemiBold,
                    )
                    if (verse.credit.bibleName.isNotBlank()) {
                        Text(
                            text = verse.credit.bibleName,
                            color = colors.muted,
                            style = AppTheme.typography.caption,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Text(verse.count.toString(), color = colors.verseTint, style = AppTheme.typography.bodyLargeBold)
            }
        }
    }
}

@Composable
private fun RankNumber(rank: Int) {
    val colors = LocalAppColors.current
    Text(
        text = rank.toString(),
        color = colors.muted,
        style = AppTheme.typography.labelSmall,
        modifier = Modifier.width(18.dp),
    )
}

/** One row of a [RankedBars] list. */
internal data class RankedRow(val name: String, val count: Int, val tag: String)

/** One bar per row, as long as its share of the largest count. */
@Composable
internal fun RankedBars(title: String, rows: List<RankedRow>, tint: Color, subtitle: String? = null) {
    val colors = LocalAppColors.current
    val most = rows.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surface)
            .border(1.dp, colors.borderSubtle, RoundedCornerShape(14.dp))
            .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing16),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10),
    ) {
        OverlineRow(label = title)
        if (subtitle != null) Text(subtitle, color = colors.muted, style = AppTheme.typography.caption)
        rows.forEach { row ->
            Column(
                modifier = Modifier.testTag(row.tag),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06),
            ) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = row.name,
                        color = colors.text,
                        style = AppTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Text(row.count.toString(), color = tint, style = AppTheme.typography.labelMediumBold)
                }
                Box(
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
                        .background(colors.inputBg),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(row.count.toFloat() / most)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(tint),
                    )
                }
            }
        }
    }
}

/** The tablet's left pane on the Songs view. */
@Composable
internal fun SongRankings(report: ReportData) {
    RankedBars(
        title = stringResource(Res.string.report_top_songs),
        subtitle = stringResource(Res.string.report_songs_summary, report.songs.size, report.songPlays),
        rows = report.songs.take(TOP_RANKINGS).mapIndexed { index, song ->
            RankedRow(song.credit.title, song.count, ReportTags.rankedSong(index + 1))
        },
        tint = LocalAppColors.current.accent,
    )
}

/** The tablet's left pane on the Bible view. */
@Composable
internal fun BookRankings(report: ReportData) {
    RankedBars(
        title = stringResource(Res.string.report_top_books),
        subtitle = stringResource(Res.string.report_verses_summary, report.verses.size, report.versePlays),
        rows = report.books.map { RankedRow(it.bookName, it.count, ReportTags.book(it.bookName)) },
        tint = LocalAppColors.current.verseTint,
    )
}

/** The phone's book list on the Bible view. */
@Composable
internal fun BookBars(books: List<BookSummary>) {
    RankedBars(
        title = stringResource(Res.string.report_top_books),
        rows = books.map { RankedRow(it.bookName, it.count, ReportTags.book(it.bookName)) },
        tint = LocalAppColors.current.verseTint,
    )
}

/** How many songs the tablet's rankings pane lists; the table beside it has them all. */
private const val TOP_RANKINGS = 10
