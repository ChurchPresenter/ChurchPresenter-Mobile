package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.selection.RadioButton
import com.church.presenter.churchpresentermobile.composables.surface.HorizontalDivider
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_check
import com.church.presenter.churchpresentermobile.icons.ic_swap_horiz_outlined
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.app_title
import com.church.presenter.churchpresentermobile.strings.start_great_for
import com.church.presenter.churchpresentermobile.strings.start_subtitle_tablet
import com.church.presenter.churchpresentermobile.strings.start_switch_hint
import com.church.presenter.churchpresentermobile.strings.start_title
import com.church.presenter.churchpresentermobile.strings.start_welcome_to
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

@Composable
internal fun TabletStart(selected: AppMode, onSelect: (AppMode) -> Unit, onContinue: () -> Unit) {
    FitToHeight(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) { overflows ->
        val scroll = rememberScrollState()
        TabletStartContent(
            selected = selected,
            onSelect = onSelect,
            onContinue = onContinue,
            modifier = if (overflows) Modifier.verticalScrollbar(scroll).verticalScroll(scroll) else Modifier,
        )
    }
}

/** The picker at its designed size; [TabletStart] shrinks it to fit a landscape tablet's height. */
@Composable
private fun TabletStartContent(
    selected: AppMode,
    onSelect: (AppMode) -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val look = LocalAppColors.current
    Column(
        modifier = modifier.padding(
            start = AppTheme.spacing.spacing64,
            end = AppTheme.spacing.spacing64,
            top = AppTheme.spacing.spacing44,
            bottom = AppTheme.spacing.spacing48,
        ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing16),
        ) {
            LogoTile(size = 48.dp, radius = AppTheme.radius.radius16, crossHeight = 28.dp)
            Eyebrow(
                "${stringResource(Res.string.start_welcome_to)} ${stringResource(Res.string.app_title)}",
                look.muted,
            )
        }
        Text(
            text = stringResource(Res.string.start_title),
            color = look.text,
            style = AppTheme.typography.displayLarge,
            modifier = Modifier.padding(top = AppTheme.spacing.spacing28),
        )
        Text(
            text = stringResource(Res.string.start_subtitle_tablet),
            color = look.muted,
            style = AppTheme.typography.bodyLarge,
            modifier = Modifier.padding(top = AppTheme.spacing.spacing12),
        )
        Row(
            modifier = Modifier
                .padding(top = AppTheme.spacing.spacing40)
                .fillMaxWidth()
                .height(IntrinsicSize.Max)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing24),
        ) {
            startModes.forEach { mode ->
                TabletModeCard(
                    mode = mode,
                    selected = mode == selected,
                    onClick = { onSelect(mode) },
                    modifier = Modifier.weight(1f).fillMaxHeight().testTag(UiTags.modeCard(mode)),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = AppTheme.spacing.spacing32),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f, fill = false).padding(end = AppTheme.spacing.spacing24),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10),
            ) {
                Icon(
                    vectorResource(IconsRes.drawable.ic_swap_horiz_outlined),
                    contentDescription = null,
                    tint = look.muted,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    stringResource(Res.string.start_switch_hint),
                    color = look.muted,
                    style = AppTheme.typography.labelLargeRegular,
                )
            }
            ContinueButton(mode = selected, onClick = onContinue, modifier = Modifier.widthIn(min = 340.dp))
        }
    }
}

@Composable
internal fun TabletModeCard(mode: AppMode, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val look = LocalAppColors.current
    val tint = look.modeTint(mode)
    val shape = AppTheme.shapes.radius24
    Column(
        modifier = modifier
            .then(if (selected) Modifier.halo(tint.copy(alpha = 0.14f), 22.dp) else Modifier)
            .clip(shape)
            .background(cardBrush(selected, tint))
            .border(1.5.dp, if (selected) tint else look.border, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .background(look.inputBg)
                .background(Brush.radialGradient(listOf(tint.copy(alpha = 0.16f), Color.Transparent)))
                .padding(horizontal = AppTheme.spacing.spacing28),
            contentAlignment = Alignment.Center,
        ) {
            ModePicture(mode = mode, tint = tint, large = true)
            Box(modifier = Modifier.align(Alignment.TopEnd).padding(top = AppTheme.spacing.spacing20)) {
                RadioButton(selected = selected, onClick = null)
            }
        }
        HorizontalDivider()
        TabletModeBody(mode = mode, tint = tint, modifier = Modifier.weight(1f))
    }
}

@Composable
internal fun TabletModeBody(mode: AppMode, tint: Color, modifier: Modifier = Modifier) {
    val look = LocalAppColors.current
    Column(
        modifier = modifier.padding(
            start = AppTheme.spacing.spacing28,
            end = AppTheme.spacing.spacing28,
            top = AppTheme.spacing.spacing28,
            bottom = AppTheme.spacing.spacing28,
        ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing16),
        ) {
            IconTile(
                vectorResource(mode.icon()),
                tint,
                size = 52.dp,
                radius = AppTheme.radius.radius16,
                iconSize = 26.dp,
            )
            Text(
                stringResource(mode.titleRes()),
                color = look.text,
                style = AppTheme.typography.displaySmall,
            )
        }
        Text(
            stringResource(mode.bodyRes()),
            color = look.muted,
            style = AppTheme.typography.bodyLarge,
            modifier = Modifier.padding(top = AppTheme.spacing.spacing16),
        )
        Box(
            Modifier.padding(
                top = AppTheme.spacing.spacing20,
                bottom = AppTheme.spacing.spacing16,
            ),
        ) { HorizontalDivider() }
        Eyebrow(stringResource(Res.string.start_great_for), tint)
        Column(
            modifier = Modifier.padding(top = AppTheme.spacing.spacing12),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
        ) {
            mode.greatFor().forEach { line ->
                Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10)) {
                    Icon(
                        vectorResource(IconsRes.drawable.ic_check),
                        contentDescription = null,
                        modifier = Modifier.padding(top = AppTheme.spacing.spacing02).size(16.dp),
                    )
                    Text(
                        stringResource(line),
                        color = look.muted,
                        style = AppTheme.typography.bodyMediumMedium,
                    )
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Text(
            stringResource(mode.needsRes()),
            color = look.muted,
            style = AppTheme.typography.labelMedium,
            modifier = Modifier.padding(top = AppTheme.spacing.spacing20),
        )
    }
}
