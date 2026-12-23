package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_palette_outlined
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.cd_custom_color
import com.church.presenter.churchpresentermobile.strings.swatch_background
import com.church.presenter.churchpresentermobile.strings.swatch_text
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.viewmodel.AnnouncementForm
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/** Widened for the UI tests, which press a swatch by the color it carries. */
internal val TEXT_SWATCHES = listOf("#FFFFFF", "#F5C518", "#22C55E")
internal val BG_SWATCHES = listOf("#000000", "#1E3A8A", "#7F1D1D")

/** The text color and the background color, each from a few swatches or the picker. */
@Composable
internal fun ColorFields(
    form: AnnouncementForm,
    onUpdate: ((AnnouncementForm) -> AnnouncementForm) -> Unit,
    onOpenPicker: (PickerTarget) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing24)) {
        SwatchGroup(
            stringResource(Res.string.swatch_text),
            TEXT_SWATCHES,
            form.textColor,
            onSelect = { hex -> onUpdate { it.copy(textColor = hex) } },
            onOpenPicker = { onOpenPicker(PickerTarget.TEXT) },
            group = "text",
        )
        SwatchGroup(
            stringResource(Res.string.swatch_background),
            BG_SWATCHES,
            form.backgroundColor,
            onSelect = { hex -> onUpdate { it.copy(backgroundColor = hex) } },
            onOpenPicker = { onOpenPicker(PickerTarget.BACKGROUND) },
            group = "background",
        )
    }
}

@Composable
private fun SwatchGroup(
    label: String,
    swatches: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    onOpenPicker: () -> Unit,
    group: String,
) {
    val colors = LocalAppColors.current
    val isCustom = swatches.none { it.equals(selected, ignoreCase = true) }
    Column {
        Overline(label)
        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10)) {
            swatches.forEach { hex ->
                val isSel = selected.equals(hex, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(AppTheme.shapes.radius12)
                        .background(parseHex(hex))
                        .border(
                            width = if (isSel) 2.dp else 1.dp,
                            color = if (isSel) colors.accent else colors.border,
                            shape = AppTheme.shapes.radius12,
                        )
                        .testTag(UiTags.announceSwatch(group, hex))
                        .clickable { onSelect(hex) },
                )
            }
            // Custom color picker — shows the current custom color when active
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(AppTheme.shapes.radius12)
                    .background(if (isCustom) parseHex(selected) else colors.inputBg)
                    .border(
                        width = if (isCustom) 2.dp else 1.dp,
                        color = if (isCustom) colors.accent else colors.border,
                        shape = AppTheme.shapes.radius12,
                    )
                    .testTag(UiTags.announceCustomSwatch(group))
                    .clickable(onClick = onOpenPicker),
                contentAlignment = Alignment.Center,
            ) {
                if (!isCustom) {
                    Icon(
                        vectorResource(IconsRes.drawable.ic_palette_outlined),
                        contentDescription = stringResource(Res.string.cd_custom_color),
                        tint = colors.muted,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}
