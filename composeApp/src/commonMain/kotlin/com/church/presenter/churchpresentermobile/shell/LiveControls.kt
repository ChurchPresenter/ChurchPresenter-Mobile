package com.church.presenter.churchpresentermobile.shell

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.ui.ModeBadge
import com.church.presenter.churchpresentermobile.ui.SettingsSection
import com.church.presenter.churchpresentermobile.ui.standalone.LiveBar
import com.church.presenter.churchpresentermobile.ui.standalone.LiveChip
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * Standalone's live bar over the tab strip, until it is folded into [LiveControlsChip].
 *
 * The other modes have neither, because there the desktop is what projects.
 */
@Composable
internal fun LiveControlsBar(scope: ShellScope) {
    if (scope.mode != AppMode.STANDALONE || scope.shell.liveBarCollapsed) return
    val presentation = scope.dependencies.presentation
    LiveBar(
        engine = presentation.engine,
        registry = presentation.outputs,
        settings = scope.dependencies.settings,
        photos = presentation.photos,
        videos = presentation.videos,
        onCollapse = { scope.shell.collapseLiveBar(true) },
        onOpenScreens = { scope.navigation.openSettings(SettingsSection.DISPLAY) },
    )
}

/** The folded live bar, as a chip beside every header's gear. */
@Composable
private fun LiveControlsChip(scope: ShellScope) {
    if (scope.mode != AppMode.STANDALONE || !scope.shell.liveBarCollapsed) return
    val presentation = scope.dependencies.presentation
    LiveChip(
        engine = presentation.engine,
        registry = presentation.outputs,
        settings = scope.dependencies.settings,
        photos = presentation.photos,
        videos = presentation.videos,
        onExpand = { scope.shell.collapseLiveBar(false) },
    )
}

/** What every header shows beside its gear: the live chip and the mode. */
@Composable
internal fun HeaderAccessory(scope: ShellScope) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
    ) {
        LiveControlsChip(scope)
        ModeBadge(scope.mode)
    }
}
