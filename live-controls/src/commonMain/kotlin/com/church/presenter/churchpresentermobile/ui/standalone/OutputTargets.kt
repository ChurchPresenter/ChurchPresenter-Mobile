package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_cast
import com.church.presenter.churchpresentermobile.icons.ic_cast_connected
import com.church.presenter.churchpresentermobile.icons.ic_error_outline
import com.church.presenter.churchpresentermobile.model.MirroringRoute
import com.church.presenter.churchpresentermobile.model.canOpenMirroringSettings
import com.church.presenter.churchpresentermobile.model.isForegroundOnlyServer
import com.church.presenter.churchpresentermobile.model.mirroringRoute
import com.church.presenter.churchpresentermobile.model.openMirroringSettings
import com.church.presenter.churchpresentermobile.present.SinkState
import com.church.presenter.churchpresentermobile.present.SinkStatus
import com.church.presenter.churchpresentermobile.present.sink.CAST_SINK_ID
import com.church.presenter.churchpresentermobile.present.sink.EXTERNAL_DISPLAY_SINK_ID
import com.church.presenter.churchpresentermobile.present.sink.chooseCastTv
import com.church.presenter.churchpresentermobile.present.sink.stopCasting
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.outputs_empty
import com.church.presenter.churchpresentermobile.strings.outputs_hint
import com.church.presenter.churchpresentermobile.strings.outputs_hint_airplay
import com.church.presenter.churchpresentermobile.strings.outputs_hint_cast
import com.church.presenter.churchpresentermobile.strings.outputs_ios_foreground_warning
import com.church.presenter.churchpresentermobile.strings.outputs_open_cast_settings
import com.church.presenter.churchpresentermobile.strings.outputs_scan_hint
import com.church.presenter.churchpresentermobile.strings.outputs_state_attached
import com.church.presenter.churchpresentermobile.strings.outputs_state_error
import com.church.presenter.churchpresentermobile.strings.outputs_state_off
import com.church.presenter.churchpresentermobile.strings.outputs_state_waiting
import com.church.presenter.churchpresentermobile.strings.outputs_title
import com.church.presenter.churchpresentermobile.strings.outputs_url_label
import com.church.presenter.churchpresentermobile.ui.QrCodeImage
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * Every screen the phone can project onto, and what each is doing — the list
 * Settings → Display shows.
 *
 * Sinks appear even when nothing is connected — an "External display — waiting
 * for a screen" row tells the operator the feature exists and what to do next,
 * where an empty list would read as "not supported".
 *
 * That row is also where AirPlay and Cast surface. Neither can be started from
 * inside the app — the operator has to go out to Control Centre or quick
 * settings — so while the external display is unattached its row carries the
 * platform's own instructions for getting there.
 *
 * It was a bottom sheet over the Present tab. Picking a screen is set-up, done
 * once before a service, so it lives in Settings now; the live bar's status dot
 * is the shortcut back here. It does not scroll on its own — the settings page
 * around it does.
 *
 * Where the phone can cast, that comes first with the only button on the list, and every other way
 * is a line under it ([OtherWays]).
 *
 * @param tvApp the TVs running this app; a line among the other ways, or on its own where there is no Cast.
 *
 * `internal`, with the platform's answers as parameters, so what an iPhone is told can be tested here.
 */
@Composable
internal fun OutputTargetsContent(
    sinks: List<SinkStatus>,
    modifier: Modifier = Modifier,
    route: MirroringRoute = mirroringRoute,
    foregroundOnly: Boolean = isForegroundOnlyServer,
    tvApp: (@Composable () -> Unit)? = null,
) {
    val colors = LocalAppColors.current
    val cast = sinks.firstOrNull { it.id == CAST_SINK_ID }
    run {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
        ) {
            Text(
                text = stringResource(Res.string.outputs_title),
                color = colors.text,
                style = AppTheme.typography.titleMedium,
            )

            if (sinks.isEmpty()) {
                Text(
                    text = stringResource(Res.string.outputs_empty),
                    color = colors.muted,
                    style = AppTheme.typography.caption,
                    modifier = Modifier.testTag(StandaloneTags.OUTPUTS_EMPTY),
                )
                Text(
                    text = stringResource(Res.string.outputs_hint),
                    color = colors.muted,
                    style = AppTheme.typography.caption,
                )
            } else if (cast != null) {
                CastTvCard(cast, onChoose = ::chooseCastTv, onStop = ::stopCasting)
                OtherWays(sinks, route, foregroundOnly, tvApp)
            } else {
                // With no Cast here, mirroring is the way to a TV, so its row and its steps come first.
                sinks.sortedByDescending { it.id == EXTERNAL_DISPLAY_SINK_ID }.forEach { status ->
                    SinkRow(status, Modifier.testTag(StandaloneTags.sink(status.id)))
                    // Only the browser sink has an address worth showing; the
                    // external display has nothing for the user to type.
                    status.webUrl()?.let { url ->
                        DisplayUrlCard(url, foregroundOnly, Modifier.testTag(StandaloneTags.sinkUrl(status.id)))
                    }
                    // Guidance belongs under the row it explains, and only while
                    // that row has nothing connected — once the TV is showing the
                    // slide, instructions for connecting it are just noise.
                    if (status.needsMirroringGuidance(route)) {
                        MirroringGuidanceCard(Modifier.testTag(StandaloneTags.OUTPUTS_GUIDANCE), route)
                    }
                }
            }
            if (cast == null) tvApp?.invoke()
        }
    }
}

/**
 * True when this row is the external display and it has no screen yet.
 *
 * [MirroringRoute.NONE] platforms are excluded: with nothing to point the
 * operator at, a card would only say "connect a screen" twice.
 */
private fun SinkStatus.needsMirroringGuidance(route: MirroringRoute): Boolean =
    id == EXTERNAL_DISPLAY_SINK_ID &&
        !isAttached &&
        route != MirroringRoute.NONE

/**
 * How to get a TV attached, in the platform's own words.
 *
 * AirPlay and Cast both arrive as an ordinary secondary display, so the sink
 * code does not care which one is in use — but the operator does, because the
 * two live behind completely different system gestures.
 *
 * `internal`, with the platform's answers as parameters, so every route can be tested on one.
 */
@Composable
internal fun MirroringGuidanceCard(
    modifier: Modifier = Modifier,
    route: MirroringRoute = mirroringRoute,
    onOpenSettings: (() -> Unit)? = if (canOpenMirroringSettings) ({ openMirroringSettings() }) else null,
) {
    val colors = LocalAppColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(AppTheme.shapes.radius16)
            .background(colors.surface)
            .padding(AppTheme.spacing.spacing16),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
    ) {
        Text(
            text = stringResource(
                when (route) {
                    MirroringRoute.AIRPLAY -> Res.string.outputs_hint_airplay
                    MirroringRoute.CAST -> Res.string.outputs_hint_cast
                    MirroringRoute.NONE -> Res.string.outputs_hint
                },
            ),
            color = colors.muted,
            style = AppTheme.typography.caption,
        )
        if (onOpenSettings != null) {
            StandardButton(
                text = stringResource(Res.string.outputs_open_cast_settings),
                onClick = onOpenSettings,
                hierarchy = ButtonHierarchy.Tertiary,
            )
        }
    }
}

/**
 * The address a browser opens to become a display, shown big enough to read
 * across a room and with a QR for anyone holding a phone.
 */
@Composable
internal fun DisplayUrlCard(url: String, foregroundOnly: Boolean, modifier: Modifier) {
    val colors = LocalAppColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(AppTheme.shapes.radius16)
            .background(colors.surface)
            .padding(AppTheme.spacing.spacing16),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
    ) {
        Text(
            text = stringResource(Res.string.outputs_url_label),
            color = colors.muted,
            style = AppTheme.typography.caption,
        )
        Text(
            text = url,
            color = colors.text,
            style = AppTheme.typography.bodyLarge,
        )
        QrCodeImage(content = url)
        Text(
            text = stringResource(Res.string.outputs_scan_hint),
            color = colors.muted,
            style = AppTheme.typography.caption,
        )
        if (foregroundOnly) {
            Text(
                text = stringResource(Res.string.outputs_ios_foreground_warning),
                color = colors.warning,
                style = AppTheme.typography.caption,
                modifier = Modifier.testTag(StandaloneTags.OUTPUTS_FOREGROUND),
            )
        }
    }
}

/** The sink's detail line is a URL only when it is attached and actually serving one. */
internal fun SinkStatus.webUrl(): String? =
    detail?.takeIf { isAttached && it.startsWith("http://") }

@Composable
private fun SinkRow(status: SinkStatus, modifier: Modifier) {
    val colors = LocalAppColors.current
    val tint = when (status.state) {
        SinkState.ATTACHED -> colors.accent
        SinkState.ERROR -> colors.danger
        else -> colors.muted
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(AppTheme.shapes.radius16)
            .background(colors.surface)
            .padding(AppTheme.spacing.spacing16),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
    ) {
        Icon(
            imageVector = when (status.state) {
                SinkState.ATTACHED -> vectorResource(IconsRes.drawable.ic_cast_connected)
                SinkState.ERROR -> vectorResource(IconsRes.drawable.ic_error_outline)
                else -> vectorResource(IconsRes.drawable.ic_cast)
            },
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing02)) {
            Text(
                text = status.displayName,
                color = colors.text,
                style = AppTheme.typography.bodyMediumMedium,
            )
            Text(
                text = stringResource(
                    when (status.state) {
                        SinkState.ATTACHED -> Res.string.outputs_state_attached
                        SinkState.ATTACHING -> Res.string.outputs_state_waiting
                        SinkState.ERROR -> Res.string.outputs_state_error
                        SinkState.DETACHED -> Res.string.outputs_state_off
                    },
                ),
                color = tint,
                style = AppTheme.typography.caption,
            )
        }
        status.detail?.takeIf { it.isNotBlank() }?.let { detail ->
            Text(
                text = detail,
                color = colors.muted,
                style = AppTheme.typography.caption,
            )
        }
    }
}
