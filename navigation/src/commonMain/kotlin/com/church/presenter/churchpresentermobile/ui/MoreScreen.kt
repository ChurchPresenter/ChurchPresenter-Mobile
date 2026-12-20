package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.chip.Tag
import com.church.presenter.churchpresentermobile.composables.model.TagIntent
import com.church.presenter.churchpresentermobile.composables.surface.HorizontalDivider
import com.church.presenter.churchpresentermobile.composables.surface.VerticalDivider
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_bar_chart_outlined
import com.church.presenter.churchpresentermobile.icons.ic_calendar_month_outlined
import com.church.presenter.churchpresentermobile.icons.ic_campaign_outlined
import com.church.presenter.churchpresentermobile.icons.ic_cast_outlined
import com.church.presenter.churchpresentermobile.icons.ic_chat_bubble_outline_outlined
import com.church.presenter.churchpresentermobile.icons.ic_draw_outlined
import com.church.presenter.churchpresentermobile.icons.ic_image_outlined
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_arrow_right
import com.church.presenter.churchpresentermobile.icons.ic_mail_outline_outlined
import com.church.presenter.churchpresentermobile.icons.ic_menu_book_outlined
import com.church.presenter.churchpresentermobile.icons.ic_public_outlined
import com.church.presenter.churchpresentermobile.icons.ic_star_outline_outlined
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.MoreDestination
import com.church.presenter.churchpresentermobile.openUrl
import com.church.presenter.churchpresentermobile.storeReviewUrl
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.announcements_title
import com.church.presenter.churchpresentermobile.strings.contact_us_title
import com.church.presenter.churchpresentermobile.strings.more_announcements_subtitle
import com.church.presenter.churchpresentermobile.strings.more_announcements_title
import com.church.presenter.churchpresentermobile.strings.more_calendar_subtitle
import com.church.presenter.churchpresentermobile.strings.more_calendar_title
import com.church.presenter.churchpresentermobile.strings.more_canvas_subtitle
import com.church.presenter.churchpresentermobile.strings.more_canvas_title
import com.church.presenter.churchpresentermobile.strings.more_contact_subtitle
import com.church.presenter.churchpresentermobile.strings.more_contact_title
import com.church.presenter.churchpresentermobile.strings.more_dictionary_subtitle
import com.church.presenter.churchpresentermobile.strings.more_dictionary_title
import com.church.presenter.churchpresentermobile.strings.more_new_badge
import com.church.presenter.churchpresentermobile.strings.more_pane_empty_body
import com.church.presenter.churchpresentermobile.strings.more_pane_empty_title
import com.church.presenter.churchpresentermobile.strings.more_photos_subtitle
import com.church.presenter.churchpresentermobile.strings.more_photos_title
import com.church.presenter.churchpresentermobile.strings.more_qa_subtitle
import com.church.presenter.churchpresentermobile.strings.more_qa_title
import com.church.presenter.churchpresentermobile.strings.more_rate_subtitle
import com.church.presenter.churchpresentermobile.strings.more_rate_title
import com.church.presenter.churchpresentermobile.strings.more_report_subtitle
import com.church.presenter.churchpresentermobile.strings.more_report_title
import com.church.presenter.churchpresentermobile.strings.more_screen_subtitle
import com.church.presenter.churchpresentermobile.strings.more_screen_title
import com.church.presenter.churchpresentermobile.strings.more_web_subtitle
import com.church.presenter.churchpresentermobile.strings.more_web_title
import com.church.presenter.churchpresentermobile.strings.strongs_dictionary_title
import com.church.presenter.churchpresentermobile.strings.tab_more
import com.church.presenter.churchpresentermobile.strings.tab_qa_admin
import com.church.presenter.churchpresentermobile.strings.web_title
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

private data class MoreEntry(
    /** The tool this tile opens; null for a tile that is an action instead. */
    val destination: MoreDestination?,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tag: String,
    /** A small tag after the title — `New` on a tool that has just arrived. */
    val badge: String? = null,
    /** Run instead of opening a destination — the store link, which leaves the app. */
    val action: (() -> Unit)? = null,
)

/**
 * Launcher grid/list for secondary destinations reached from the "More" tab.
 * Keeps the bottom bar at the Material-recommended 5 slots while leaving room
 * for future tools (Presentation Remote, Lower Thirds, …).
 *
 * Only what [mode] can serve is listed: photos, Q&A, the dictionary and the web
 * viewer all read from a desktop, and in standalone they opened a screen that
 * could never fill itself.
 *
 * The tiles flow into as many columns as the width allows, so the same launcher
 * is a single list on a phone and a grid in a tablet's left-hand pane.
 *
 * @param selected Drawn as the open tile. Only meaningful beside a detail pane —
 *   on a phone, opening a destination replaces this screen, so there is never a
 *   selected tile to see.
 * @param tablet Whether this is a tablet, in either orientation, which adds the
 *   tablet-only tools (the canvas) to the list.
 * @param newBadges The tools to tag "New" — see [NewBadges], which keeps each tag
 *   to a single session.
 * @param onBadgesShown Told which of [newBadges] were on screen, so they can be
 *   left off next session.
 * @param rateUrl The store page the "Rate the app" tile opens; null hides the
 *   tile. A parameter so tests, whose targets have no store, can show it.
 * @param onRate Opens [rateUrl]. A parameter so a test can see the tap.
 */
@Composable
fun MoreScreen(
    mode: AppMode,
    onSelect: (MoreDestination) -> Unit,
    modifier: Modifier = Modifier,
    selected: MoreDestination? = null,
    tablet: Boolean = false,
    newBadges: Set<MoreDestination> = NewFeatures,
    onBadgesShown: (Set<MoreDestination>) -> Unit = {},
    rateUrl: String? = storeReviewUrl,
    onRate: (String) -> Unit = ::openUrl,
    onUseAsScreen: (() -> Unit)? = LocalUseAsScreen.current,
) {
    val available = MoreDestination.forMode(mode, tablet)
    val badgeFor = rememberNewBadges(newBadges, available, onBadgesShown)
    val entries = listOf(
        MoreEntry(
            MoreDestination.CALENDAR,
            stringResource(Res.string.more_calendar_title),
            stringResource(Res.string.more_calendar_subtitle),
            vectorResource(IconsRes.drawable.ic_calendar_month_outlined),
            UiTags.moreRow(MoreDestination.CALENDAR),
            badge = badgeFor(MoreDestination.CALENDAR),
        ),
        MoreEntry(
            MoreDestination.CANVAS,
            stringResource(Res.string.more_canvas_title),
            stringResource(Res.string.more_canvas_subtitle),
            vectorResource(IconsRes.drawable.ic_draw_outlined),
            UiTags.moreRow(MoreDestination.CANVAS),
            badge = badgeFor(MoreDestination.CANVAS),
        ),
        MoreEntry(
            MoreDestination.PICTURES,
            stringResource(Res.string.more_photos_title),
            stringResource(Res.string.more_photos_subtitle),
            vectorResource(IconsRes.drawable.ic_image_outlined),
            UiTags.moreRow(MoreDestination.PICTURES),
        ),
        MoreEntry(
            MoreDestination.QA,
            stringResource(Res.string.more_qa_title),
            stringResource(Res.string.more_qa_subtitle),
            vectorResource(IconsRes.drawable.ic_chat_bubble_outline_outlined),
            UiTags.moreRow(MoreDestination.QA),
        ),
        MoreEntry(
            MoreDestination.DICTIONARY,
            stringResource(Res.string.more_dictionary_title),
            stringResource(Res.string.more_dictionary_subtitle),
            vectorResource(IconsRes.drawable.ic_menu_book_outlined),
            UiTags.moreRow(MoreDestination.DICTIONARY),
        ),
        // Same slot, two screens: the desktop's announcements, or this device's
        // own notices. The labels follow, so the subtitle does not promise
        // clocks and countdowns that only the remote screen has.
        MoreEntry(
            MoreDestination.ANNOUNCEMENTS,
            stringResource(Res.string.more_announcements_title),
            stringResource(Res.string.more_announcements_subtitle),
            vectorResource(IconsRes.drawable.ic_campaign_outlined),
            UiTags.moreRow(MoreDestination.ANNOUNCEMENTS),
        ),
        MoreEntry(
            MoreDestination.WEB,
            stringResource(Res.string.more_web_title),
            stringResource(Res.string.more_web_subtitle),
            vectorResource(IconsRes.drawable.ic_public_outlined),
            UiTags.moreRow(MoreDestination.WEB),
        ),
        // Standalone only: what this device itself has projected, for licence reporting.
        MoreEntry(
            MoreDestination.REPORT,
            stringResource(Res.string.more_report_title),
            stringResource(Res.string.more_report_subtitle),
            vectorResource(IconsRes.drawable.ic_bar_chart_outlined),
            UiTags.moreRow(MoreDestination.REPORT),
        ),
        MoreEntry(
            MoreDestination.CONTACT,
            stringResource(Res.string.more_contact_title),
            stringResource(Res.string.more_contact_subtitle),
            vectorResource(IconsRes.drawable.ic_mail_outline_outlined),
            UiTags.moreRow(MoreDestination.CONTACT),
        ),
    ).filter { it.destination in available } + listOfNotNull(screenEntry(onUseAsScreen), rateEntry(rateUrl, onRate))
    MoreGrid(entries = entries, selected = selected, onSelect = onSelect, modifier = modifier)
}

/**
 * "Use this phone as a screen": hands the whole device over to the receiver that
 * shows another phone's or a computer's output. Absent where the platform has none.
 */
/**
 * Set by the platform host that has a receiver to offer, so the app's own
 * signature need not carry a platform feature. Null: no tile.
 */
val LocalUseAsScreen = staticCompositionLocalOf<(() -> Unit)?> { null }

@Composable
private fun screenEntry(onOpen: (() -> Unit)?): MoreEntry? {
    if (onOpen == null) return null
    return MoreEntry(
        destination = null,
        title = stringResource(Res.string.more_screen_title),
        subtitle = stringResource(Res.string.more_screen_subtitle),
        icon = vectorResource(IconsRes.drawable.ic_cast_outlined),
        action = onOpen,
        tag = UiTags.MORE_SCREEN,
    )
}

/**
 * "Rate the app": opens the store's review page. Unlike the system prompt this
 * always works and is never rate-limited, so it is there for the operator who
 * wants to leave a rating whenever they like. Absent where there is no store.
 */
@Composable
private fun rateEntry(url: String?, onRate: (String) -> Unit): MoreEntry? {
    if (url == null) return null
    return MoreEntry(
        destination = null,
        title = stringResource(Res.string.more_rate_title),
        subtitle = stringResource(Res.string.more_rate_subtitle),
        icon = vectorResource(IconsRes.drawable.ic_star_outline_outlined),
        action = rateAction(url, onRate),
        tag = UiTags.MORE_RATE,
    )
}

private fun rateAction(url: String, onRate: (String) -> Unit): () -> Unit = { onRate(url) }

/** [entries] as tiles, as many to a row as fit. */
@Composable
private fun MoreGrid(
    entries: List<MoreEntry>,
    selected: MoreDestination?,
    onSelect: (MoreDestination) -> Unit,
    modifier: Modifier,
) {
    val colors = LocalAppColors.current
    // Laid out by hand rather than with LazyVerticalGrid: a lazy grid sizes each
    // tile to its own text, so one subtitle wrapping to a second line made its
    // tile taller than the rest of its row. Seven tiles need no laziness, and a
    // Row can size itself to its tallest child.
    BoxWithConstraints(modifier = modifier.fillMaxSize().background(colors.background)) {
        val columns = moreGridColumns(
            width = maxWidth,
            margin = AppTheme.spacing.spacing16,
            gap = AppTheme.spacing.spacing10,
            minTile = MoreTileMinWidth,
        )
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(AppTheme.spacing.spacing16),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10),
        ) {
            entries.chunked(columns).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10),
                ) {
                    row.forEach { entry ->
                        MoreRow(
                            entry = entry,
                            isSelected = entry.destination != null && entry.destination == selected,
                            onClick = { entry.action?.invoke() ?: entry.destination?.let(onSelect) },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                    // A short last row keeps its tiles the width of the others.
                    repeat(columns - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
            }
        }
    }
}

/**
 * The "New" label for each tool in [newBadges] the launcher lists, null for the
 * rest; the badged tools are reported to [onShown] once they are on screen.
 */
@Composable
private fun rememberNewBadges(
    newBadges: Set<MoreDestination>,
    available: List<MoreDestination>,
    onShown: (Set<MoreDestination>) -> Unit,
): (MoreDestination) -> String? {
    val label = stringResource(Res.string.more_new_badge)
    val badged = newBadges.filterTo(LinkedHashSet()) { it in available }
    LaunchedEffect(badged) { if (badged.isNotEmpty()) onShown(badged) }
    return { destination -> label.takeIf { destination in badged } }
}

@Composable
private fun MoreRow(entry: MoreEntry, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = LocalAppColors.current
    val shape = AppTheme.shapes.radius16
    Row(
        modifier = modifier
            .testTag(entry.tag)
            .fillMaxWidth()
            .clip(shape)
            .background(if (isSelected) colors.accentTint else colors.surface)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) colors.accent else colors.borderSubtle,
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing16),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing16),
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(AppTheme.shapes.radius12)
                .background(colors.accentTint),
            contentAlignment = Alignment.Center,
        ) {
            Icon(entry.icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
            ) {
                Text(
                    text = entry.title,
                    color = colors.text,
                    style = AppTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (entry.badge != null) {
                    Tag(text = entry.badge, intent = TagIntent.Success)
                }
            }
            // Two lines at most: the row is as tall as its tallest tile, so a
            // subtitle may wrap, but a third line would be a tile of mostly text.
            Text(
                text = entry.subtitle,
                color = colors.muted,
                style = AppTheme.typography.caption,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            vectorResource(IconsRes.drawable.ic_keyboard_arrow_right),
            contentDescription = null,
            tint = if (isSelected) colors.accent else colors.dim,
            modifier = Modifier.size(20.dp),
        )
    }
}

/**
 * The title a More destination shows in a header.
 *
 * One `when`, because two layouts need the same answer: the phone puts it in the
 * shell's top bar over the open tool, the tablet puts it over the tool's pane.
 * Two copies drifted the moment a destination was renamed for one of them.
 *
 * Two of these are not [MoreEntry]'s launcher label. The dictionary tile reads
 * "Dictionary" and its screen "Strong's Dictionary"; announcements is a
 * different screen per mode, and the header names the one actually open.
 */
@Composable
fun moreDestinationTitle(destination: MoreDestination?): String =
    when (destination) {
        MoreDestination.CALENDAR -> stringResource(Res.string.more_calendar_title)
        MoreDestination.CANVAS -> stringResource(Res.string.more_canvas_title)
        MoreDestination.PICTURES -> stringResource(Res.string.more_photos_title)
        MoreDestination.QA -> stringResource(Res.string.tab_qa_admin)
        MoreDestination.DICTIONARY -> stringResource(Res.string.strongs_dictionary_title)
        MoreDestination.ANNOUNCEMENTS -> stringResource(Res.string.announcements_title)
        MoreDestination.WEB -> stringResource(Res.string.web_title)
        MoreDestination.REPORT -> stringResource(Res.string.more_report_title)
        MoreDestination.CONTACT -> stringResource(Res.string.contact_us_title)
        null -> ""
    }

/**
 * The tablet's arrangement for the More tab: the launcher on the left, the tool
 * it opened filling what is left.
 *
 * On a phone opening a tool *replaces* the launcher, and the shell's top bar
 * grows a back arrow to undo that. Here both are on screen at once, so there is
 * no back arrow and no single title that could name both halves — which is why
 * each pane carries its own header.
 *
 * @param newBadges As [MoreScreen]'s, passed on to the launcher pane.
 * @param tool The open destination's screen. Built by the caller, because these
 *   are six unrelated screens with six unrelated sets of collaborators; this
 *   composable's job is where they go, not what they are.
 */
@Composable
fun MoreTwoPane(
    mode: AppMode,
    selected: MoreDestination?,
    onSelect: (MoreDestination) -> Unit,
    tool: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onMenu: (() -> Unit)? = null,
    onSettings: (() -> Unit)? = null,
    newBadges: Set<MoreDestination>,
    onBadgesShown: (Set<MoreDestination>) -> Unit = {},
) {
    val colors = LocalAppColors.current
    Row(modifier = modifier.fillMaxSize().background(colors.background)) {
        Column(modifier = Modifier.width(MoreTilePaneWidth).fillMaxHeight()) {
            ScreenHeader(
                title = stringResource(Res.string.tab_more),
                onMenu = onMenu,
                onSettings = onSettings,
            )
            Box(modifier = Modifier.weight(1f)) {
                // This split only exists in the two-pane layout, so the tablet-only tools belong in it.
                MoreScreen(
                    mode = mode,
                    onSelect = onSelect,
                    selected = selected,
                    tablet = true,
                    newBadges = newBadges,
                    onBadgesShown = onBadgesShown,
                )
            }
        }

        VerticalDivider(fullHeight = true)

        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            if (selected != null) {
                // No gear here: the launcher's header beside it already carries
                // one, and two gears on one screen open the same settings.
                ScreenHeader(title = moreDestinationTitle(selected))
                HorizontalDivider()
                Box(modifier = Modifier.weight(1f)) { tool() }
            } else {
                EmptyState(
                    title = stringResource(Res.string.more_pane_empty_title),
                    body = stringResource(Res.string.more_pane_empty_body),
                    modifier = Modifier.fillMaxWidth().weight(1f),
                )
            }
        }
    }
}

/**
 * How many tiles fit across [width]: as many [minTile]-wide tiles as fit between the
 * two [margin]s with a [gap] between each, never fewer than one.
 *
 * `internal` so a test can check the arithmetic without laying a screen out.
 */
internal fun moreGridColumns(width: Dp, margin: Dp, gap: Dp, minTile: Dp): Int =
    ((width - margin * 2 + gap) / (minTile + gap)).toInt().coerceAtLeast(1)
