package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.background
import com.church.presenter.churchpresentermobile.composables.surface.VerticalDivider
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_menu
import org.jetbrains.compose.resources.vectorResource
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.app_title
import com.church.presenter.churchpresentermobile.strings.cd_schedule
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppTab
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import org.jetbrains.compose.resources.stringResource

/**
 * The tablet's side navigation rail — the same tabs [BottomTabBar] shows, moved
 * off the bottom edge and given room for their labels.
 *
 * Above the tabs sits the brand mark, which the bottom strip has nowhere to put:
 * on a tablet the app is one window among several, so it has to say whose window
 * it is.
 *
 * Draws from the same [tabSpecs] as the bottom strip and carries the same
 * [UiTags.tab] tags, so a test names a tab the same way in either layout. Only
 * one of the two is ever composed — see [usesNavRail].
 */
/**
 * @param onMenu Opens the schedule drawer. Drawn as the hamburger at the rail's
 *   top-left — the window's corner, where a phone has it too — rather than in
 *   each pane's header, so it is in one place whichever tab is open.
 */
@Composable
fun NavRail(
    selectedTab: AppTab,
    onTabSelected: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
    tabs: List<AppTab> = AppTab.forMode(AppMode.REMOTE),
    onMenu: (() -> Unit)? = null,
) {
    val colors = LocalAppColors.current
    // Preserve the caller's order rather than tabSpecs' declaration order, so the
    // rail reads the way AppTab.forMode arranged it.
    val visibleSpecs = tabs.mapNotNull { tab -> tabSpecs.firstOrNull { it.tab == tab } }

    Row(modifier = modifier.fillMaxHeight().width(NavRailWidth)) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                // A touch lifted off the background, as in the design — surface is
                // translucent white over it in dark, a tinted card in light.
                .background(colors.surface)
                // Both insets, because the rail spans the full height: the status
                // bar at the top and, on gesture navigation, the home indicator at
                // the bottom — which the bottom strip used to keep clear on its own.
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing24),
        ) {
            if (onMenu != null) {
                IconButton(
                    icon = vectorResource(IconsRes.drawable.ic_menu),
                    contentDescription = stringResource(Res.string.cd_schedule),
                    onClick = onMenu,
                    modifier = Modifier.padding(bottom = AppTheme.spacing.spacing12).testTag(UiTags.HEADER_MENU),
                )
            }
            BrandMark(modifier = Modifier.padding(
                start = AppTheme.spacing.spacing10,
                end = AppTheme.spacing.spacing10,
                bottom = AppTheme.spacing.spacing24,
            ))

            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing04)) {
                visibleSpecs.forEach { spec ->
                    NavRailItem(
                        spec = spec,
                        active = spec.tab == selectedTab,
                        onClick = { onTabSelected(spec.tab) },
                    )
                }
            }
        }
        // Hairline against the content, matching the bottom strip's top hairline.
        VerticalDivider(fullHeight = true)
    }
}

/** Cross + wordmark, stacked the way the design's rail header stacks them. */
@Composable
private fun BrandMark(modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    Row(
        modifier = modifier.testTag(UiTags.NAV_RAIL_BRAND),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
    ) {
        CrossIcon(
            brush = SolidColor(colors.accent),
            modifier = Modifier.size(width = 18.dp, height = 36.dp),
        )
        // Allowed to wrap: the rail's width is fixed and a longer localised name
        // has to go somewhere, and two lines of wordmark beats one ellipsised.
        Text(
            text = stringResource(Res.string.app_title),
            color = colors.text,
            style = AppTheme.typography.labelLarge,
        )
    }
}

@Composable
private fun NavRailItem(spec: TabSpec, active: Boolean, onClick: () -> Unit) {
    val colors = LocalAppColors.current
    val label = stringResource(spec.label)
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) colors.accentTint else Color.Transparent)
            .testTag(UiTags.tab(spec.tab))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = AppTheme.spacing.spacing16),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing16),
    ) {
        Icon(
            imageVector = vectorResource(spec.icon),
            contentDescription = label,
            tint = if (active) colors.accent else colors.muted,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = if (active) AppTheme.typography.labelLarge else AppTheme.typography.labelLargeMedium,
            color = if (active) colors.accent else colors.secondary,
        )
    }
}
