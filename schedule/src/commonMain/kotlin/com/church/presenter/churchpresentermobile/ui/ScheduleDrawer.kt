package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.list.PullToRefresh
import com.church.presenter.churchpresentermobile.composables.model.IconButtonSize
import com.church.presenter.churchpresentermobile.composables.model.IconButtonStyle
import com.church.presenter.churchpresentermobile.composables.surface.HorizontalDivider
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_campaign_outlined
import com.church.presenter.churchpresentermobile.icons.ic_close
import com.church.presenter.churchpresentermobile.icons.ic_desktop_windows_outlined
import com.church.presenter.churchpresentermobile.icons.ic_image_outlined
import com.church.presenter.churchpresentermobile.icons.ic_menu_book_outlined
import com.church.presenter.churchpresentermobile.icons.ic_music_note_outlined
import com.church.presenter.churchpresentermobile.icons.ic_play_circle_outline_outlined
import com.church.presenter.churchpresentermobile.icons.ic_public_outlined
import com.church.presenter.churchpresentermobile.icons.ic_translate_outlined
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.ScheduleItem
import com.church.presenter.churchpresentermobile.network.ServerEventService
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.cd_close
import com.church.presenter.churchpresentermobile.strings.label_live
import com.church.presenter.churchpresentermobile.strings.schedule_drawer_empty
import com.church.presenter.churchpresentermobile.strings.schedule_drawer_error
import com.church.presenter.churchpresentermobile.strings.schedule_drawer_item_count
import com.church.presenter.churchpresentermobile.strings.schedule_drawer_title
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.viewmodel.ScheduleViewModel
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * Side-drawer content that displays the service schedule loaded from /api/schedule.
 * Restyled to the redesign: 320-wide drawer, header w/ subtitle + close, type-colored
 * icon tiles, active item marked with an accent left-border + "Live" marker.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleDrawerContent(
    appSettings: AppSettings,
    isDemoMode: Boolean = false,
    settingsSaveToken: Int,
    scheduleRefreshToken: Int = 0,
    onItemClick: (ScheduleItem) -> Unit = {},
    onClose: () -> Unit = {},
    providedViewModel: ScheduleViewModel? = null,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    val viewModel: ScheduleViewModel = providedViewModel
        ?: viewModel(key = isDemoMode.toString()) {
            ScheduleViewModel(appSettings, ServerEventService(appSettings), isDemoMode)
        }

    LaunchedEffect(settingsSaveToken) {
        if (settingsSaveToken > 0) viewModel.onSettingsSaved()
    }

    LaunchedEffect(scheduleRefreshToken) {
        if (scheduleRefreshToken > 0) viewModel.loadSchedule()
    }

    val allItems by viewModel.items.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()

    val visibleItems = remember(allItems) {
        allItems.filter { item ->
            val type = item.type?.lowercase() ?: return@filter false
            // Show every schedule item except the ones the mobile app can't drive:
            // lower-thirds and canvas/scene items.
            !type.contains("lower") && !type.contains("scene") && !type.contains("canvas")
        }
    }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(320.dp)
            .background(colors.background),
    ) {
        // ── Drawer header ─────────────────────────────────────────────────
        ScheduleDrawerHeader(itemCount = visibleItems.size, onClose = onClose)

        HorizontalDivider()

        // ── Error banner ──────────────────────────────────────────────────
        val currentError = error
        if (currentError != null) {
            Text(
                text = stringResource(Res.string.schedule_drawer_error, currentError),
                color = colors.danger,
                style = AppTheme.typography.caption,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(UiTags.DRAWER_ERROR)
                    .padding(horizontal = AppTheme.spacing.spacing20, vertical = AppTheme.spacing.spacing08),
            )
        }

        // ── Body ──────────────────────────────────────────────────────────
        PullToRefresh(
            refreshing = isLoading,
            onRefresh = { viewModel.loadSchedule() },
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            ScheduleDrawerBody(visibleItems = visibleItems, isLoading = isLoading, onItemClick = onItemClick)
        }
    }
}

@Composable
private fun ScheduleDrawerHeader(itemCount: Int, onClose: () -> Unit) {
    val colors = LocalAppColors.current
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
                text = stringResource(Res.string.schedule_drawer_item_count, itemCount),
                style = AppTheme.typography.caption,
                color = colors.muted,
                modifier = Modifier.testTag(UiTags.DRAWER_COUNT),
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
}

@Composable
private fun ScheduleDrawerBody(
    visibleItems: List<ScheduleItem>,
    isLoading: Boolean,
    onItemClick: (ScheduleItem) -> Unit,
) {
    val colors = LocalAppColors.current
    when {
        visibleItems.isNotEmpty() -> {
            val listState = rememberLazyListState()
            LazyColumn(
                state = listState,
                // Pad the bottom so the last item clears the system navigation bar.
                contentPadding = WindowInsets.navigationBars.asPaddingValues(),
                modifier = Modifier.fillMaxSize().verticalScrollbar(listState),
            ) {
                itemsIndexed(visibleItems) { index, item ->
                    ScheduleItemRow(
                        item = item,
                        index = index,
                        onClick = { onItemClick(item) },
                    )
                }
            }
        }
        !isLoading -> {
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
        }
    }
}

private data class ScheduleTypeStyle(val icon: ImageVector, val fg: Color, val bg: Color)

@Composable
private fun scheduleTypeStyleFor(type: String?): ScheduleTypeStyle {
    val colors = LocalAppColors.current
    val t = type?.lowercase() ?: ""
    return when {
        t.contains("song") -> ScheduleTypeStyle(
            vectorResource(IconsRes.drawable.ic_music_note_outlined),
            colors.scheduleSongFg,
            colors.scheduleSongBg,
        )
        t.contains("bible") ->
            ScheduleTypeStyle(
                vectorResource(IconsRes.drawable.ic_menu_book_outlined),
                colors.scheduleBibleFg,
                colors.scheduleBibleBg,
            )
        t.contains("picture") || t.contains("image") ->
            ScheduleTypeStyle(
                vectorResource(IconsRes.drawable.ic_image_outlined),
                colors.schedulePictureFg,
                colors.schedulePictureBg,
            )
        t.contains("dictionary") -> ScheduleTypeStyle(
            vectorResource(IconsRes.drawable.ic_translate_outlined),
            colors.accent,
            colors.accentTint,
        )
        t.contains("announcement") -> ScheduleTypeStyle(
            vectorResource(IconsRes.drawable.ic_campaign_outlined),
            colors.accent,
            colors.accentTint,
        )
        t.contains("website") || t.contains("web") ->
            ScheduleTypeStyle(vectorResource(IconsRes.drawable.ic_public_outlined), colors.accent, colors.accentTint)
        t.contains("media") -> ScheduleTypeStyle(
            vectorResource(IconsRes.drawable.ic_play_circle_outline_outlined),
            colors.accent,
            colors.accentTint,
        )
        else -> ScheduleTypeStyle(
            vectorResource(IconsRes.drawable.ic_desktop_windows_outlined),
            colors.muted,
            colors.inputBg,
        )
    }
}

@Composable
private fun ScheduleItemRow(item: ScheduleItem, index: Int, onClick: () -> Unit = {}) {
    val colors = LocalAppColors.current
    val style = scheduleTypeStyleFor(item.type)
    val leftBorder = if (item.active) colors.accent else Color.Transparent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(UiTags.scheduleRow(index))
            .background(if (item.active) colors.accentTintStrong else colors.background)
            .drawBehind {
                drawRect(color = leftBorder, size = Size(3.dp.toPx(), size.height))
            }
            .clickable(onClick = onClick)
            .padding(horizontal = AppTheme.spacing.spacing20, vertical = AppTheme.spacing.spacing12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
    ) {
        // Type icon tile
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(AppTheme.shapes.radius12)
                .background(style.bg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = style.icon, contentDescription = null, tint = style.fg, modifier = Modifier.size(18.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.displayTitle,
                style = AppTheme.typography.labelMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = colors.text,
            )
            val subtitle = item.details?.takeIf { it.isNotBlank() }
                ?: item.type?.lowercase()?.replaceFirstChar { it.uppercaseChar() }
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(AppTheme.spacing.spacing02))
                Text(
                    text = subtitle,
                    style = AppTheme.typography.caption,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (item.active) colors.secondary else colors.muted,
                )
            }
        }

        // Active "Live" marker
        if (item.active) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06),
                modifier = Modifier.testTag(UiTags.scheduleRowLive(index)),
            ) {
                Box(modifier = Modifier.size(6.dp).clip(AppTheme.shapes.full).background(colors.accent))
                Text(
                    stringResource(Res.string.label_live),
                    color = colors.accent,
                    style = AppTheme.typography.labelSmall,
                )
            }
        }
    }
}
