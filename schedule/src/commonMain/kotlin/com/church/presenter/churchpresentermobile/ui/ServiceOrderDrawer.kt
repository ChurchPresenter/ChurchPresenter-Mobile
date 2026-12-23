package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.model.IconButtonSize
import com.church.presenter.churchpresentermobile.composables.model.IconButtonStyle
import com.church.presenter.churchpresentermobile.composables.surface.HorizontalDivider
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_campaign_outlined
import com.church.presenter.churchpresentermobile.icons.ic_close
import com.church.presenter.churchpresentermobile.icons.ic_delete_outlined
import com.church.presenter.churchpresentermobile.icons.ic_image_outlined
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_arrow_down
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_arrow_up
import com.church.presenter.churchpresentermobile.icons.ic_menu_book_outlined
import com.church.presenter.churchpresentermobile.icons.ic_music_note_outlined
import com.church.presenter.churchpresentermobile.icons.ic_play_circle_outline_outlined
import com.church.presenter.churchpresentermobile.model.LocalSetlistEntry
import com.church.presenter.churchpresentermobile.model.SetlistEntryType
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.action_clear
import com.church.presenter.churchpresentermobile.strings.announcements_title
import com.church.presenter.churchpresentermobile.strings.cd_close
import com.church.presenter.churchpresentermobile.strings.cd_delete
import com.church.presenter.churchpresentermobile.strings.more_photos_title
import com.church.presenter.churchpresentermobile.strings.schedule_drawer_empty
import com.church.presenter.churchpresentermobile.strings.schedule_drawer_item_count
import com.church.presenter.churchpresentermobile.strings.schedule_drawer_title
import com.church.presenter.churchpresentermobile.strings.service_order_missing
import com.church.presenter.churchpresentermobile.strings.service_order_move_down
import com.church.presenter.churchpresentermobile.strings.service_order_move_up
import com.church.presenter.churchpresentermobile.strings.tab_bible
import com.church.presenter.churchpresentermobile.strings.tab_media
import com.church.presenter.churchpresentermobile.strings.tab_songs
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * The standalone running order, in the same drawer remote uses for the
 * desktop's schedule.
 *
 * Same gesture, same place, same shape — the operator should not have to learn
 * a second idea of "what we're doing today" just because the phone is doing the
 * presenting. What differs is that this list is editable here: it is this
 * device's list, so removing and reordering belong to the drawer rather than to
 * a machine somewhere else.
 *
 * @param entries The running order, in order.
 * @param liveTitle The title of what is on the screens now, or null; its row is
 *   marked the way the remote drawer marks the desktop's active item.
 * @param isMissing Whether what an entry points at is no longer on this phone; its row says so.
 * @param onItemClick Opens the entry on the tab that owns it.
 */
@Composable
fun ServiceOrderDrawerContent(
    entries: List<LocalSetlistEntry>,
    liveTitle: String? = null,
    isMissing: (LocalSetlistEntry) -> Boolean = { false },
    onItemClick: (LocalSetlistEntry) -> Unit = {},
    onMove: (from: Int, to: Int) -> Unit = { _, _ -> },
    onRemove: (index: Int) -> Unit = {},
    onClear: () -> Unit = {},
    onClose: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current

    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(320.dp)
            .background(colors.background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(
                    start = AppTheme.spacing.spacing20,
                    end = AppTheme.spacing.spacing20,
                    top = AppTheme.spacing.spacing12,
                    bottom = AppTheme.spacing.spacing12,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.schedule_drawer_title),
                    style = AppTheme.typography.titleLarge,
                    color = colors.text,
                )
                Text(
                    text = stringResource(Res.string.schedule_drawer_item_count, entries.size),
                    style = AppTheme.typography.caption,
                    color = colors.muted,
                    modifier = Modifier.testTag(UiTags.DRAWER_COUNT),
                )
            }
            if (entries.isNotEmpty()) {
                StandardButton(
                    text = stringResource(Res.string.action_clear),
                    onClick = onClear,
                    modifier = Modifier.testTag(UiTags.DRAWER_CLEAR),
                    hierarchy = ButtonHierarchy.Tertiary,
                    intent = ButtonIntent.Neutral,
                )
            }
            IconButton(
                icon = vectorResource(IconsRes.drawable.ic_close),
                contentDescription = stringResource(Res.string.cd_close),
                onClick = onClose,
                modifier = Modifier.testTag(UiTags.DRAWER_CLOSE),
                style = IconButtonStyle.Tile,
                size = IconButtonSize.ExtraSmall,
            )
        }

        HorizontalDivider()

        if (entries.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(AppTheme.spacing.spacing32),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(Res.string.schedule_drawer_empty),
                    color = colors.muted,
                    style = AppTheme.typography.bodyMedium,
                    modifier = Modifier.testTag(UiTags.DRAWER_EMPTY),
                )
            }
            return@Column
        }

        val listState = rememberLazyListState()
        LazyColumn(
            state = listState,
            contentPadding = WindowInsets.navigationBars.asPaddingValues(),
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScrollbar(listState),
        ) {
            items(entries.size) { index ->
                ServiceOrderRow(
                    entry = entries[index],
                    index = index,
                    isFirst = index == 0,
                    isLast = index == entries.lastIndex,
                    isLive = entries[index].title == liveTitle,
                    missing = isMissing(entries[index]),
                    onClick = { onItemClick(entries[index]) },
                    onMoveUp = { onMove(index, index - 1) },
                    onMoveDown = { onMove(index, index + 1) },
                    onRemove = { onRemove(index) },
                )
            }
        }
    }
}

@Composable
private fun ServiceOrderRow(
    entry: LocalSetlistEntry,
    index: Int,
    isFirst: Boolean,
    isLast: Boolean,
    isLive: Boolean,
    missing: Boolean,
    onClick: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
) {
    val colors = LocalAppColors.current
    val style = styleFor(entry.type)
    val leftBorder = if (isLive) colors.accent else Color.Transparent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(UiTags.orderRow(index))
            .background(if (isLive) colors.accentTintStrong else colors.background)
            .drawBehind { drawRect(color = leftBorder, size = Size(3.dp.toPx(), size.height)) }
            .clickable(onClick = onClick)
            .padding(
                start = AppTheme.spacing.spacing20,
                end = AppTheme.spacing.spacing08,
                top = AppTheme.spacing.spacing12,
                bottom = AppTheme.spacing.spacing12,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(AppTheme.shapes.radius12)
                .background(style.bg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = style.icon,
                contentDescription = null,
                tint = style.fg,
                modifier = Modifier.size(18.dp),
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.title,
                style = AppTheme.typography.labelMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = colors.text,
            )
            Text(
                text = stringResource(if (missing) Res.string.service_order_missing else style.label),
                style = AppTheme.typography.caption,
                maxLines = 2,
                color = when {
                    missing -> colors.danger
                    isLive -> colors.accent
                    else -> colors.muted
                },
            )
        }

        // Reordering by arrows rather than drag: a running order is edited in a
        // hurry, often one-handed, and a mis-drop during a service costs more
        // than the extra tap.
        if (!isFirst) {
            IconButton(
                icon = vectorResource(IconsRes.drawable.ic_keyboard_arrow_up),
                contentDescription = stringResource(Res.string.service_order_move_up),
                onClick = onMoveUp,
                modifier = Modifier.testTag(UiTags.orderMoveUp(index)),
                style = IconButtonStyle.Tile,
                size = IconButtonSize.ExtraSmall,
            )
        }
        if (!isLast) {
            IconButton(
                icon = vectorResource(IconsRes.drawable.ic_keyboard_arrow_down),
                contentDescription = stringResource(Res.string.service_order_move_down),
                onClick = onMoveDown,
                modifier = Modifier.testTag(UiTags.orderMoveDown(index)),
                style = IconButtonStyle.Tile,
                size = IconButtonSize.ExtraSmall,
            )
        }
        IconButton(
            icon = vectorResource(IconsRes.drawable.ic_delete_outlined),
            contentDescription = stringResource(Res.string.cd_delete),
            onClick = onRemove,
            modifier = Modifier.testTag(UiTags.orderRemove(index)),
            style = IconButtonStyle.Tile,
            size = IconButtonSize.ExtraSmall,
        )
    }
}

/** The type tile and label, in the same colours the remote drawer gives each kind of item. */
private class EntryStyle(val icon: ImageVector, val fg: Color, val bg: Color, val label: StringResource)

@Composable
private fun styleFor(type: SetlistEntryType): EntryStyle {
    val colors = LocalAppColors.current
    return when (type) {
        SetlistEntryType.SONG ->
            EntryStyle(
                vectorResource(IconsRes.drawable.ic_music_note_outlined),
                colors.scheduleSongFg,
                colors.scheduleSongBg,
                Res.string.tab_songs,
            )
        SetlistEntryType.BIBLE -> EntryStyle(
            vectorResource(IconsRes.drawable.ic_menu_book_outlined),
            colors.scheduleBibleFg,
            colors.scheduleBibleBg,
            Res.string.tab_bible,
        )
        SetlistEntryType.ANNOUNCEMENT ->
            EntryStyle(
                vectorResource(IconsRes.drawable.ic_campaign_outlined),
                colors.accent,
                colors.accentTint,
                Res.string.announcements_title,
            )
        SetlistEntryType.VIDEO ->
            EntryStyle(
                vectorResource(IconsRes.drawable.ic_play_circle_outline_outlined),
                colors.accent,
                colors.accentTint,
                Res.string.tab_media,
            )
        SetlistEntryType.PHOTO ->
            EntryStyle(
                vectorResource(IconsRes.drawable.ic_image_outlined),
                colors.schedulePictureFg,
                colors.schedulePictureBg,
                Res.string.more_photos_title,
            )
    }
}
