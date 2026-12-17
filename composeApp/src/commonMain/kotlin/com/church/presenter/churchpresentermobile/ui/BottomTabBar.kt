package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.background
import com.church.presenter.churchpresentermobile.composables.surface.HorizontalDivider
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppTab
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * Persistent bottom navigation bar for the redesign.
 *
 * Height 72 + a 1px top hairline. The active tab's icon sits in an accent-tinted
 * rounded pill (radius 14) with an accent 10/600 label; inactive tabs show a
 * dim icon + 10/500 label.
 */
@Composable
fun BottomTabBar(
    selectedTab: AppTab,
    onTabSelected: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
    tabs: List<AppTab> = AppTab.forMode(AppMode.REMOTE),
) {
    val colors = LocalAppColors.current
    val barBg = if (colors.isDark) colors.background else colors.surface
    // Preserve the caller's order rather than the declaration order of tabSpecs,
    // so the strip reads the way AppTab.forMode arranged it.
    val visibleSpecs = tabs.mapNotNull { tab -> tabSpecs.firstOrNull { it.tab == tab } }

    Column(modifier = modifier.fillMaxWidth().background(barBg)) {
        // Top hairline
        HorizontalDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(AppTheme.sizes.size72),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            visibleSpecs.forEach { spec ->
                val active = spec.tab == selectedTab
                val contentColor = if (active) colors.accent else colors.dim
                val label = stringResource(spec.label)
                val labelStyle = AppTheme.typography.labelSmall
                val interaction = remember { MutableInteractionSource() }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .testTag(UiTags.tab(spec.tab))
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                        ) { onTabSelected(spec.tab) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .background(
                                color = if (active) {
                                    colors.accentTint
                                } else {
                                    androidx.compose.ui.graphics.Color.Transparent
                                },
                                shape = RoundedCornerShape(14.dp)
                            )
                            .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing06),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = vectorResource(spec.icon),
                            contentDescription = label,
                            tint = contentColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    // One line whatever the word: "Announcements" and most translated
                    // labels are wider than a fifth of a phone, and wrapping broke them
                    // mid-word and pushed the icon out of line with its neighbours.
                    Text(
                        text = label,
                        style = labelStyle,
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = labelStyle.fontSize * LABEL_MIN_SCALE,
                            maxFontSize = labelStyle.fontSize,
                            stepSize = 0.25.sp,
                        ),
                        maxLines = 1,
                        color = contentColor,
                        modifier = Modifier.padding(top = AppTheme.spacing.spacing06),
                    )
                }
            }
        }
    }
}

/** How far a tab label may shrink to stay on one line, as a fraction of its style's size. */
private const val LABEL_MIN_SCALE = 0.7f
