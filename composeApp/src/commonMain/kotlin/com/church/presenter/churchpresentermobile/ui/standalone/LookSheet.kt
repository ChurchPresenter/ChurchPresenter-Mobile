package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.ui.unit.sp
import churchpresentermobile.composeapp.generated.resources.Res
import churchpresentermobile.composeapp.generated.resources.standalone_accent_colour
import churchpresentermobile.composeapp.generated.resources.standalone_brand_line
import churchpresentermobile.composeapp.generated.resources.standalone_brand_line_hint
import churchpresentermobile.composeapp.generated.resources.standalone_font
import churchpresentermobile.composeapp.generated.resources.standalone_font_sans
import churchpresentermobile.composeapp.generated.resources.standalone_align
import churchpresentermobile.composeapp.generated.resources.standalone_align_center
import churchpresentermobile.composeapp.generated.resources.standalone_align_left
import churchpresentermobile.composeapp.generated.resources.standalone_align_right
import churchpresentermobile.composeapp.generated.resources.standalone_valign
import churchpresentermobile.composeapp.generated.resources.standalone_valign_bottom
import churchpresentermobile.composeapp.generated.resources.standalone_valign_middle
import churchpresentermobile.composeapp.generated.resources.standalone_valign_top
import churchpresentermobile.composeapp.generated.resources.standalone_font_serif
import churchpresentermobile.composeapp.generated.resources.standalone_gradient_bottom
import churchpresentermobile.composeapp.generated.resources.standalone_gradient_top
import churchpresentermobile.composeapp.generated.resources.standalone_look
import churchpresentermobile.composeapp.generated.resources.standalone_autofit
import churchpresentermobile.composeapp.generated.resources.standalone_autofit_hint
import churchpresentermobile.composeapp.generated.resources.standalone_ignore_breaks
import churchpresentermobile.composeapp.generated.resources.standalone_ignore_breaks_hint
import churchpresentermobile.composeapp.generated.resources.standalone_size_large
import churchpresentermobile.composeapp.generated.resources.standalone_size_medium
import churchpresentermobile.composeapp.generated.resources.standalone_size_small
import churchpresentermobile.composeapp.generated.resources.standalone_reference_size
import churchpresentermobile.composeapp.generated.resources.standalone_text_size
import churchpresentermobile.composeapp.generated.resources.standalone_margin
import churchpresentermobile.composeapp.generated.resources.standalone_margin_medium
import churchpresentermobile.composeapp.generated.resources.standalone_margin_thick
import churchpresentermobile.composeapp.generated.resources.standalone_margin_thin
import churchpresentermobile.composeapp.generated.resources.standalone_look_reset
import churchpresentermobile.composeapp.generated.resources.standalone_show_reference
import churchpresentermobile.composeapp.generated.resources.standalone_show_reference_bible
import churchpresentermobile.composeapp.generated.resources.standalone_show_reference_hint
import churchpresentermobile.composeapp.generated.resources.standalone_show_reference_other
import churchpresentermobile.composeapp.generated.resources.standalone_show_reference_songs
import churchpresentermobile.composeapp.generated.resources.standalone_show_chords
import churchpresentermobile.composeapp.generated.resources.standalone_show_chords_hint
import churchpresentermobile.composeapp.generated.resources.standalone_show_clock
import churchpresentermobile.composeapp.generated.resources.standalone_themes
import churchpresentermobile.composeapp.generated.resources.standalone_themes_saved
import churchpresentermobile.composeapp.generated.resources.standalone_theme_save
import churchpresentermobile.composeapp.generated.resources.standalone_theme_save_action
import churchpresentermobile.composeapp.generated.resources.standalone_theme_name
import churchpresentermobile.composeapp.generated.resources.standalone_theme_delete
import churchpresentermobile.composeapp.generated.resources.standalone_text_colour
import com.church.presenter.churchpresentermobile.model.SlideFont
import com.church.presenter.churchpresentermobile.model.SlideTheme
import com.church.presenter.churchpresentermobile.model.SlideTextAlign
import com.church.presenter.churchpresentermobile.model.SlideReferenceSize
import com.church.presenter.churchpresentermobile.model.SlideTextSize
import com.church.presenter.churchpresentermobile.model.SlideMargin
import com.church.presenter.churchpresentermobile.model.NamedTheme
import com.church.presenter.churchpresentermobile.model.SlideVerticalAlign
import com.church.presenter.churchpresentermobile.ui.OverlineRow
import com.church.presenter.churchpresentermobile.ui.SegmentedControl
import com.church.presenter.churchpresentermobile.ui.SettingsField
import com.church.presenter.churchpresentermobile.ui.theme.AppDimens
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import org.jetbrains.compose.resources.stringResource

/**
 * Everything about how the audience screen looks.
 *
 * A sheet rather than more rows on the Present tab: that tab is the live surface during a
 * service, and Next, Blank and Live must not move further down the screen because someone once
 * wanted to change a colour.
 *
 * Every control writes straight through — the theme rides inside each slide, so the phone's own
 * output, an attached screen and any browser on the hosted page all follow the same edit without
 * being told separately. There is no Apply, and no preview to keep in step with.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun LookSheet(
    theme: SlideTheme,
    onThemeChange: ((SlideTheme) -> SlideTheme) -> Unit,
    showChords: Boolean,
    onShowChordsChange: (Boolean) -> Unit,
    textSize: SlideTextSize,
    onTextSizeChange: (SlideTextSize) -> Unit,
    presets: List<NamedTheme>,
    savedThemes: List<NamedTheme>,
    onApplyTheme: (NamedTheme) -> Unit,
    onSaveTheme: (String) -> Unit,
    onDeleteTheme: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalAppColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.sheetBackground,
    ) {
        LookSheetContent(
            theme = theme,
            onThemeChange = onThemeChange,
            showChords = showChords,
            onShowChordsChange = onShowChordsChange,
            textSize = textSize,
            onTextSizeChange = onTextSizeChange,
            presets = presets,
            savedThemes = savedThemes,
            onApplyTheme = onApplyTheme,
            onSaveTheme = onSaveTheme,
            onDeleteTheme = onDeleteTheme,
        )
    }
}

/**
 * Everything the look sheet holds, without the sheet around it.
 *
 * `internal` and separate so the controls can be exercised directly: a
 * `ModalBottomSheet` brings a scrim and a spring animation that say nothing
 * about what a switch does to the audience screen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LookSheetContent(
    theme: SlideTheme,
    onThemeChange: ((SlideTheme) -> SlideTheme) -> Unit,
    showChords: Boolean,
    onShowChordsChange: (Boolean) -> Unit,
    textSize: SlideTextSize,
    onTextSizeChange: (SlideTextSize) -> Unit,
    presets: List<NamedTheme>,
    savedThemes: List<NamedTheme>,
    onApplyTheme: (NamedTheme) -> Unit,
    onSaveTheme: (String) -> Unit,
    onDeleteTheme: (String) -> Unit,
) {
    var namingTheme by remember { mutableStateOf(false) }
    var themeName by remember { mutableStateOf("") }
    val colors = LocalAppColors.current

    run {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppDimens.space20, vertical = AppDimens.space8),
            verticalArrangement = Arrangement.spacedBy(AppDimens.space12),
        ) {
            Text(
                text = stringResource(Res.string.standalone_look),
                color = colors.text,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )

            // A whole look in one tap. Setting up on a Sunday morning should not
            // mean assembling a readable screen out of six colour fields.
            OverlineRow(stringResource(Res.string.standalone_themes))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(AppDimens.space8)) {
                presets.forEach { preset ->
                    ThemeChip(
                        name = preset.name,
                        onClick = { onApplyTheme(preset) },
                        modifier = Modifier.testTag(LookTags.preset(preset.name)),
                    )
                }
            }

            if (savedThemes.isNotEmpty()) {
                OverlineRow(stringResource(Res.string.standalone_themes_saved))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(AppDimens.space8)) {
                    savedThemes.forEach { saved ->
                        ThemeChip(
                            name = saved.name,
                            onClick = { onApplyTheme(saved) },
                            onDelete = { onDeleteTheme(saved.name) },
                            modifier = Modifier.testTag(LookTags.savedTheme(saved.name)),
                            deleteModifier = Modifier.testTag(LookTags.deleteTheme(saved.name)),
                        )
                    }
                }
            }

            if (namingTheme) {
                SettingsField(
                    label = stringResource(Res.string.standalone_theme_name),
                    modifier = Modifier.testTag(LookTags.THEME_NAME),
                    value = themeName,
                    onValueChange = { themeName = it },
                    placeholder = "",
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Done,
                )
                Text(
                    text = stringResource(Res.string.standalone_theme_save_action),
                    color = colors.accent,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .testTag(LookTags.THEME_SAVE_CONFIRM)
                        .clickable {
                            onSaveTheme(themeName)
                            themeName = ""
                            namingTheme = false
                        },
                )
            } else {
                Text(
                    text = stringResource(Res.string.standalone_theme_save),
                    color = colors.accent,
                    fontSize = 13.sp,
                    modifier = Modifier.testTag(LookTags.THEME_SAVE).clickable { namingTheme = true },
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(AppDimens.space8)) {
                ColorField(
                    label = stringResource(Res.string.standalone_gradient_top),
                    value = theme.gradientTop,
                    onValueChange = { hex -> onThemeChange { it.copy(gradientTop = hex) } },
                    modifier = Modifier.weight(1f),
                    tag = LookTags.GRADIENT_TOP,
                )
                ColorField(
                    label = stringResource(Res.string.standalone_gradient_bottom),
                    value = theme.gradientBottom,
                    onValueChange = { hex -> onThemeChange { it.copy(gradientBottom = hex) } },
                    modifier = Modifier.weight(1f),
                    tag = LookTags.GRADIENT_BOTTOM,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(AppDimens.space8)) {
                ColorField(
                    label = stringResource(Res.string.standalone_text_colour),
                    value = theme.textColor,
                    onValueChange = { hex -> onThemeChange { it.copy(textColor = hex) } },
                    modifier = Modifier.weight(1f),
                    tag = LookTags.TEXT_COLOUR,
                )
                ColorField(
                    label = stringResource(Res.string.standalone_accent_colour),
                    value = theme.accentColor,
                    onValueChange = { hex -> onThemeChange { it.copy(accentColor = hex) } },
                    modifier = Modifier.weight(1f),
                    tag = LookTags.ACCENT_COLOUR,
                )
            }

            OverlineRow(stringResource(Res.string.standalone_text_size))
            SegmentedControl(
                options = listOf(
                    stringResource(Res.string.standalone_size_small),
                    stringResource(Res.string.standalone_size_medium),
                    stringResource(Res.string.standalone_size_large),
                ),
                selectedIndex = TEXT_SIZES.indexOf(textSize).coerceAtLeast(0),
                onSelect = { index -> onTextSizeChange(TEXT_SIZES[index]) },
                optionTag = { LookTags.textSize(it) },
            )

            OverlineRow(stringResource(Res.string.standalone_reference_size))
            SegmentedControl(
                options = listOf(
                    stringResource(Res.string.standalone_size_small),
                    stringResource(Res.string.standalone_size_medium),
                    stringResource(Res.string.standalone_size_large),
                ),
                selectedIndex = REFERENCE_SIZES.indexOf(theme.referenceSize).coerceAtLeast(0),
                onSelect = { index -> onThemeChange { it.copy(referenceSize = REFERENCE_SIZES[index]) } },
                optionTag = { LookTags.referenceSize(it) },
            )

            OverlineRow(stringResource(Res.string.standalone_font))
            SegmentedControl(
                options = listOf(
                    stringResource(Res.string.standalone_font_serif),
                    stringResource(Res.string.standalone_font_sans),
                ),
                selectedIndex = FONTS.indexOf(theme.font).coerceAtLeast(0),
                onSelect = { index -> onThemeChange { it.copy(font = FONTS[index]) } },
                optionTag = { LookTags.font(it) },
            )

            OverlineRow(stringResource(Res.string.standalone_align))
            SegmentedControl(
                options = listOf(
                    stringResource(Res.string.standalone_align_left),
                    stringResource(Res.string.standalone_align_center),
                    stringResource(Res.string.standalone_align_right),
                ),
                selectedIndex = TEXT_ALIGNS.indexOf(theme.textAlign).coerceAtLeast(0),
                onSelect = { index -> onThemeChange { it.copy(textAlign = TEXT_ALIGNS[index]) } },
                optionTag = { LookTags.align(it) },
            )

            OverlineRow(stringResource(Res.string.standalone_margin))
            SegmentedControl(
                options = listOf(
                    stringResource(Res.string.standalone_margin_thin),
                    stringResource(Res.string.standalone_margin_medium),
                    stringResource(Res.string.standalone_margin_thick),
                ),
                selectedIndex = MARGINS.indexOf(theme.margin).coerceAtLeast(0),
                onSelect = { index -> onThemeChange { it.copy(margin = MARGINS[index]) } },
                optionTag = { LookTags.margin(it) },
            )

            OverlineRow(stringResource(Res.string.standalone_valign))
            SegmentedControl(
                options = listOf(
                    stringResource(Res.string.standalone_valign_top),
                    stringResource(Res.string.standalone_valign_middle),
                    stringResource(Res.string.standalone_valign_bottom),
                ),
                selectedIndex = VERTICAL_ALIGNS.indexOf(theme.verticalAlign).coerceAtLeast(0),
                onSelect = { index -> onThemeChange { it.copy(verticalAlign = VERTICAL_ALIGNS[index]) } },
                optionTag = { LookTags.verticalAlign(it) },
            )

            SettingsField(
                modifier = Modifier.testTag(LookTags.BRAND_LINE),
                label = stringResource(Res.string.standalone_brand_line),
                value = theme.brandLine.orEmpty(),
                onValueChange = { typed ->
                    // Blank means "no corner line" rather than an empty one taking up space.
                    onThemeChange { it.copy(brandLine = typed.takeIf { line -> line.isNotBlank() }) }
                },
                placeholder = stringResource(Res.string.standalone_brand_line_hint),
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Done,
            )

            // Asked separately: a church that wants no heading over a hymn
            // usually still wants the chapter and verse over scripture.
            ToggleRow(
                label = stringResource(Res.string.standalone_show_reference_songs),
                tag = LookTags.SHOW_SONG_REFERENCE,
                hint = stringResource(Res.string.standalone_show_reference_hint),
                checked = theme.showSongReference,
                onCheckedChange = { on -> onThemeChange { it.copy(showSongReference = on) } },
            )

            ToggleRow(
                label = stringResource(Res.string.standalone_show_reference_bible),
                tag = LookTags.SHOW_BIBLE_REFERENCE,
                checked = theme.showBibleReference,
                onCheckedChange = { on -> onThemeChange { it.copy(showBibleReference = on) } },
            )

            ToggleRow(
                label = stringResource(Res.string.standalone_show_reference_other),
                tag = LookTags.SHOW_OTHER_REFERENCE,
                checked = theme.showOtherReference,
                onCheckedChange = { on -> onThemeChange { it.copy(showOtherReference = on) } },
            )

            ToggleRow(
                label = stringResource(Res.string.standalone_show_clock),
                tag = LookTags.SHOW_CLOCK,
                checked = theme.showClock,
                onCheckedChange = { on -> onThemeChange { it.copy(showClock = on) } },
            )

            // Part of the theme, so one switch reaches the phone, an attached
            // screen and any browser watching — the theme rides inside every
            // slide, so none of them has to be told separately.
            ToggleRow(
                label = stringResource(Res.string.standalone_autofit),
                tag = LookTags.AUTO_FIT,
                hint = stringResource(Res.string.standalone_autofit_hint),
                checked = theme.autoFitText,
                onCheckedChange = { on -> onThemeChange { it.copy(autoFitText = on) } },
            )

            ToggleRow(
                label = stringResource(Res.string.standalone_ignore_breaks),
                tag = LookTags.IGNORE_BREAKS,
                hint = stringResource(Res.string.standalone_ignore_breaks_hint),
                checked = theme.ignoreLineBreaks,
                onCheckedChange = { on -> onThemeChange { it.copy(ignoreLineBreaks = on) } },
            )

            ToggleRow(
                label = stringResource(Res.string.standalone_show_chords),
                tag = LookTags.SHOW_CHORDS,
                hint = stringResource(Res.string.standalone_show_chords_hint),
                checked = showChords,
                onCheckedChange = onShowChordsChange,
            )

            Text(
                text = stringResource(Res.string.standalone_look_reset),
                color = colors.accent,
                fontSize = 13.sp,
                modifier = Modifier
                    .padding(top = AppDimens.space8)
                    .testTag(LookTags.RESET)
                    .clickable { onThemeChange { SlideTheme() } },
            )

            Box(Modifier.padding(bottom = AppDimens.space16))
        }
    }
}

/** A named look. Tapping adopts it; the cross removes a saved one. */
@Composable
private fun ThemeChip(
    name: String,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    deleteModifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    Row(
        modifier = modifier
            .padding(bottom = AppDimens.space8)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(text = name, color = colors.text, fontSize = 13.sp)
        if (onDelete != null) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = stringResource(Res.string.standalone_theme_delete),
                tint = colors.muted,
                modifier = deleteModifier.size(14.dp).clickable(onClick = onDelete),
            )
        }
    }
}

/** A label, an optional line saying what it does, and the switch. */
@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    hint: String? = null,
    tag: String? = null,
) {
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f)) {
            Text(text = label, color = colors.text, fontSize = 14.sp)
            hint?.let { Text(text = it, color = colors.muted, fontSize = 11.sp, lineHeight = 15.sp) }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = tag?.let { Modifier.testTag(it) } ?: Modifier,
        )
    }
}

private val FONTS = listOf(SlideFont.SERIF, SlideFont.SANS)

/** Option order for the alignment controls — must match their labels. */
private val TEXT_ALIGNS = listOf(SlideTextAlign.LEFT, SlideTextAlign.CENTER, SlideTextAlign.RIGHT)
private val VERTICAL_ALIGNS =
    listOf(SlideVerticalAlign.TOP, SlideVerticalAlign.MIDDLE, SlideVerticalAlign.BOTTOM)

/** Option order for the margin control — must match its labels. */
private val MARGINS = listOf(SlideMargin.THIN, SlideMargin.MEDIUM, SlideMargin.THICK)

/** Option order for the text-size control — must match its labels. */
private val TEXT_SIZES =
    listOf(SlideTextSize.SMALL, SlideTextSize.MEDIUM, SlideTextSize.LARGE)

/** Option order for the reference-size control — must match its labels. */
private val REFERENCE_SIZES =
    listOf(SlideReferenceSize.SMALL, SlideReferenceSize.MEDIUM, SlideReferenceSize.LARGE)

/**
 * Names the look sheet's controls for a UI test.
 *
 * Every label here is a `stringResource`, which renders empty in the wasmJs test
 * runtime — five segmented controls and seven switches would be
 * indistinguishable without these.
 */
internal object LookTags {
    const val THEME_NAME = "look:themeName"
    const val THEME_SAVE = "look:themeSave"
    const val THEME_SAVE_CONFIRM = "look:themeSave:confirm"
    const val GRADIENT_TOP = "look:gradientTop"
    const val GRADIENT_BOTTOM = "look:gradientBottom"
    const val TEXT_COLOUR = "look:textColour"
    const val ACCENT_COLOUR = "look:accentColour"
    const val BRAND_LINE = "look:brandLine"
    const val SHOW_SONG_REFERENCE = "look:showSongReference"
    const val SHOW_BIBLE_REFERENCE = "look:showBibleReference"
    const val SHOW_OTHER_REFERENCE = "look:showOtherReference"
    const val SHOW_CLOCK = "look:showClock"
    const val AUTO_FIT = "look:autoFit"
    const val IGNORE_BREAKS = "look:ignoreBreaks"
    const val SHOW_CHORDS = "look:showChords"
    const val RESET = "look:reset"

    fun preset(name: String) = "look:preset:$name"

    fun savedTheme(name: String) = "look:saved:$name"

    fun deleteTheme(name: String) = "look:saved:$name:delete"

    fun textSize(index: Int) = "look:textSize:$index"

    fun referenceSize(index: Int) = "look:referenceSize:$index"

    fun font(index: Int) = "look:font:$index"

    fun align(index: Int) = "look:align:$index"

    fun margin(index: Int) = "look:margin:$index"

    fun verticalAlign(index: Int) = "look:valign:$index"
}
