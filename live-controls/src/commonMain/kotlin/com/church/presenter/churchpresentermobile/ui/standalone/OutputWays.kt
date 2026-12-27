package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.feedback.SectionHeader
import com.church.presenter.churchpresentermobile.composables.list.ListGroup
import com.church.presenter.churchpresentermobile.composables.list.ListRow
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_cast
import com.church.presenter.churchpresentermobile.icons.ic_cast_connected
import com.church.presenter.churchpresentermobile.icons.ic_desktop_windows_outlined
import com.church.presenter.churchpresentermobile.icons.ic_error_outline
import com.church.presenter.churchpresentermobile.icons.ic_expand_less_outlined
import com.church.presenter.churchpresentermobile.icons.ic_expand_more_outlined
import com.church.presenter.churchpresentermobile.icons.ic_language_outlined
import com.church.presenter.churchpresentermobile.icons.ic_smartphone_outlined
import com.church.presenter.churchpresentermobile.icons.ic_tv_outlined
import com.church.presenter.churchpresentermobile.model.MirroringRoute
import com.church.presenter.churchpresentermobile.present.SinkState
import com.church.presenter.churchpresentermobile.present.SinkStatus
import com.church.presenter.churchpresentermobile.present.sink.EXTERNAL_DISPLAY_SINK_ID
import com.church.presenter.churchpresentermobile.present.sink.WEB_PAGE_SINK_ID
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.outputs_browser
import com.church.presenter.churchpresentermobile.strings.outputs_browser_hint
import com.church.presenter.churchpresentermobile.strings.outputs_cable
import com.church.presenter.churchpresentermobile.strings.outputs_cable_hint
import com.church.presenter.churchpresentermobile.strings.outputs_cast_choose
import com.church.presenter.churchpresentermobile.strings.outputs_cast_connecting
import com.church.presenter.churchpresentermobile.strings.outputs_cast_failed
import com.church.presenter.churchpresentermobile.strings.outputs_cast_hint
import com.church.presenter.churchpresentermobile.strings.outputs_cast_stop
import com.church.presenter.churchpresentermobile.strings.outputs_cast_tv
import com.church.presenter.churchpresentermobile.strings.outputs_not_listed
import com.church.presenter.churchpresentermobile.strings.outputs_not_listed_hint
import com.church.presenter.churchpresentermobile.strings.outputs_other_ways
import com.church.presenter.churchpresentermobile.strings.outputs_state_attached
import com.church.presenter.churchpresentermobile.strings.outputs_state_error
import com.church.presenter.churchpresentermobile.strings.outputs_tv_app
import com.church.presenter.churchpresentermobile.strings.outputs_tv_app_hint
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/** The TV being cast to and the one button for it: the way nearly everyone wants, so it stands alone. */
@Composable
internal fun CastTvCard(cast: SinkStatus, onChoose: () -> Unit, onStop: () -> Unit) {
    ListGroup(Modifier.testTag(StandaloneTags.sink(cast.id))) {
        ListRow(
            headline = if (cast.isAttached) cast.displayName else stringResource(Res.string.outputs_cast_tv),
            onClick = null,
            supporting = stringResource(
                when (cast.state) {
                    SinkState.ATTACHED -> Res.string.outputs_state_attached
                    SinkState.ATTACHING -> Res.string.outputs_cast_connecting
                    SinkState.ERROR -> Res.string.outputs_cast_failed
                    SinkState.DETACHED -> Res.string.outputs_cast_hint
                },
            ),
            leading = {
                val icon = if (cast.isAttached) IconsRes.drawable.ic_cast_connected else IconsRes.drawable.ic_cast
                StateIcon(icon, cast.state)
            },
            threeLine = cast.state == SinkState.ERROR,
        )
        StandardButton(
            text = stringResource(
                if (cast.isAttached) Res.string.outputs_cast_stop else Res.string.outputs_cast_choose,
            ),
            onClick = if (cast.isAttached) onStop else onChoose,
            modifier = Modifier
                .padding(horizontal = AppTheme.spacing.spacing16)
                .padding(bottom = AppTheme.spacing.spacing16)
                .testTag(StandaloneTags.CAST_BUTTON),
            hierarchy = if (cast.isAttached) ButtonHierarchy.Secondary else ButtonHierarchy.Primary,
            enabled = cast.state != SinkState.ATTACHING,
            fullWidth = true,
        )
    }
}

/**
 * Every way to a screen other than casting, one line each. What needs explaining opens under its line,
 * so the page is not four sets of instructions at once.
 *
 * @param tvApp the TVs running this app, or null to leave them out.
 * @param opened whether every line starts open; a picture of the list cannot press them.
 */
@Composable
internal fun OtherWays(
    sinks: List<SinkStatus>,
    route: MirroringRoute,
    foregroundOnly: Boolean,
    tvApp: (@Composable () -> Unit)?,
    opened: Boolean = false,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing04)) {
        SectionHeader(stringResource(Res.string.outputs_other_ways))
        ListGroup {
            sinks.firstOrNull { it.id == EXTERNAL_DISPLAY_SINK_ID }?.let { CableRow(it) }
            sinks.firstOrNull { it.id == WEB_PAGE_SINK_ID }?.let { BrowserRow(it, foregroundOnly, opened) }
            if (tvApp != null) {
                OpeningRow(
                    headline = stringResource(Res.string.outputs_tv_app),
                    supporting = stringResource(Res.string.outputs_tv_app_hint),
                    icon = IconsRes.drawable.ic_tv_outlined,
                    tag = StandaloneTags.OUTPUTS_TV_APP,
                    opened = opened,
                    content = tvApp,
                )
            }
            if (route != MirroringRoute.NONE) {
                OpeningRow(
                    headline = stringResource(Res.string.outputs_not_listed),
                    supporting = stringResource(Res.string.outputs_not_listed_hint),
                    icon = IconsRes.drawable.ic_smartphone_outlined,
                    tag = StandaloneTags.OUTPUTS_NOT_LISTED,
                    opened = opened,
                ) { MirroringGuidanceCard(Modifier.testTag(StandaloneTags.OUTPUTS_GUIDANCE), route) }
            }
        }
    }
}

@Composable
private fun CableRow(cable: SinkStatus) {
    ListRow(
        headline = if (cable.isAttached) cable.displayName else stringResource(Res.string.outputs_cable),
        onClick = null,
        modifier = Modifier.testTag(StandaloneTags.sink(cable.id)),
        supporting = when (cable.state) {
            SinkState.ATTACHED -> stringResource(Res.string.outputs_state_attached)
            SinkState.ERROR -> cable.detail ?: stringResource(Res.string.outputs_state_error)
            else -> stringResource(Res.string.outputs_cable_hint)
        },
        leading = { StateIcon(IconsRes.drawable.ic_desktop_windows_outlined, cable.state) },
    )
}

@Composable
private fun BrowserRow(browser: SinkStatus, foregroundOnly: Boolean, opened: Boolean) {
    val url = browser.webUrl()
    val hint = stringResource(Res.string.outputs_browser_hint)
    if (url == null) {
        ListRow(
            headline = stringResource(Res.string.outputs_browser),
            onClick = null,
            modifier = Modifier.testTag(StandaloneTags.sink(browser.id)),
            supporting = if (browser.state == SinkState.ERROR) {
                browser.detail ?: stringResource(Res.string.outputs_state_error)
            } else {
                hint
            },
            leading = { StateIcon(IconsRes.drawable.ic_language_outlined, browser.state) },
        )
    } else {
        val watching = browser.clientCount > 0
        OpeningRow(
            headline = stringResource(Res.string.outputs_browser),
            supporting = if (watching) stringResource(Res.string.outputs_state_attached) else hint,
            icon = IconsRes.drawable.ic_language_outlined,
            tag = StandaloneTags.sink(browser.id),
            opened = opened,
            // The page is served all the time; only somebody looking at it is worth lighting up for.
            state = if (watching) SinkState.ATTACHED else SinkState.DETACHED,
        ) { DisplayUrlCard(url, foregroundOnly, Modifier.testTag(StandaloneTags.sinkUrl(browser.id))) }
    }
}

/** A line that opens to show [content] under itself. */
@Composable
private fun OpeningRow(
    headline: String,
    supporting: String,
    icon: DrawableResource,
    tag: String,
    opened: Boolean,
    state: SinkState = SinkState.DETACHED,
    content: @Composable () -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(opened) }
    ListRow(
        headline = headline,
        onClick = { open = !open },
        modifier = Modifier.testTag(tag),
        supporting = supporting,
        leading = { StateIcon(icon, state) },
        trailing = {
            StateIcon(
                if (open) IconsRes.drawable.ic_expand_less_outlined else IconsRes.drawable.ic_expand_more_outlined,
                SinkState.DETACHED,
            )
        },
    )
    if (open) {
        Box(Modifier.padding(horizontal = AppTheme.spacing.spacing16).padding(bottom = AppTheme.spacing.spacing16)) {
            content()
        }
    }
}

/** [icon] in the color of [state], or the error sign once something has failed. */
@Composable
private fun StateIcon(icon: DrawableResource, state: SinkState) {
    Icon(
        imageVector = vectorResource(if (state == SinkState.ERROR) IconsRes.drawable.ic_error_outline else icon),
        contentDescription = null,
        tint = when (state) {
            SinkState.ATTACHED -> AppTheme.colors.accent
            SinkState.ERROR -> AppTheme.colors.danger
            else -> AppTheme.colors.muted
        },
    )
}
