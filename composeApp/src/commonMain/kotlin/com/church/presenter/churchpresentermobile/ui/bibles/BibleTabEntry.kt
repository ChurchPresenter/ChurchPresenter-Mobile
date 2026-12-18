package com.church.presenter.churchpresentermobile.ui.bibles

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.church.presenter.churchpresentermobile.SyncRequestHandler
import com.church.presenter.churchpresentermobile.TabNavigationHandler
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_cloud_download
import com.church.presenter.churchpresentermobile.library.LocalBibleRepository
import com.church.presenter.churchpresentermobile.model.AppTab
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.empty_action_get_bible
import com.church.presenter.churchpresentermobile.ui.library.SyncSection
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.viewmodel.BibleChoiceViewModel
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * The web build's way to a first Bible, which cannot download one: copy it from the desktop.
 * The Library tab owns that sheet, so ask it to open on the Bible half.
 */
@Composable
internal fun CopyFromDesktopButton() {
    StandardButton(
        text = stringResource(Res.string.empty_action_get_bible),
        onClick = {
            SyncRequestHandler.request(SyncSection.BIBLE)
            TabNavigationHandler.navigateTo(AppTab.LIBRARY)
        },
        hierarchy = ButtonHierarchy.Secondary,
        intent = ButtonIntent.Neutral,
        icon = vectorResource(IconsRes.drawable.ic_cloud_download),
        fullWidth = true,
    )
}

/**
 * The translation selector and what it opens — design 1a/1b on a phone, 1g on a tablet.
 *
 * Owns the [BibleChoiceViewModel] it reads, as every composable here owns its own.
 */
@Composable
internal fun BibleTranslationPicker(
    bibles: LocalBibleRepository,
    twoPane: Boolean,
    onOpenBibles: ((BiblesPage) -> Unit)?,
) {
    val choice: BibleChoiceViewModel = viewModel(key = "bible_tab_choice") { BibleChoiceViewModel(bibles) }
    val installed by choice.installed.collectAsState()
    val active by choice.active.collectAsState()
    val activeId by choice.activeId.collectAsState()
    // With nothing installed and nowhere to get one, the selector would offer nothing.
    if (installed.isEmpty() && onOpenBibles == null) return
    var open by remember { mutableStateOf(false) }
    val choose: (String) -> Unit = { id ->
        choice.setActive(id)
        open = false
    }
    val manage = onOpenBibles?.let { go ->
        {
            open = false
            go(BiblesPage.INSTALLED)
        }
    }
    val getMore = onOpenBibles?.let { go ->
        {
            open = false
            go(BiblesPage.GET)
        }
    }
    Box(
        Modifier.padding(
            start = AppTheme.spacing.spacing16,
            end = AppTheme.spacing.spacing16,
            top = AppTheme.spacing.spacing10,
        ),
    ) {
        TranslationSelector(active, installed.size, onClick = { open = true }, open = open)
        if (open && twoPane) {
            TranslationPopover(installed, activeId, choose, manage, getMore, onDismiss = { open = false })
        }
    }
    if (open && !twoPane) {
        TranslationSheet(installed, activeId, choose, manage, getMore, onDismiss = { open = false })
    }
}

/**
 * The Bible tab with nothing to read — design 1c / 1h. Where Bibles can be downloaded that is the
 * way offered; on the web, which cannot download one, it is copying one from the desktop.
 */
@Composable
internal fun BibleTabEmpty(onOpenBibles: ((BiblesPage) -> Unit)?, modifier: Modifier = Modifier) {
    NoBibleInstalled(
        onGetBibles = onOpenBibles?.let { open -> { open(BiblesPage.GET) } },
        modifier = modifier,
        fallbackAction = { CopyFromDesktopButton() },
    )
}
