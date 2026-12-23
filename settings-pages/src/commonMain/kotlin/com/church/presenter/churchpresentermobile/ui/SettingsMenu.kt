package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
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
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.surface.HorizontalDivider
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_arrow_right
import com.church.presenter.churchpresentermobile.icons.ic_mail_outline_outlined
import com.church.presenter.churchpresentermobile.icons.ic_star_outline_outlined
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.mode_section_title
import com.church.presenter.churchpresentermobile.strings.more_contact_subtitle
import com.church.presenter.churchpresentermobile.strings.more_contact_title
import com.church.presenter.churchpresentermobile.strings.more_rate_subtitle
import com.church.presenter.churchpresentermobile.strings.more_rate_title
import com.church.presenter.churchpresentermobile.strings.settings_connection_tap_to_fix
import com.church.presenter.churchpresentermobile.strings.settings_done
import com.church.presenter.churchpresentermobile.strings.settings_title
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.viewmodel.StatusUiState
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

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
    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(colors.surface)
            .statusBarsPadding()
            .verticalScrollbar(scroll)
            .verticalScroll(scroll)
            .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing20),
    ) {
        MenuTitle(
            onDone = onDone,
            modifier = Modifier.padding(
                start = AppTheme.spacing.spacing08,
                end = AppTheme.spacing.spacing04,
                top = AppTheme.spacing.spacing04,
                bottom = AppTheme.spacing.spacing20,
            ),
        )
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

/** What a menu row says: a page's name, or a link's. */
internal class MenuRowLabels(val title: StringResource, val subtitle: StringResource, val icon: DrawableResource)

private fun SettingsSection.rowLabels() = MenuRowLabels(title, subtitle, icon)

/** A row of the menu with no page behind it: it leaves Settings. */
internal class MenuLink(
    val labels: MenuRowLabels,
    val tag: String,
    /** The page it is listed above, or null for a place of its own under them all. */
    val above: SettingsSection?,
    val onOpen: () -> Unit,
)

/** The menu's links, in every mode. [onRate] is null where there is no store to rate the app in. */
internal fun menuLinks(onContact: () -> Unit, onRate: (() -> Unit)?): List<MenuLink> = listOfNotNull(
    MenuLink(
        MenuRowLabels(
            Res.string.more_contact_title,
            Res.string.more_contact_subtitle,
            IconsRes.drawable.ic_mail_outline_outlined,
        ),
        UiTags.SETTINGS_CONTACT_ROW,
        SettingsSection.ABOUT,
        onContact,
    ),
    onRate?.let {
        MenuLink(
            MenuRowLabels(
                Res.string.more_rate_title,
                Res.string.more_rate_subtitle,
                IconsRes.drawable.ic_star_outline_outlined,
            ),
            UiTags.SETTINGS_RATE,
            above = null,
            it,
        )
    },
)

@Composable
private fun RailLink(link: MenuLink, tint: Color) =
    RailRow(link.labels, tint, selected = false, onClick = link.onOpen, modifier = Modifier.testTag(link.tag))

@Composable
private fun LinkRow(link: MenuLink, tint: Color) =
    MenuRow(link.labels, tint, onClick = link.onOpen, modifier = Modifier.testTag(link.tag))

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

@Composable
internal fun SettingsMenu(
    sections: List<SettingsSection>,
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
    Column(
        modifier = modifier
            .statusBarsPadding()
            .verticalScrollbar(scroll)
            .verticalScroll(scroll)
            .padding(
                start = AppTheme.spacing.spacing20,
                end = AppTheme.spacing.spacing20,
                top = AppTheme.spacing.spacing04,
                bottom = AppTheme.spacing.spacing32,
            ),
    ) {
        MenuTitle(
            onDone = onDone,
            modifier = Modifier.padding(
                start = AppTheme.spacing.spacing02,
                end = AppTheme.spacing.spacing02,
                bottom = AppTheme.spacing.spacing20,
            ),
        )
        MenuTop(sections, appMode, status, address, onSelect, modeSelected = false)
        groupsOf(sections).forEach { (group, rows) ->
            Eyebrow(
                stringResource(group.label),
                colors.muted,
                modifier = Modifier.padding(
                    start = AppTheme.spacing.spacing06,
                    end = AppTheme.spacing.spacing06,
                    top = AppTheme.spacing.spacing24,
                    bottom = AppTheme.spacing.spacing08,
                ),
            )
            LookCard(padding = PaddingValues(0.dp)) {
                rows.forEachIndexed { index, section ->
                    if (index > 0) HorizontalDivider()
                    links.filter { it.above == section }.forEach { link ->
                        LinkRow(link, colors.groupTint(group, appMode))
                        HorizontalDivider()
                    }
                    MenuRow(
                        labels = section.rowLabels(),
                        tint = colors.groupTint(group, appMode),
                        onClick = { onSelect(section) },
                        modifier = Modifier.testTag(UiTags.settingsSection(section.name)),
                    )
                }
            }
        }
        links.filter { it.above == null }.forEach { link ->
            Box(Modifier.padding(top = AppTheme.spacing.spacing24)) {
                LookCard(padding = PaddingValues(0.dp)) { LinkRow(link, colors.amber) }
            }
        }
    }
}

@Composable
private fun MenuTitle(onDone: () -> Unit, modifier: Modifier) {
    val colors = LocalAppColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            stringResource(Res.string.settings_title),
            color = colors.text,
            style = AppTheme.typography.displayMedium,
        )
        StandardButton(
            text = stringResource(Res.string.settings_done),
            onClick = onDone,
            modifier = Modifier.testTag(UiTags.SETTINGS_CANCEL),
            hierarchy = ButtonHierarchy.Tertiary,
        )
    }
}

@Composable
private fun MenuTop(
    sections: List<SettingsSection>,
    appMode: AppMode,
    status: StatusUiState?,
    address: String,
    onSelect: (SettingsSection) -> Unit,
    modeSelected: Boolean,
) {
    if (SettingsSection.MODE in sections) {
        ModeRow(
            appMode = appMode,
            selected = modeSelected,
            onClick = { onSelect(SettingsSection.MODE) },
            modifier = Modifier.testTag(UiTags.settingsSection(SettingsSection.MODE.name)),
        )
    }
    if (status != null) {
        Box(Modifier.padding(top = AppTheme.spacing.spacing10)) {
            ConnectionLine(status = status, address = address, onClick = { onSelect(SettingsSection.SERVER) })
        }
    }
}

@Composable
private fun ModeRow(appMode: AppMode, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = LocalAppColors.current
    val tint = colors.modeTint(appMode)
    val shape = AppTheme.shapes.radius16
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (selected) Modifier.halo(tint.copy(alpha = 0.14f), 16.dp, 3.dp) else Modifier)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(tint.copy(alpha = if (selected) 0.16f else 0.13f), tint.copy(alpha = 0.04f)),
                ),
            )
            .border(if (selected) 1.5.dp else 1.dp, if (selected) tint else tint.copy(alpha = 0.45f), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
    ) {
        IconTile(
            vectorResource(appMode.icon()),
            tint,
            size = 42.dp,
            radius = AppTheme.radius.radius12,
            iconSize = 22.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
            Eyebrow(stringResource(Res.string.mode_section_title), tint)
            Text(
                stringResource(appMode.titleRes()),
                color = colors.text,
                style = AppTheme.typography.titleSmall,
                modifier = Modifier.padding(top = AppTheme.spacing.spacing06),
            )
        }
        Icon(
            vectorResource(IconsRes.drawable.ic_keyboard_arrow_right),
            contentDescription = null,
            tint = colors.muted,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun MenuRow(labels: MenuRowLabels, tint: Color, onClick: () -> Unit, modifier: Modifier) {
    val colors = LocalAppColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
    ) {
        IconTile(vectorResource(labels.icon), tint, size = 32.dp, radius = AppTheme.radius.radius08, iconSize = 17.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(labels.title), color = colors.text, style = AppTheme.typography.bodyLargeSemiBold)
            Text(
                stringResource(labels.subtitle),
                color = colors.muted,
                style = AppTheme.typography.caption,
                modifier = Modifier.padding(top = AppTheme.spacing.spacing02),
            )
        }
        Icon(
            vectorResource(IconsRes.drawable.ic_keyboard_arrow_right),
            contentDescription = null,
            tint = colors.muted,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
internal fun ConnectionLine(
    status: StatusUiState,
    address: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = LocalAppColors.current
    val summary = connectionSummary(status)
    val tone = colors.toneColor(summary.tone)
    val shape = AppTheme.shapes.radius16
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(tone.copy(alpha = 0.1f))
            .border(1.dp, tone.copy(alpha = 0.35f), shape)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .testTag(UiTags.SETTINGS_CONNECTION)
            .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
    ) {
        StatusDot(tone)
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(summary.label), color = tone, style = AppTheme.typography.labelLarge)
            Text(
                text = if (summary.tone == ConnectionTone.BAD) {
                    stringResource(Res.string.settings_connection_tap_to_fix, address)
                } else {
                    address
                },
                color = colors.muted,
                style = AppTheme.typography.labelSmall,
                modifier = Modifier.padding(top = AppTheme.spacing.spacing04),
            )
        }
    }
}
