package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.church.presenter.churchpresentermobile.composables.button.FloatingActionButton
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_desktop_access_disabled
import com.church.presenter.churchpresentermobile.icons.ic_pause
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.action_clear_display
import com.church.presenter.churchpresentermobile.strings.action_hold_display
import com.church.presenter.churchpresentermobile.strings.cd_waiting_for_desktop
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * Shared FAB stack shown in the bottom-right corner of every content screen,
 * styled to the redesign (see [FabStack]).
 *
 * Standard stack, top → bottom:
 *   [extraLeadingContent] — optional screen-specific buttons (e.g. photo picker)
 *   [Clear Display]       — danger FAB, only while projecting
 *   [Hold / Freeze]       — neutral FAB, only while projecting
 *   [Select]              — elevated neutral, shown only when [onToggleMultiSelect] is provided
 *   [Add to Schedule]     — amber (primary queue action)
 *   [Cast / Project]      — accent, with [castBadgeCount] red badge
 */
@Composable
fun ContentActionButtons(
    isProjecting: Boolean,
    onToggleProjecting: () -> Unit,
    /** Null hides the schedule button — standalone has no desktop schedule. */
    onAddToSchedule: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    castBadgeCount: Int = 0,
    isHolding: Boolean = false,
    onToggleHold: (() -> Unit)? = null,
    onClearDisplay: (() -> Unit)? = null,
    onToggleMultiSelect: (() -> Unit)? = null,
    extraLeadingContent: @Composable ColumnScope.() -> Unit = {},
    /** A Go Live or clear request is waiting on the desktop; the button shows its spinner and takes no taps. */
    projectBusy: Boolean = false,
    /** An add-to-schedule request is waiting on the desktop. */
    scheduleBusy: Boolean = false,
) {
    Column(
        modifier = modifier.padding(end = AppTheme.spacing.spacing16, bottom = AppTheme.spacing.spacing16),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10),
    ) {
        // ── Screen-specific extra buttons (e.g. photo picker) ─────────────
        extraLeadingContent()

        // ── Clear Display (danger) — only while projecting ────────────────
        if (onClearDisplay != null && isProjecting) {
            FloatingActionButton(
                modifier = Modifier.testTag(UiTags.FAB_CLEAR_DISPLAY),
                icon = vectorResource(IconsRes.drawable.ic_desktop_access_disabled),
                contentDescription = stringResource(Res.string.action_clear_display),
                intent = ButtonIntent.Critical,
                onClick = onClearDisplay,
                loading = projectBusy,
                loadingDescription = stringResource(Res.string.cd_waiting_for_desktop),
            )
        }

        // ── Hold / Freeze — only while projecting ─────────────────────────
        if (onToggleHold != null && isProjecting) {
            FloatingActionButton(
                modifier = Modifier.testTag(UiTags.FAB_HOLD),
                icon = vectorResource(IconsRes.drawable.ic_pause),
                contentDescription = stringResource(Res.string.action_hold_display),
                intent = if (isHolding) ButtonIntent.Critical else ButtonIntent.Neutral,
                onClick = onToggleHold,
            )
        }

        // ── Select / Add / Cast — the design FAB stack ────────────────────
        FabStack(
            onSelect = onToggleMultiSelect,
            onAddToSchedule = onAddToSchedule,
            onCast = onToggleProjecting,
            castBadgeCount = castBadgeCount,
            scheduleBusy = scheduleBusy,
            castBusy = projectBusy,
        )
    }
}
