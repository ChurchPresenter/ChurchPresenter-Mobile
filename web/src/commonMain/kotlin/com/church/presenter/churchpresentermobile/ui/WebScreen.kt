package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.feedback.ToastHostState
import com.church.presenter.churchpresentermobile.composables.field.FieldIconButton
import com.church.presenter.churchpresentermobile.composables.field.TextField
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.model.IconButtonSize
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_close
import com.church.presenter.churchpresentermobile.icons.ic_desktop_windows_outlined
import com.church.presenter.churchpresentermobile.icons.ic_lock_outlined
import com.church.presenter.churchpresentermobile.icons.ic_playlist_add
import com.church.presenter.churchpresentermobile.icons.ic_public_outlined
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.domainOf
import com.church.presenter.churchpresentermobile.network.WsSender
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.action_clear
import com.church.presenter.churchpresentermobile.strings.action_go_live
import com.church.presenter.churchpresentermobile.strings.cd_delete
import com.church.presenter.churchpresentermobile.strings.label_add_to_schedule
import com.church.presenter.churchpresentermobile.strings.label_live
import com.church.presenter.churchpresentermobile.strings.overline_on_screen_preview
import com.church.presenter.churchpresentermobile.strings.web_add_bookmark
import com.church.presenter.churchpresentermobile.strings.web_bookmarks_label
import com.church.presenter.churchpresentermobile.strings.web_no_bookmarks
import com.church.presenter.churchpresentermobile.strings.web_url_placeholder
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.viewmodel.Bookmark
import com.church.presenter.churchpresentermobile.viewmodel.WebViewModel
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

// The preview card is drawn as a little browser window: the three title-bar
// dots (the theme's window colors), then placeholder lines of text at these
// fractions of the width.
private const val FAUX_LINE_SHORT = 0.60f
private const val FAUX_LINE_LONG = 0.85f
private const val FAUX_LINE_MEDIUM = 0.72f

/**
 * Drives the desktop's Web tab — enter a URL, project it live, and keep a list
 * of reusable bookmarks. Matches design screen 15 (Remote: Web).
 *
 * @param pendingUrl The address to open with, from a web page tapped in the schedule.
 * @param onPendingUrlTaken The address was taken, so the caller can forget it.
 */
@Composable
fun WebScreen(
    appSettings: AppSettings,
    eventService: WsSender,
    modifier: Modifier = Modifier,
    pendingUrl: String? = null,
    onPendingUrlTaken: () -> Unit = {},
) {
    val viewModel: WebViewModel = viewModel(key = "web") { WebViewModel(appSettings, eventService) }
    val colors = LocalAppColors.current
    val url by viewModel.url.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()
    val liveUrl by viewModel.liveUrl.collectAsState()
    val message by viewModel.message.collectAsState()
    val toastState = remember { ToastHostState() }

    LaunchedEffect(pendingUrl) {
        pendingUrl?.let {
            viewModel.setUrl(it)
            onPendingUrlTaken()
        }
    }
    LaunchedEffect(message) {
        message?.let {
            toastState.show(it)
            viewModel.clearMessage()
        }
    }

    Box(modifier = modifier.fillMaxSize().background(colors.background)) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing16),
        ) {
            // ── URL bar ───────────────────────────────────────────────────
            TextField(
                value = url,
                onValueChange = viewModel::setUrl,
                modifier = Modifier.testTag(UiTags.WEB_URL),
                placeholder = stringResource(Res.string.web_url_placeholder),
                leadingIcon = vectorResource(IconsRes.drawable.ic_lock_outlined),
                trailing = if (url.isNotEmpty()) ({ ClearUrlButton { viewModel.setUrl("") } }) else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { viewModel.projectPage() }),
            )

            Spacer(Modifier.height(AppTheme.spacing.spacing20))
            // ── On-screen preview ─────────────────────────────────────────
            Overline(stringResource(Res.string.overline_on_screen_preview))
            PreviewCard(url)

            Spacer(Modifier.height(AppTheme.spacing.spacing16))
            // ── Actions (Clear + Project page — matches design) ───────────
            WebActions(
                onClear = { viewModel.clearScreen() },
                onGoLive = { viewModel.projectPage() },
                onAddToSchedule = { viewModel.addToSchedule() },
            )

            Spacer(Modifier.height(AppTheme.spacing.spacing24))
            Bookmarks(
                bookmarks = bookmarks,
                liveUrl = liveUrl,
                onAdd = { viewModel.addBookmark() },
                onOpen = viewModel::loadBookmark,
                onDelete = viewModel::deleteBookmark,
            )
            Spacer(Modifier.height(AppTheme.spacing.spacing24))
        }

        BottomToastHost(toastState)
    }
}

/** Empties the address bar. What is on the desktop's screen stays there. */
@Composable
private fun ClearUrlButton(onClick: () -> Unit) {
    FieldIconButton(
        icon = vectorResource(IconsRes.drawable.ic_close),
        contentDescription = stringResource(Res.string.action_clear),
        onClick = onClick,
    )
}

/** The saved pages, and the button that saves the address in the bar. */
@Composable
private fun Bookmarks(
    bookmarks: List<Bookmark>,
    liveUrl: String?,
    onAdd: () -> Unit,
    onOpen: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    val colors = LocalAppColors.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(Res.string.web_bookmarks_label),
            color = colors.muted,
            style = AppTheme.typography.overlineSpacing04,
            modifier = Modifier.weight(1f),
        )
        StandardButton(
            text = stringResource(Res.string.web_add_bookmark),
            onClick = onAdd,
            modifier = Modifier.testTag(UiTags.WEB_ADD_BOOKMARK),
            hierarchy = ButtonHierarchy.Tertiary,
        )
    }
    Spacer(Modifier.height(AppTheme.spacing.spacing10))
    if (bookmarks.isEmpty()) {
        Text(
            stringResource(Res.string.web_no_bookmarks),
            color = colors.muted,
            style = AppTheme.typography.caption,
            modifier = Modifier.testTag(UiTags.WEB_NO_BOOKMARKS),
        )
    } else {
        bookmarks.forEach { bm ->
            BookmarkRow(
                bookmark = bm,
                isLive = liveUrl.equals(bm.url, ignoreCase = true),
                onClick = { onOpen(bm.id) },
                onDelete = { onDelete(bm.id) },
            )
            Spacer(Modifier.height(AppTheme.spacing.spacing08))
        }
    }
}

/** Clear, Go live, and the quieter "add to the running order". */
@Composable
private fun WebActions(onClear: () -> Unit, onGoLive: () -> Unit, onAddToSchedule: () -> Unit) {
    // ── Actions (Clear + Project page — matches design) ───────────
    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10)) {
        StandardButton(
            text = stringResource(Res.string.action_clear),
            onClick = onClear,
            modifier = Modifier.weight(1f).testTag(UiTags.WEB_CLEAR),
            hierarchy = ButtonHierarchy.Secondary,
            intent = ButtonIntent.Neutral,
        )
        StandardButton(
            text = stringResource(Res.string.action_go_live),
            onClick = onGoLive,
            modifier = Modifier.weight(2f).testTag(UiTags.WEB_GO_LIVE),
            icon = vectorResource(IconsRes.drawable.ic_desktop_windows_outlined),
        )
    }
    Spacer(Modifier.height(AppTheme.spacing.spacing12))
    // Secondary: add to schedule (queue without going live)
    StandardButton(
        text = stringResource(Res.string.label_add_to_schedule),
        onClick = onAddToSchedule,
        modifier = Modifier.testTag(UiTags.WEB_ADD_TO_SCHEDULE),
        hierarchy = ButtonHierarchy.Secondary,
        intent = ButtonIntent.Warning,
        icon = vectorResource(IconsRes.drawable.ic_playlist_add),
        fullWidth = true,
    )
}

@Composable
private fun Overline(label: String) {
    val colors = LocalAppColors.current
    Text(
        label.uppercase(),
        color = colors.muted,
        style = AppTheme.typography.overlineSpacing04,
    )
    Spacer(Modifier.height(AppTheme.spacing.spacing08))
}

@Composable
private fun PreviewCard(url: String) {
    val colors = LocalAppColors.current
    val urlPlaceholder = stringResource(Res.string.web_url_placeholder)
    val domain = domainOf(url).ifBlank { urlPlaceholder }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(SCREEN_ASPECT_RATIO)
            .clip(AppTheme.shapes.radius12)
            .background(colors.surface)
            .border(1.dp, colors.border, AppTheme.shapes.radius12),
    ) {
        // Browser chrome: three window dots
        Row(
            modifier = Modifier.fillMaxWidth().height(
                24.dp,
            ).background(colors.inputBg).padding(horizontal = AppTheme.spacing.spacing10),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06),
        ) {
            Dot(colors.windowClose)
            Dot(colors.windowMinimise)
            Dot(colors.windowZoom)
        }
        Column(Modifier.padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing16)) {
            Text(
                domain,
                color = colors.text,
                style = AppTheme.typography.bodyMediumBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(AppTheme.spacing.spacing10))
            FauxLine(FAUX_LINE_SHORT)
            Spacer(Modifier.height(AppTheme.spacing.spacing08))
            FauxLine(FAUX_LINE_LONG)
            Spacer(Modifier.height(AppTheme.spacing.spacing08))
            FauxLine(FAUX_LINE_MEDIUM)
        }
    }
}

@Composable
private fun Dot(color: Color) {
    Box(Modifier.size(6.dp).clip(AppTheme.shapes.radius04).background(color))
}

@Composable
private fun FauxLine(fraction: Float) {
    val colors = LocalAppColors.current
    Box(
        Modifier.fillMaxWidth(fraction).height(4.dp).clip(AppTheme.shapes.radius04)
            .background(colors.border),
    )
}

@Composable
private fun BookmarkRow(bookmark: Bookmark, isLive: Boolean, onClick: () -> Unit, onDelete: () -> Unit) {
    val colors = LocalAppColors.current
    val shape = AppTheme.shapes.radius12
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(UiTags.bookmark(bookmark.id))
            .clip(shape)
            .background(if (isLive) colors.accentTint else colors.surface)
            .border(1.dp, if (isLive) colors.accent else colors.borderSubtle, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = AppTheme.spacing.spacing12, vertical = AppTheme.spacing.spacing12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
    ) {
        Box(
            modifier = Modifier.size(34.dp).clip(AppTheme.shapes.radius08).background(colors.accentTint),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                vectorResource(IconsRes.drawable.ic_public_outlined),
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(17.dp),
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                bookmark.title,
                color = colors.text,
                style = AppTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(AppTheme.spacing.spacing04))
            Text(
                domainOf(bookmark.url).ifBlank { bookmark.url },
                color = colors.muted,
                style = AppTheme.typography.caption,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (isLive) {
            Row(
                modifier = Modifier.testTag(UiTags.bookmarkLive(bookmark.id)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06),
            ) {
                Box(Modifier.size(6.dp).clip(AppTheme.shapes.radius04).background(colors.accent))
                Text(
                    stringResource(Res.string.label_live),
                    color = colors.accent,
                    style = AppTheme.typography.labelSmall,
                )
            }
        } else {
            IconButton(
                icon = vectorResource(IconsRes.drawable.ic_close),
                contentDescription = stringResource(Res.string.cd_delete),
                onClick = onDelete,
                modifier = Modifier.testTag(UiTags.bookmarkDelete(bookmark.id)),
                size = IconButtonSize.ExtraSmall,
            )
        }
    }
}
