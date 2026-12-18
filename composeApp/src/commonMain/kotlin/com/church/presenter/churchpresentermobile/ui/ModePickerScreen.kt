package com.church.presenter.churchpresentermobile.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.selection.RadioButton
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_calendar_month
import com.church.presenter.churchpresentermobile.icons.ic_cast
import com.church.presenter.churchpresentermobile.icons.ic_info_outlined
import com.church.presenter.churchpresentermobile.icons.ic_settings_remote
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.app_title
import com.church.presenter.churchpresentermobile.strings.mode_calendar_title
import com.church.presenter.churchpresentermobile.strings.mode_remote_body
import com.church.presenter.churchpresentermobile.strings.mode_remote_title
import com.church.presenter.churchpresentermobile.strings.mode_standalone_title
import com.church.presenter.churchpresentermobile.strings.start_calendar_body
import com.church.presenter.churchpresentermobile.strings.start_calendar_great_1
import com.church.presenter.churchpresentermobile.strings.start_calendar_great_2
import com.church.presenter.churchpresentermobile.strings.start_calendar_needs
import com.church.presenter.churchpresentermobile.strings.start_calendar_short
import com.church.presenter.churchpresentermobile.strings.start_remote_great_1
import com.church.presenter.churchpresentermobile.strings.start_remote_great_2
import com.church.presenter.churchpresentermobile.strings.start_remote_needs
import com.church.presenter.churchpresentermobile.strings.start_remote_short
import com.church.presenter.churchpresentermobile.strings.start_standalone_body
import com.church.presenter.churchpresentermobile.strings.start_standalone_great_1
import com.church.presenter.churchpresentermobile.strings.start_standalone_great_2
import com.church.presenter.churchpresentermobile.strings.start_standalone_needs
import com.church.presenter.churchpresentermobile.strings.start_standalone_short
import com.church.presenter.churchpresentermobile.strings.start_subtitle
import com.church.presenter.churchpresentermobile.strings.start_title
import com.church.presenter.churchpresentermobile.strings.start_welcome_to
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * First-launch choice of how the app is used: remote control, standalone or calendar.
 *
 * Shown only where standalone is actually possible — the web build skips
 * straight to the existing connect flow, so its users never see a choice the
 * platform cannot honour.
 */
@Composable
fun ModePickerScreen(
    onModeChosen: (AppMode) -> Unit,
    modifier: Modifier = Modifier,
    initialMode: AppMode = AppMode.REMOTE,
    twoPane: Boolean = false,
) {
    var selected by remember { mutableStateOf(initialMode) }
    val look = LocalAppColors.current
    val tint by animateColorAsState(look.modeTint(selected))
    Box(modifier = modifier.fillMaxSize().background(look.background)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (twoPane) 340.dp else 260.dp)
                .background(
                    Brush.radialGradient(
                        listOf(tint.copy(alpha = if (look.isDark) 0.22f else 0.14f), Color.Transparent),
                    ),
                ),
        )
        if (twoPane) {
            TabletStart(selected = selected, onSelect = { selected = it }) { onModeChosen(selected) }
        } else {
            PhoneStart(selected = selected, onSelect = { selected = it }) { onModeChosen(selected) }
        }
    }
}

internal val startModes = listOf(AppMode.REMOTE, AppMode.STANDALONE, AppMode.CALENDAR)

internal fun AppMode.icon(): DrawableResource = when (this) {
    AppMode.REMOTE -> IconsRes.drawable.ic_settings_remote
    AppMode.STANDALONE -> IconsRes.drawable.ic_cast
    AppMode.CALENDAR -> IconsRes.drawable.ic_calendar_month
}

internal fun AppMode.titleRes(): StringResource = when (this) {
    AppMode.REMOTE -> Res.string.mode_remote_title
    AppMode.STANDALONE -> Res.string.mode_standalone_title
    AppMode.CALENDAR -> Res.string.mode_calendar_title
}

private fun AppMode.shortRes(): StringResource = when (this) {
    AppMode.REMOTE -> Res.string.start_remote_short
    AppMode.STANDALONE -> Res.string.start_standalone_short
    AppMode.CALENDAR -> Res.string.start_calendar_short
}

internal fun AppMode.bodyRes(): StringResource = when (this) {
    AppMode.REMOTE -> Res.string.mode_remote_body
    AppMode.STANDALONE -> Res.string.start_standalone_body
    AppMode.CALENDAR -> Res.string.start_calendar_body
}

internal fun AppMode.needsRes(): StringResource = when (this) {
    AppMode.REMOTE -> Res.string.start_remote_needs
    AppMode.STANDALONE -> Res.string.start_standalone_needs
    AppMode.CALENDAR -> Res.string.start_calendar_needs
}

internal fun AppMode.greatFor(): List<StringResource> = when (this) {
    AppMode.REMOTE -> listOf(Res.string.start_remote_great_1, Res.string.start_remote_great_2)
    AppMode.STANDALONE -> listOf(Res.string.start_standalone_great_1, Res.string.start_standalone_great_2)
    AppMode.CALENDAR -> listOf(Res.string.start_calendar_great_1, Res.string.start_calendar_great_2)
}

@Composable
private fun PhoneStart(selected: AppMode, onSelect: (AppMode) -> Unit, onContinue: () -> Unit) {
    val look = LocalAppColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(
                start = AppTheme.spacing.spacing20,
                end = AppTheme.spacing.spacing20,
                top = AppTheme.spacing.spacing20,
                bottom = AppTheme.spacing.spacing32,
            ),
    ) {
        val scroll = rememberScrollState()
        Column(modifier = Modifier.weight(1f).verticalScrollbar(scroll).verticalScroll(scroll)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
            ) {
                LogoTile(size = 44.dp, radius = AppTheme.radius.radius12, crossHeight = 26.dp)
                Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06)) {
                    Eyebrow(stringResource(Res.string.start_welcome_to), look.muted)
                    Text(
                        stringResource(Res.string.app_title),
                        color = look.text,
                        style = AppTheme.typography.bodyLargeBold,
                    )
                }
            }
            Text(
                text = stringResource(Res.string.start_title),
                color = look.text,
                style = AppTheme.typography.displayMedium,
                modifier = Modifier.padding(top = AppTheme.spacing.spacing28, end = AppTheme.spacing.spacing60),
            )
            Text(
                text = stringResource(Res.string.start_subtitle),
                color = look.muted,
                style = AppTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = AppTheme.spacing.spacing08),
            )
            Column(
                modifier = Modifier.padding(
                    top = AppTheme.spacing.spacing24,
                    bottom = AppTheme.spacing.spacing16,
                ).selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10),
            ) {
                startModes.forEach { mode ->
                    PhoneModeCard(
                        mode = mode,
                        selected = mode == selected,
                        onClick = { onSelect(mode) },
                        modifier = Modifier.testTag(UiTags.modeCard(mode)),
                    )
                }
            }
        }
        ContinueButton(mode = selected, onClick = onContinue, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun PhoneModeCard(mode: AppMode, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val look = LocalAppColors.current
    val tint = look.modeTint(mode)
    val shape = AppTheme.shapes.radius24
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (selected) Modifier.halo(tint.copy(alpha = 0.14f), 20.dp) else Modifier)
            .clip(shape)
            .background(cardBrush(selected, tint))
            .border(1.5.dp, if (selected) tint else look.border, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(AppTheme.spacing.spacing16),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing16),
        ) {
            IconTile(
                vectorResource(mode.icon()),
                tint,
                size = 46.dp,
                radius = AppTheme.radius.radius16,
                iconSize = 24.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(mode.titleRes()),
                    color = look.text,
                    style = AppTheme.typography.titleSmall,
                )
                Text(
                    stringResource(mode.shortRes()),
                    color = look.muted,
                    style = AppTheme.typography.caption,
                    modifier = Modifier.padding(top = AppTheme.spacing.spacing04),
                )
            }
            RadioButton(selected = selected, onClick = null)
        }
        AnimatedVisibility(visible = selected) {
            Column(modifier = Modifier.padding(top = AppTheme.spacing.spacing16)) {
                val panelShape = AppTheme.shapes.radius16
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(panelShape)
                        .background(look.inputBg)
                        .border(1.dp, look.border, panelShape)
                        .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing16),
                    contentAlignment = Alignment.Center,
                ) {
                    ModePicture(mode = mode, tint = tint, large = false)
                }
                Row(
                    modifier = Modifier.padding(top = AppTheme.spacing.spacing12),
                    horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
                ) {
                    Icon(
                        vectorResource(IconsRes.drawable.ic_info_outlined),
                        contentDescription = null,
                        tint = look.muted,
                        modifier = Modifier.padding(top = AppTheme.spacing.spacing02).size(14.dp),
                    )
                    Text(
                        stringResource(mode.needsRes()),
                        color = look.muted,
                        style = AppTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
}
