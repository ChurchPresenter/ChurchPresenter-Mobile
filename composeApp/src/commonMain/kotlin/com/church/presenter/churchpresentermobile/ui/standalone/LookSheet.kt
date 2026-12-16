package com.church.presenter.churchpresentermobile.ui.standalone

import com.church.presenter.churchpresentermobile.composables.field.TextField
import com.church.presenter.churchpresentermobile.composables.field.ColorField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.church.presenter.churchpresentermobile.composables.button.SegmentedButton
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.model.SegmentedOption
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.sp
import com.church.presenter.churchpresentermobile.composables.selection.ToggleRow
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.standalone_accent_colour
import com.church.presenter.churchpresentermobile.strings.standalone_brand_line
import com.church.presenter.churchpresentermobile.strings.standalone_brand_line_hint
import com.church.presenter.churchpresentermobile.strings.standalone_font
import com.church.presenter.churchpresentermobile.strings.standalone_font_sans
import com.church.presenter.churchpresentermobile.strings.standalone_align
import com.church.presenter.churchpresentermobile.strings.standalone_align_center
import com.church.presenter.churchpresentermobile.strings.standalone_align_left
import com.church.presenter.churchpresentermobile.strings.standalone_align_right
import com.church.presenter.churchpresentermobile.strings.standalone_valign
import com.church.presenter.churchpresentermobile.strings.standalone_valign_bottom
import com.church.presenter.churchpresentermobile.strings.standalone_valign_middle
import com.church.presenter.churchpresentermobile.strings.standalone_valign_top
import com.church.presenter.churchpresentermobile.strings.standalone_font_serif
import com.church.presenter.churchpresentermobile.strings.standalone_gradient_bottom
import com.church.presenter.churchpresentermobile.strings.standalone_gradient_top
import com.church.presenter.churchpresentermobile.strings.standalone_advanced
import com.church.presenter.churchpresentermobile.strings.standalone_autofit
import com.church.presenter.churchpresentermobile.strings.standalone_autofit_hint
import com.church.presenter.churchpresentermobile.strings.standalone_ignore_breaks
import com.church.presenter.churchpresentermobile.strings.standalone_ignore_breaks_hint
import com.church.presenter.churchpresentermobile.strings.standalone_size_large
import com.church.presenter.churchpresentermobile.strings.standalone_size_medium
import com.church.presenter.churchpresentermobile.strings.standalone_size_small
import com.church.presenter.churchpresentermobile.strings.standalone_reference_size
import com.church.presenter.churchpresentermobile.strings.standalone_transition
import com.church.presenter.churchpresentermobile.strings.standalone_transition_fade
import com.church.presenter.churchpresentermobile.strings.standalone_transition_none
import com.church.presenter.churchpresentermobile.strings.standalone_transition_slide
import com.church.presenter.churchpresentermobile.strings.standalone_photo_dim
import com.church.presenter.churchpresentermobile.strings.standalone_dim_none
import com.church.presenter.churchpresentermobile.strings.standalone_dim_light
import com.church.presenter.churchpresentermobile.strings.standalone_dim_medium
import com.church.presenter.churchpresentermobile.strings.standalone_dim_heavy
import com.church.presenter.churchpresentermobile.strings.standalone_photo_fit
import com.church.presenter.churchpresentermobile.strings.standalone_fit_fill
import com.church.presenter.churchpresentermobile.strings.standalone_fit_whole
import com.church.presenter.churchpresentermobile.strings.standalone_text_size
import com.church.presenter.churchpresentermobile.strings.standalone_margin
import com.church.presenter.churchpresentermobile.strings.standalone_margin_medium
import com.church.presenter.churchpresentermobile.strings.standalone_margin_thick
import com.church.presenter.churchpresentermobile.strings.standalone_margin_thin
import com.church.presenter.churchpresentermobile.strings.standalone_look_reset
import com.church.presenter.churchpresentermobile.strings.standalone_show_reference_bible
import com.church.presenter.churchpresentermobile.strings.standalone_show_reference_hint
import com.church.presenter.churchpresentermobile.strings.standalone_show_reference_other
import com.church.presenter.churchpresentermobile.strings.standalone_show_reference_songs
import com.church.presenter.churchpresentermobile.strings.standalone_show_chords
import com.church.presenter.churchpresentermobile.strings.standalone_show_chords_hint
import com.church.presenter.churchpresentermobile.strings.standalone_show_clock
import com.church.presenter.churchpresentermobile.strings.standalone_theme_save_action
import com.church.presenter.churchpresentermobile.strings.standalone_theme_name
import com.church.presenter.churchpresentermobile.strings.standalone_text_colour
import com.church.presenter.churchpresentermobile.model.SlideFont
import com.church.presenter.churchpresentermobile.model.SlideTheme
import com.church.presenter.churchpresentermobile.model.SlideTextAlign
import com.church.presenter.churchpresentermobile.model.SlideBackdropDim
import com.church.presenter.churchpresentermobile.model.SlideBackdropFit
import com.church.presenter.churchpresentermobile.model.SlideReferenceSize
import com.church.presenter.churchpresentermobile.model.SlideTextSize
import com.church.presenter.churchpresentermobile.model.SlideTransition
import com.church.presenter.churchpresentermobile.model.SlideMargin
import com.church.presenter.churchpresentermobile.model.SlideVerticalAlign
import com.church.presenter.churchpresentermobile.ui.OverlineRow
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.ui.verticalScrollWithScrollbar
import org.jetbrains.compose.resources.stringResource

/**
 * Everything about how the audience screen looks.
 *
 * A sheet opened from Settings → Display rather than more rows on that page: a theme is a dozen
 * controls, and the screens list and backdrop above it should stay in view while choosing one.
 *
 * Every control writes straight through — the theme rides inside each slide, so the phone's own
 * output, an attached screen and any browser on the hosted page all follow the same edit without
 * being told separately. There is no Apply, and no preview to keep in step with.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LookSheet(
    theme: SlideTheme,
    onThemeChange: ((SlideTheme) -> SlideTheme) -> Unit,
    showChords: Boolean,
    onShowChordsChange: (Boolean) -> Unit,
    textSize: SlideTextSize,
    onTextSizeChange: (SlideTextSize) -> Unit,
    onSaveTheme: (String) -> Unit,
    onDismiss: () -> Unit,
    lookName: String? = null,
    backdropControls: @Composable ColumnScope.() -> Unit = {},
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
            onSaveTheme = onSaveTheme,
            lookName = lookName,
            onSaved = onDismiss,
            backdropControls = backdropControls,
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
@Composable
internal fun LookSheetContent(
    theme: SlideTheme,
    onThemeChange: ((SlideTheme) -> SlideTheme) -> Unit,
    showChords: Boolean,
    onShowChordsChange: (Boolean) -> Unit,
    textSize: SlideTextSize,
    onTextSizeChange: (SlideTextSize) -> Unit,
    onSaveTheme: (String) -> Unit,
    lookName: String? = null,
    onSaved: () -> Unit = {},
    backdropControls: @Composable ColumnScope.() -> Unit = {},
) {
    val colors = LocalAppColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .verticalScrollWithScrollbar(rememberScrollState())
            .padding(horizontal = AppTheme.spacing.spacing20, vertical = AppTheme.spacing.spacing08),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
    ) {
        Text(
            text = stringResource(Res.string.standalone_advanced),
            color = colors.text,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
        )
        backdropControls()
        LookPhoto(theme, onThemeChange)
        LookTransition(theme, onThemeChange)
        LookColours(theme, onThemeChange)
        LookLayout(theme, onThemeChange, textSize, onTextSizeChange)
        LookExtras(theme, onThemeChange, showChords, onShowChordsChange)
        LookSaver(
            lookName = lookName,
            onSave = { name ->
                onSaveTheme(name)
                onSaved()
            },
            onReset = { onThemeChange { SlideTheme() } },
        )

        Box(Modifier.padding(bottom = AppTheme.spacing.spacing16))
    }
}

/** How a photo backdrop is darkened and placed. Harmless with no photo chosen. */
/** How the words change from one slide to the next. */
@Composable
private fun LookTransition(theme: SlideTheme, onThemeChange: ((SlideTheme) -> SlideTheme) -> Unit) {
    OverlineRow(stringResource(Res.string.standalone_transition))
    SegmentedButton(
        options = listOf(
            stringResource(Res.string.standalone_transition_none),
            stringResource(Res.string.standalone_transition_fade),
            stringResource(Res.string.standalone_transition_slide),
        ).mapIndexed { segment, label ->
            SegmentedOption(label, modifier = Modifier.testTag(LookTags.Motion.transition(segment)))
        },
        selectedIndex = TRANSITIONS.indexOf(theme.transition).coerceAtLeast(0),
        onSelect = { index -> onThemeChange { it.copy(transition = TRANSITIONS[index]) } },
    )
}

@Composable
private fun LookPhoto(theme: SlideTheme, onThemeChange: ((SlideTheme) -> SlideTheme) -> Unit) {
    OverlineRow(stringResource(Res.string.standalone_photo_dim))
    SegmentedButton(
        options = listOf(
            stringResource(Res.string.standalone_dim_none),
            stringResource(Res.string.standalone_dim_light),
            stringResource(Res.string.standalone_dim_medium),
            stringResource(Res.string.standalone_dim_heavy),
        ).mapIndexed { segment, label ->
            SegmentedOption(label, modifier = Modifier.testTag(LookTags.Photo.dim(segment)))
        },
        selectedIndex = BACKDROP_DIMS.indexOf(theme.backdropDim).coerceAtLeast(0),
        onSelect = { index -> onThemeChange { it.copy(backdropDim = BACKDROP_DIMS[index]) } },
    )

    OverlineRow(stringResource(Res.string.standalone_photo_fit))
    SegmentedButton(
        options = listOf(
            stringResource(Res.string.standalone_fit_fill),
            stringResource(Res.string.standalone_fit_whole),
        ).mapIndexed { segment, label ->
            SegmentedOption(label, modifier = Modifier.testTag(LookTags.Photo.fit(segment)))
        },
        selectedIndex = BACKDROP_FITS.indexOf(theme.backdropFit).coerceAtLeast(0),
        onSelect = { index -> onThemeChange { it.copy(backdropFit = BACKDROP_FITS[index]) } },
    )
}

/** The four colors of a look. */
@Composable
private fun LookColours(theme: SlideTheme, onThemeChange: ((SlideTheme) -> SlideTheme) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08)) {
        ColorField(
            color = parseHexColorOrNull(theme.gradientTop),
            onColorChange = { picked ->
                val hex = picked.toRgbHex()
                onThemeChange { it.copy(gradientTop = hex) }
            },
            label = stringResource(Res.string.standalone_gradient_top),
            labels = colorPickerLabels(stringResource(Res.string.standalone_gradient_top)),
            modifier = Modifier.weight(1f).testTag(LookTags.GRADIENT_TOP),
        )
        ColorField(
            color = parseHexColorOrNull(theme.gradientBottom),
            onColorChange = { picked ->
                val hex = picked.toRgbHex()
                onThemeChange { it.copy(gradientBottom = hex) }
            },
            label = stringResource(Res.string.standalone_gradient_bottom),
            labels = colorPickerLabels(stringResource(Res.string.standalone_gradient_bottom)),
            modifier = Modifier.weight(1f).testTag(LookTags.GRADIENT_BOTTOM),
        )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08)) {
        ColorField(
            color = parseHexColorOrNull(theme.textColor),
            onColorChange = { picked ->
                val hex = picked.toRgbHex()
                onThemeChange { it.copy(textColor = hex) }
            },
            label = stringResource(Res.string.standalone_text_colour),
            labels = colorPickerLabels(stringResource(Res.string.standalone_text_colour)),
            modifier = Modifier.weight(1f).testTag(LookTags.TEXT_COLOUR),
        )
        ColorField(
            color = parseHexColorOrNull(theme.accentColor),
            onColorChange = { picked ->
                val hex = picked.toRgbHex()
                onThemeChange { it.copy(accentColor = hex) }
            },
            label = stringResource(Res.string.standalone_accent_colour),
            labels = colorPickerLabels(stringResource(Res.string.standalone_accent_colour)),
            modifier = Modifier.weight(1f).testTag(LookTags.ACCENT_COLOUR),
        )
    }
}

/** How big the words are and where they sit. */
@Composable
private fun LookLayout(
    theme: SlideTheme,
    onThemeChange: ((SlideTheme) -> SlideTheme) -> Unit,
    textSize: SlideTextSize,
    onTextSizeChange: (SlideTextSize) -> Unit,
) {
    OverlineRow(stringResource(Res.string.standalone_text_size))
    SegmentedButton(
        options = listOf(
            stringResource(Res.string.standalone_size_small),
            stringResource(Res.string.standalone_size_medium),
            stringResource(Res.string.standalone_size_large),
        ).mapIndexed { segment, label ->
            SegmentedOption(label, modifier = Modifier.testTag(LookTags.textSize(segment)))
        },
        selectedIndex = TEXT_SIZES.indexOf(textSize).coerceAtLeast(0),
        onSelect = { index -> onTextSizeChange(TEXT_SIZES[index]) },
    )

    OverlineRow(stringResource(Res.string.standalone_reference_size))
    SegmentedButton(
        options = listOf(
            stringResource(Res.string.standalone_size_small),
            stringResource(Res.string.standalone_size_medium),
            stringResource(Res.string.standalone_size_large),
        ).mapIndexed { segment, label ->
            SegmentedOption(label, modifier = Modifier.testTag(LookTags.referenceSize(segment)))
        },
        selectedIndex = REFERENCE_SIZES.indexOf(theme.referenceSize).coerceAtLeast(0),
        onSelect = { index -> onThemeChange { it.copy(referenceSize = REFERENCE_SIZES[index]) } },
    )

    OverlineRow(stringResource(Res.string.standalone_font))
    SegmentedButton(
        options = listOf(
            stringResource(Res.string.standalone_font_serif),
            stringResource(Res.string.standalone_font_sans),
        ).mapIndexed { segment, label ->
            SegmentedOption(label, modifier = Modifier.testTag(LookTags.font(segment)))
        },
        selectedIndex = FONTS.indexOf(theme.font).coerceAtLeast(0),
        onSelect = { index -> onThemeChange { it.copy(font = FONTS[index]) } },
    )

    OverlineRow(stringResource(Res.string.standalone_align))
    SegmentedButton(
        options = listOf(
            stringResource(Res.string.standalone_align_left),
            stringResource(Res.string.standalone_align_center),
            stringResource(Res.string.standalone_align_right),
        ).mapIndexed { segment, label ->
            SegmentedOption(label, modifier = Modifier.testTag(LookTags.align(segment)))
        },
        selectedIndex = TEXT_ALIGNS.indexOf(theme.textAlign).coerceAtLeast(0),
        onSelect = { index -> onThemeChange { it.copy(textAlign = TEXT_ALIGNS[index]) } },
    )

    OverlineRow(stringResource(Res.string.standalone_margin))
    SegmentedButton(
        options = listOf(
            stringResource(Res.string.standalone_margin_thin),
            stringResource(Res.string.standalone_margin_medium),
            stringResource(Res.string.standalone_margin_thick),
        ).mapIndexed { segment, label ->
            SegmentedOption(label, modifier = Modifier.testTag(LookTags.margin(segment)))
        },
        selectedIndex = MARGINS.indexOf(theme.margin).coerceAtLeast(0),
        onSelect = { index -> onThemeChange { it.copy(margin = MARGINS[index]) } },
    )

    OverlineRow(stringResource(Res.string.standalone_valign))
    SegmentedButton(
        options = listOf(
            stringResource(Res.string.standalone_valign_top),
            stringResource(Res.string.standalone_valign_middle),
            stringResource(Res.string.standalone_valign_bottom),
        ).mapIndexed { segment, label ->
            SegmentedOption(label, modifier = Modifier.testTag(LookTags.verticalAlign(segment)))
        },
        selectedIndex = VERTICAL_ALIGNS.indexOf(theme.verticalAlign).coerceAtLeast(0),
        onSelect = { index -> onThemeChange { it.copy(verticalAlign = VERTICAL_ALIGNS[index]) } },
    )
}

/** What else goes on the screen, and how the words are fitted to it. */
@Composable
private fun LookExtras(
    theme: SlideTheme,
    onThemeChange: ((SlideTheme) -> SlideTheme) -> Unit,
    showChords: Boolean,
    onShowChordsChange: (Boolean) -> Unit,
) {
    TextField(
        value = theme.brandLine.orEmpty(),
        onValueChange = { typed ->
            // Blank means "no corner line" rather than an empty one taking up space.
            onThemeChange { it.copy(brandLine = typed.takeIf { line -> line.isNotBlank() }) }
        },
        modifier = Modifier.testTag(LookTags.BRAND_LINE),
        label = stringResource(Res.string.standalone_brand_line),
        placeholder = stringResource(Res.string.standalone_brand_line_hint),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
    )

    // Asked separately: a church that wants no heading over a hymn
    // usually still wants the chapter and verse over scripture.
    ToggleRow(
        label = stringResource(Res.string.standalone_show_reference_songs),
        checked = theme.showSongReference,
        onCheckedChange = { on -> onThemeChange { it.copy(showSongReference = on) } },
        modifier = Modifier.testTag(LookTags.SHOW_SONG_REFERENCE),
        description = stringResource(Res.string.standalone_show_reference_hint),
    )

    ToggleRow(
        label = stringResource(Res.string.standalone_show_reference_bible),
        checked = theme.showBibleReference,
        onCheckedChange = { on -> onThemeChange { it.copy(showBibleReference = on) } },
        modifier = Modifier.testTag(LookTags.SHOW_BIBLE_REFERENCE),
    )

    ToggleRow(
        label = stringResource(Res.string.standalone_show_reference_other),
        checked = theme.showOtherReference,
        onCheckedChange = { on -> onThemeChange { it.copy(showOtherReference = on) } },
        modifier = Modifier.testTag(LookTags.SHOW_OTHER_REFERENCE),
    )

    ToggleRow(
        label = stringResource(Res.string.standalone_show_clock),
        checked = theme.showClock,
        onCheckedChange = { on -> onThemeChange { it.copy(showClock = on) } },
        modifier = Modifier.testTag(LookTags.SHOW_CLOCK),
    )

    // Part of the theme, so one switch reaches the phone, an attached
    // screen and any browser watching — the theme rides inside every
    // slide, so none of them has to be told separately.
    ToggleRow(
        label = stringResource(Res.string.standalone_autofit),
        checked = theme.autoFitText,
        onCheckedChange = { on -> onThemeChange { it.copy(autoFitText = on) } },
        modifier = Modifier.testTag(LookTags.AUTO_FIT),
        description = stringResource(Res.string.standalone_autofit_hint),
    )

    ToggleRow(
        label = stringResource(Res.string.standalone_ignore_breaks),
        checked = theme.ignoreLineBreaks,
        onCheckedChange = { on -> onThemeChange { it.copy(ignoreLineBreaks = on) } },
        modifier = Modifier.testTag(LookTags.IGNORE_BREAKS),
        description = stringResource(Res.string.standalone_ignore_breaks_hint),
    )

    ToggleRow(
        label = stringResource(Res.string.standalone_show_chords),
        checked = showChords,
        onCheckedChange = onShowChordsChange,
        modifier = Modifier.testTag(LookTags.SHOW_CHORDS),
        description = stringResource(Res.string.standalone_show_chords_hint),
    )
}

/**
 * The name to keep the look under, then Reset and Save side by side.
 *
 * The name starts as the saved look in use ([lookName]), so saving a tweak is one tap;
 * a different name makes a new look. Left blank, the page picks one — see [untakenLookName].
 */
@Composable
private fun LookSaver(lookName: String?, onSave: (String) -> Unit, onReset: () -> Unit) {
    var themeName by remember(lookName) { mutableStateOf(lookName.orEmpty()) }
    val colors = LocalAppColors.current
    TextField(
        value = themeName,
        onValueChange = { themeName = it },
        modifier = Modifier.testTag(LookTags.THEME_NAME),
        label = stringResource(Res.string.standalone_theme_name),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
    )
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = AppTheme.spacing.spacing08),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
    ) {
        StandardButton(
            text = stringResource(Res.string.standalone_look_reset),
            onClick = onReset,
            modifier = Modifier.weight(1f).testTag(LookTags.RESET),
            intent = ButtonIntent.Critical,
        )
        StandardButton(
            text = stringResource(Res.string.standalone_theme_save_action),
            onClick = { onSave(themeName.trim()) },
            modifier = Modifier.weight(1f).testTag(LookTags.THEME_SAVE_CONFIRM),
        )
    }
}

/**
 * A name no saved look has yet: [base] itself, else "[base] 2", "[base] 3", …
 * Used when Save is pressed with the name left blank.
 */
internal fun untakenLookName(base: String, taken: Collection<String>): String =
    generateSequence(1) { it + 1 }
        .map { if (it == 1) base else "$base $it" }
        .first { it !in taken }

private val FONTS = listOf(SlideFont.SERIF, SlideFont.SANS)

/** Option order for the alignment controls — must match their labels. */
private val TEXT_ALIGNS = listOf(SlideTextAlign.LEFT, SlideTextAlign.CENTER, SlideTextAlign.RIGHT)
private val VERTICAL_ALIGNS =
    listOf(SlideVerticalAlign.TOP, SlideVerticalAlign.MIDDLE, SlideVerticalAlign.BOTTOM)

/** Option order for the margin control — must match its labels. */
private val MARGINS = listOf(SlideMargin.THIN, SlideMargin.MEDIUM, SlideMargin.THICK)

/** Option order for the photo controls — must match their labels. */
private val BACKDROP_DIMS = listOf(
    SlideBackdropDim.NONE,
    SlideBackdropDim.LIGHT,
    SlideBackdropDim.MEDIUM,
    SlideBackdropDim.HEAVY,
)
private val BACKDROP_FITS = listOf(SlideBackdropFit.FILL, SlideBackdropFit.FIT)

/** Option order for the transition control — must match its labels. */
private val TRANSITIONS = listOf(SlideTransition.NONE, SlideTransition.FADE, SlideTransition.SLIDE)

/** Option order for the reference-size control — must match its labels. */
private val REFERENCE_SIZES =
    listOf(SlideReferenceSize.SMALL, SlideReferenceSize.MEDIUM, SlideReferenceSize.LARGE)

/** Option order for the text-size control — must match its labels. */
private val TEXT_SIZES =
    listOf(SlideTextSize.SMALL, SlideTextSize.MEDIUM, SlideTextSize.LARGE)

/**
 * Names the look sheet's controls for a UI test.
 *
 * Every label here is a `stringResource`, which renders empty in the wasmJs test
 * runtime — five segmented controls and seven switches would be
 * indistinguishable without these.
 */
internal object LookTags {
    const val THEME_NAME = "look:themeName"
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

    /** The slide-change control. */
    object Motion {
        fun transition(index: Int) = "look:transition:$index"
    }

    /** The photo backdrop's two controls. */
    object Photo {
        fun dim(index: Int) = "look:photoDim:$index"

        fun fit(index: Int) = "look:photoFit:$index"
    }
}
