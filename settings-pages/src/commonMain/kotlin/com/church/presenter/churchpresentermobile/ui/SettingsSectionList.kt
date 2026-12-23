package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.viewmodel.StatusUiState
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/** The menu as a tablet shows it: a column beside the page it opens. */
@Composable
internal fun SettingsSectionList(
    sections: List<SettingsSection>,
    current: SettingsSection,
    appMode: AppMode,
    onSelect: (SettingsSection) -> Unit,
    onDone: () -> Unit,
    status: StatusUiState?,
    address: String,
    modifier: Modifier = Modifier,
    links: List<MenuLink> = emptyList(),
) {
    val colors = LocalAppColors.current
    val scroll = rememberScrollState()
    Column(modifier = modifier.fillMaxHeight().background(colors.surface).statusBarsPadding()) {
        MenuTitle(onDone)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScrollbar(scroll)
                .verticalScroll(scroll)
                .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing20),
        ) {
            MenuTop(sections, appMode, status, address, onSelect, modeSelected = current == SettingsSection.MODE)
            groupsOf(sections).forEach { (group, rows) ->
                Eyebrow(
                    stringResource(group.label),
                    colors.muted,
                    modifier = Modifier.padding(
                        start = AppTheme.spacing.spacing10,
                        end = AppTheme.spacing.spacing10,
                        top = AppTheme.spacing.spacing20,
                        bottom = AppTheme.spacing.spacing08,
                    ),
                )
                Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing02)) {
                    rows.forEach { section ->
                        links.filter { it.above == section }.forEach { RailLink(it, colors.groupTint(group, appMode)) }
                        RailRow(
                            labels = section.rowLabels(),
                            tint = colors.groupTint(group, appMode),
                            selected = section == current,
                            onClick = { onSelect(section) },
                            modifier = Modifier.testTag(UiTags.settingsSection(section.name)),
                        )
                    }
                }
            }
            Column(Modifier.padding(top = AppTheme.spacing.spacing20)) {
                links.filter { it.above == null }.forEach { RailLink(it, colors.amber) }
            }
        }
    }
}

@Composable
private fun RailLink(link: MenuLink, tint: Color) =
    RailRow(link.labels, tint, selected = false, onClick = link.onOpen, modifier = Modifier.testTag(link.tag))

@Composable
private fun RailRow(
    labels: MenuRowLabels,
    tint: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val colors = LocalAppColors.current
    val shape = AppTheme.shapes.radius12
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) colors.surfaceStrong else Color.Transparent)
            .border(1.dp, if (selected) colors.accent.copy(alpha = 0.45f) else Color.Transparent, shape)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = AppTheme.spacing.spacing10, vertical = AppTheme.spacing.spacing10),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
    ) {
        IconTile(vectorResource(labels.icon), tint, size = 34.dp, radius = AppTheme.radius.radius12, iconSize = 18.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(labels.title), color = colors.text, style = AppTheme.typography.labelLarge)
            Text(
                stringResource(labels.subtitle),
                color = colors.muted,
                style = AppTheme.typography.caption,
                modifier = Modifier.padding(top = AppTheme.spacing.spacing04),
            )
        }
    }
}
