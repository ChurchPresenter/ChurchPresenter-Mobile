package com.church.presenter.churchpresentermobile.ui.bibles

import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.composables.surface.HorizontalDivider
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_check
import com.church.presenter.churchpresentermobile.icons.ic_download
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_arrow_down
import com.church.presenter.churchpresentermobile.icons.ic_menu_book_outlined
import org.jetbrains.compose.resources.vectorResource
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.strings.bibles_cd_choose_translation
import com.church.presenter.churchpresentermobile.strings.bibles_empty_body
import com.church.presenter.churchpresentermobile.strings.bibles_empty_title
import com.church.presenter.churchpresentermobile.strings.bibles_get
import com.church.presenter.churchpresentermobile.strings.bibles_get_more
import com.church.presenter.churchpresentermobile.strings.bibles_manage
import com.church.presenter.churchpresentermobile.strings.bibles_on_this_device
import com.church.presenter.churchpresentermobile.strings.bibles_selector_desktop
import com.church.presenter.churchpresentermobile.strings.bibles_selector_desktop_detail
import com.church.presenter.churchpresentermobile.strings.bibles_selector_installed
import com.church.presenter.churchpresentermobile.strings.bibles_sheet_title
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.model.InstalledBible
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.ui.verticalScrollWithScrollbar
import org.jetbrains.compose.resources.stringResource

/**
 * The translation selector above the books list — design 1a / 1g.
 *
 * Shows the translation being read and how many are on the device; tapping it opens the list of
 * them (a sheet on a phone, a popover on a tablet). With nothing installed — a phone reading its
 * desktop's Bible in remote mode — it says so, and still opens, since "Get Bibles" is inside.
 *
 * @param open True while the sheet or popover is up, which is when the design draws the outline.
 */
@Composable
internal fun TranslationSelector(
    active: InstalledBible?,
    installedCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    open: Boolean = false,
) {
    val colors = LocalAppColors.current
    val shape = RoundedCornerShape(12.dp)
    val description = stringResource(Res.string.bibles_cd_choose_translation)
    Row(
        modifier = modifier
            .testTag(BiblesTags.SELECTOR)
            .fillMaxWidth()
            .height(44.dp)
            .clip(shape)
            .background(colors.cardFill)
            .border(1.dp, if (open) colors.accent else colors.cardEdge, shape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = description }
            .padding(horizontal = AppTheme.spacing.spacing12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10),
    ) {
        Icon(
            vectorResource(IconsRes.drawable.ic_menu_book_outlined),
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier.size(18.dp),
        )
        Column(Modifier.weight(1f)) {
            Text(
                text = active?.title ?: stringResource(Res.string.bibles_selector_desktop),
                color = colors.text,
                style = AppTheme.typography.bodyMediumBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (active != null) {
                    stringResource(
                        Res.string.bibles_selector_installed,
                        active.abbreviation.ifBlank { active.coverage },
                        installedCount,
                    )
                } else {
                    stringResource(Res.string.bibles_selector_desktop_detail)
                },
                color = colors.selectorSubtle,
                style = AppTheme.typography.caption,
                maxLines = 1,
                modifier = Modifier.padding(top = AppTheme.spacing.spacing04),
            )
        }
        Icon(
            vectorResource(IconsRes.drawable.ic_keyboard_arrow_down),
            contentDescription = null,
            tint = colors.selectorSubtle,
            modifier = Modifier.size(16.dp),
        )
    }
}

/**
 * The installed translations and the way to get more — design 1b as a sheet on a phone.
 *
 * @param onManage Null hides "Manage" — on the web, where nothing can be installed or removed.
 * @param onGetMore Null hides "Get more Bibles" for the same reason.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TranslationSheet(
    installed: List<InstalledBible>,
    activeId: String,
    onChoose: (String) -> Unit,
    onManage: (() -> Unit)?,
    onGetMore: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val colors = LocalAppColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.sheetBackground,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        TranslationList(
            installed = installed,
            activeId = activeId,
            onChoose = onChoose,
            onManage = onManage,
            onGetMore = onGetMore,
            showHeader = true,
            modifier = Modifier.padding(
                start = AppTheme.spacing.spacing16,
                end = AppTheme.spacing.spacing16,
                bottom = AppTheme.spacing.spacing28,
            ).navigationBarsPadding(),
        )
    }
}

/**
 * The same list as [TranslationSheet], floating under the selector — design 1g, on a tablet.
 * 360 wide, anchored below the selector at the top of the books pane.
 */
@Composable
internal fun TranslationPopover(
    installed: List<InstalledBible>,
    activeId: String,
    onChoose: (String) -> Unit,
    onManage: (() -> Unit)?,
    onGetMore: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val colors = LocalAppColors.current
    Popup(
        alignment = Alignment.TopStart,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        Box(
            modifier = Modifier
                .padding(top = POPOVER_TOP)
                .width(360.dp)
                .shadow(24.dp, RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .background(colors.sheetBackground)
                .border(1.dp, colors.cardEdge, RoundedCornerShape(16.dp))
                .padding(AppTheme.spacing.spacing16),
        ) {
            TranslationList(
                installed = installed,
                activeId = activeId,
                onChoose = onChoose,
                onManage = onManage,
                onGetMore = onGetMore,
                showHeader = false,
                compact = true,
            )
        }
    }
}

/** Just below the 44-tall selector the popover is anchored to, with design 1g's 6 gap. */
private val POPOVER_TOP = 50.dp

/**
 * The sheet's and the popover's content. `internal` rather than private so a UI test can compose
 * it without the modal sheet around it, which is a window of its own.
 */
@Composable
internal fun TranslationList(
    installed: List<InstalledBible>,
    activeId: String,
    onChoose: (String) -> Unit,
    onManage: (() -> Unit)?,
    onGetMore: (() -> Unit)?,
    showHeader: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val colors = LocalAppColors.current
    Column(modifier.testTag(BiblesTags.SHEET)) {
        if (showHeader) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(
                    start = AppTheme.spacing.spacing04,
                    end = AppTheme.spacing.spacing04,
                    bottom = AppTheme.spacing.spacing12,
                ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(Res.string.bibles_sheet_title),
                    color = colors.text,
                    style = AppTheme.typography.titleSmall,
                )
                if (onManage != null) {
                    StandardButton(
                        text = stringResource(Res.string.bibles_manage),
                        onClick = onManage,
                        modifier = Modifier.testTag(BiblesTags.MANAGE),
                        hierarchy = ButtonHierarchy.Tertiary,
                        intent = ButtonIntent.Neutral,
                    )
                }
            }
        }
        if (installed.isNotEmpty()) {
            Overline(
                stringResource(Res.string.bibles_on_this_device),
                color = colors.selectorSubtle,
                modifier = Modifier.padding(
                    start = AppTheme.spacing.spacing04,
                    end = AppTheme.spacing.spacing04,
                    top = if (compact) AppTheme.spacing.spacing02 else AppTheme.spacing.spacing04,
                    bottom = if (compact) AppTheme.spacing.spacing10 else AppTheme.spacing.spacing08,
                ),
            )
            Column(
                modifier = Modifier.weight(1f, fill = false).verticalScrollWithScrollbar(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(
                    if (compact) AppTheme.spacing.spacing04 else AppTheme.spacing.spacing08,
                ),
            ) {
                installed.forEach { bible ->
                    TranslationRow(bible, bible.id == activeId, compact) { onChoose(bible.id) }
                }
            }
            HorizontalDivider(
                Modifier.padding(vertical = if (compact) AppTheme.spacing.spacing12 else AppTheme.spacing.spacing16),
            )
        }
        if (onGetMore != null) {
            StandardButton(
                text = stringResource(Res.string.bibles_get_more),
                onClick = onGetMore,
                modifier = Modifier.fillMaxWidth().testTag(BiblesTags.GET_MORE),
                icon = vectorResource(IconsRes.drawable.ic_download),
            )
        }
    }
}

@Composable
private fun TranslationRow(bible: InstalledBible, chosen: Boolean, compact: Boolean, onClick: () -> Unit) {
    val colors = LocalAppColors.current
    val shape = RoundedCornerShape(if (compact) 12.dp else 13.dp)
    val fill = when {
        chosen -> colors.chosenFill
        compact -> androidx.compose.ui.graphics.Color.Transparent
        else -> colors.cardFill
    }
    val edge = when {
        compact -> androidx.compose.ui.graphics.Color.Transparent
        chosen -> colors.chosenEdge
        else -> colors.cardEdge
    }
    // The tablet popover drops the language: it is narrower, and the book list beside it says it.
    val detail = if (compact) {
        listOf(bible.abbreviation, bible.coverage)
    } else {
        listOf(bible.abbreviation, bible.languageName, bible.coverage)
    }.filter { it.isNotBlank() }.joinToString(" · ")
    Row(
        modifier = Modifier
            .testTag(BiblesTags.translation(bible.id))
            .semantics { selected = chosen }
            .fillMaxWidth()
            .clip(shape)
            .background(fill)
            .border(1.dp, edge, shape)
            .clickable(onClick = onClick)
            .padding(
                horizontal = if (compact) AppTheme.spacing.spacing12 else AppTheme.spacing.spacing16,
                vertical = if (compact) AppTheme.spacing.spacing12 else AppTheme.spacing.spacing12,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
    ) {
        Icon(
            vectorResource(IconsRes.drawable.ic_menu_book_outlined),
            contentDescription = null,
            tint = if (chosen) colors.accent else colors.muted,
            modifier = Modifier.size(18.dp),
        )
        Column(Modifier.weight(1f)) {
            Text(
                bible.title,
                color = colors.text,
                style = AppTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (detail.isNotEmpty()) {
                Text(
                    detail,
                    color = colors.selectorSubtle,
                    style = AppTheme.typography.caption,
                    maxLines = 1,
                    modifier = Modifier.padding(top = AppTheme.spacing.spacing06),
                )
            }
        }
        if (chosen) Icon(
            vectorResource(IconsRes.drawable.ic_check),
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier.size(16.dp),
        )
    }
}

/**
 * Nothing to read, and a way to fix it — design 1c / 1h.
 *
 * @param onGetBibles Null on the web, where the app cannot download; [fallbackAction] is offered
 *   instead (copying a Bible from the desktop, as the tab offered before).
 */
@Composable
internal fun NoBibleInstalled(
    onGetBibles: (() -> Unit)?,
    modifier: Modifier = Modifier,
    fallbackAction: (@Composable () -> Unit)? = null,
) {
    val colors = LocalAppColors.current
    Column(
        modifier = modifier.testTag(BiblesTags.EMPTY).fillMaxSize().background(colors.background).padding(
            horizontal = AppTheme.spacing.spacing32,
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(colors.chosenFill)
                .border(1.dp, colors.chosenEdge, RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                vectorResource(IconsRes.drawable.ic_menu_book_outlined),
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(40.dp),
            )
        }
        Spacer(Modifier.height(AppTheme.spacing.spacing24))
        Text(
            stringResource(Res.string.bibles_empty_title),
            color = colors.text,
            style = AppTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(Res.string.bibles_empty_body),
            color = colors.secondary,
            style = AppTheme.typography.labelLargeRegular,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = AppTheme.spacing.spacing10).widthIn360(),
        )
        Spacer(Modifier.height(AppTheme.spacing.spacing28))
        if (onGetBibles != null) {
            StandardButton(
                text = stringResource(Res.string.bibles_get),
                onClick = onGetBibles,
                modifier = Modifier.fillMaxWidth().widthIn360().testTag(BiblesTags.EMPTY_GET),
                icon = vectorResource(IconsRes.drawable.ic_download),
            )
        } else {
            fallbackAction?.invoke()
        }
    }
}

/** The empty state's text and button stop at the width the tablet design gives them (1h). */
private fun Modifier.widthIn360(): Modifier = this.widthIn(max = EMPTY_MAX_WIDTH)

private val EMPTY_MAX_WIDTH = 306.dp
