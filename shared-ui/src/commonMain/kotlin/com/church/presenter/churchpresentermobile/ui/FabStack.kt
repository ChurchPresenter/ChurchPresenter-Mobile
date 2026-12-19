package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.church.presenter.churchpresentermobile.composables.button.FloatingActionButton
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_cast
import com.church.presenter.churchpresentermobile.icons.ic_checklist_outlined
import com.church.presenter.churchpresentermobile.icons.ic_playlist_add
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.cd_cast
import com.church.presenter.churchpresentermobile.strings.cd_select
import com.church.presenter.churchpresentermobile.strings.cd_waiting_for_desktop
import com.church.presenter.churchpresentermobile.strings.label_add_to_schedule
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * Vertical FAB stack shown bottom-right on content screens (Songs detail,
 * Bible verses, Media, Presentation). Order top→bottom:
 *   1. Select (multi-select) — elevated neutral surface, checklist icon.
 *   2. Add to schedule — amber, list+plus icon (primary queue action).
 *   3. Cast / Project — accent, monitor+wifi icon, with a red count badge.
 *
 * Each action is optional; pass null to hide that FAB.
 */
@Composable
fun FabStack(
    modifier: Modifier = Modifier,
    onSelect: (() -> Unit)? = null,
    onAddToSchedule: (() -> Unit)? = null,
    onCast: (() -> Unit)? = null,
    castBadgeCount: Int = 0,
    /** A schedule request is waiting on the desktop: spin, and take no more taps. */
    scheduleBusy: Boolean = false,
    /** A Go Live (or clear) request is waiting on the desktop. */
    castBusy: Boolean = false,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
    ) {
        onSelect?.let {
            FloatingActionButton(
                modifier = Modifier.testTag(UiTags.FAB_SELECT),
                icon = vectorResource(IconsRes.drawable.ic_checklist_outlined),
                contentDescription = stringResource(Res.string.cd_select),
                intent = ButtonIntent.Neutral,
                onClick = it,
            )
        }
        onAddToSchedule?.let {
            FloatingActionButton(
                modifier = Modifier.testTag(UiTags.FAB_ADD_TO_SCHEDULE),
                icon = vectorResource(IconsRes.drawable.ic_playlist_add),
                contentDescription = stringResource(Res.string.label_add_to_schedule),
                intent = ButtonIntent.Warning,
                onClick = it,
                loading = scheduleBusy,
                loadingDescription = stringResource(Res.string.cd_waiting_for_desktop),
            )
        }
        onCast?.let {
            FloatingActionButton(
                modifier = Modifier.testTag(UiTags.FAB_CAST),
                icon = vectorResource(IconsRes.drawable.ic_cast),
                contentDescription = stringResource(Res.string.cd_cast),
                intent = ButtonIntent.Success,
                onClick = it,
                loading = castBusy,
                loadingDescription = stringResource(Res.string.cd_waiting_for_desktop),
                badge = castBadgeCount,
            )
        }
    }
}
