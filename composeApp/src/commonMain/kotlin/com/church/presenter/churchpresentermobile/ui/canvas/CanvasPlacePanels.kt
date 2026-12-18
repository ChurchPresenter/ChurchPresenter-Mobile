package com.church.presenter.churchpresentermobile.ui.canvas

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.button.SegmentedButton
import com.church.presenter.churchpresentermobile.composables.chip.ActionChip
import com.church.presenter.churchpresentermobile.composables.chip.FilterChip
import com.church.presenter.churchpresentermobile.composables.model.SegmentedOption
import com.church.presenter.churchpresentermobile.composables.selection.SliderRow
import com.church.presenter.churchpresentermobile.composables.selection.ToggleRow
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_arrow_right_alt_outlined
import com.church.presenter.churchpresentermobile.icons.ic_change_history_outlined
import com.church.presenter.churchpresentermobile.icons.ic_chat_bubble_outline_outlined
import com.church.presenter.churchpresentermobile.icons.ic_commit_outlined
import com.church.presenter.churchpresentermobile.icons.ic_crop_din_outlined
import com.church.presenter.churchpresentermobile.icons.ic_crop_square_outlined
import com.church.presenter.churchpresentermobile.icons.ic_format_bold_outlined
import com.church.presenter.churchpresentermobile.icons.ic_format_italic_outlined
import com.church.presenter.churchpresentermobile.icons.ic_format_strikethrough_outlined
import com.church.presenter.churchpresentermobile.icons.ic_format_underlined_outlined
import com.church.presenter.churchpresentermobile.icons.ic_hexagon_outlined
import com.church.presenter.churchpresentermobile.icons.ic_horizontal_rule_outlined
import com.church.presenter.churchpresentermobile.icons.ic_panorama_fish_eye_outlined
import com.church.presenter.churchpresentermobile.icons.ic_polyline_outlined
import com.church.presenter.churchpresentermobile.icons.ic_star_border_outlined
import com.church.presenter.churchpresentermobile.icons.ic_timeline_outlined
import com.church.presenter.churchpresentermobile.model.BorderStyle
import com.church.presenter.churchpresentermobile.model.CanvasElement
import com.church.presenter.churchpresentermobile.model.CanvasShape
import com.church.presenter.churchpresentermobile.model.CanvasTextAlign
import com.church.presenter.churchpresentermobile.model.CanvasToolOptions
import com.church.presenter.churchpresentermobile.model.ImageAdjust
import com.church.presenter.churchpresentermobile.model.ImagePlacement
import com.church.presenter.churchpresentermobile.model.ImageSource
import com.church.presenter.churchpresentermobile.model.LineEnd
import com.church.presenter.churchpresentermobile.model.LineStyle
import com.church.presenter.churchpresentermobile.model.ShapeFill
import com.church.presenter.churchpresentermobile.model.StickyColor
import com.church.presenter.churchpresentermobile.model.StickyFont
import com.church.presenter.churchpresentermobile.model.StickySize
import com.church.presenter.churchpresentermobile.model.TextOptions
import com.church.presenter.churchpresentermobile.model.mixedInto
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.canvas_align_center
import com.church.presenter.churchpresentermobile.strings.canvas_align_left
import com.church.presenter.churchpresentermobile.strings.canvas_align_right
import com.church.presenter.churchpresentermobile.strings.canvas_background_highlight
import com.church.presenter.churchpresentermobile.strings.canvas_bold
import com.church.presenter.churchpresentermobile.strings.canvas_border_dashed
import com.church.presenter.churchpresentermobile.strings.canvas_border_none
import com.church.presenter.churchpresentermobile.strings.canvas_border_solid
import com.church.presenter.churchpresentermobile.strings.canvas_border_width
import com.church.presenter.churchpresentermobile.strings.canvas_bulleted_list
import com.church.presenter.churchpresentermobile.strings.canvas_crop
import com.church.presenter.churchpresentermobile.strings.canvas_dashed
import com.church.presenter.churchpresentermobile.strings.canvas_degrees
import com.church.presenter.churchpresentermobile.strings.canvas_drop_shadow
import com.church.presenter.churchpresentermobile.strings.canvas_end_arrow
import com.church.presenter.churchpresentermobile.strings.canvas_end_dot
import com.church.presenter.churchpresentermobile.strings.canvas_end_none
import com.church.presenter.churchpresentermobile.strings.canvas_flip
import com.church.presenter.churchpresentermobile.strings.canvas_font_marker
import com.church.presenter.churchpresentermobile.strings.canvas_font_neat
import com.church.presenter.churchpresentermobile.strings.canvas_font_plain
import com.church.presenter.churchpresentermobile.strings.canvas_italic
import com.church.presenter.churchpresentermobile.strings.canvas_line_curve
import com.church.presenter.churchpresentermobile.strings.canvas_line_elbow
import com.church.presenter.churchpresentermobile.strings.canvas_line_end
import com.church.presenter.churchpresentermobile.strings.canvas_line_start
import com.church.presenter.churchpresentermobile.strings.canvas_line_straight
import com.church.presenter.churchpresentermobile.strings.canvas_opacity
import com.church.presenter.churchpresentermobile.strings.canvas_place_fill
import com.church.presenter.churchpresentermobile.strings.canvas_place_fit
import com.church.presenter.churchpresentermobile.strings.canvas_place_original
import com.church.presenter.churchpresentermobile.strings.canvas_px
import com.church.presenter.churchpresentermobile.strings.canvas_remove_background
import com.church.presenter.churchpresentermobile.strings.canvas_rotate
import com.church.presenter.churchpresentermobile.strings.canvas_rounded_corners
import com.church.presenter.churchpresentermobile.strings.canvas_section_adjust
import com.church.presenter.churchpresentermobile.strings.canvas_section_align
import com.church.presenter.churchpresentermobile.strings.canvas_section_border
import com.church.presenter.churchpresentermobile.strings.canvas_section_color
import com.church.presenter.churchpresentermobile.strings.canvas_section_ends
import com.church.presenter.churchpresentermobile.strings.canvas_section_fill
import com.church.presenter.churchpresentermobile.strings.canvas_section_font
import com.church.presenter.churchpresentermobile.strings.canvas_section_handwriting
import com.church.presenter.churchpresentermobile.strings.canvas_section_insert_from
import com.church.presenter.churchpresentermobile.strings.canvas_section_shape
import com.church.presenter.churchpresentermobile.strings.canvas_section_size
import com.church.presenter.churchpresentermobile.strings.canvas_section_skew
import com.church.presenter.churchpresentermobile.strings.canvas_section_style
import com.church.presenter.churchpresentermobile.strings.canvas_section_when_placed
import com.church.presenter.churchpresentermobile.strings.canvas_skew_horizontal
import com.church.presenter.churchpresentermobile.strings.canvas_skew_vertical
import com.church.presenter.churchpresentermobile.strings.canvas_snap_shapes
import com.church.presenter.churchpresentermobile.strings.canvas_source_camera
import com.church.presenter.churchpresentermobile.strings.canvas_source_clipboard
import com.church.presenter.churchpresentermobile.strings.canvas_source_files
import com.church.presenter.churchpresentermobile.strings.canvas_source_photos
import com.church.presenter.churchpresentermobile.strings.canvas_sticky_large
import com.church.presenter.churchpresentermobile.strings.canvas_sticky_medium
import com.church.presenter.churchpresentermobile.strings.canvas_sticky_small
import com.church.presenter.churchpresentermobile.strings.canvas_strikethrough
import com.church.presenter.churchpresentermobile.strings.canvas_tilt_notes
import com.church.presenter.churchpresentermobile.strings.canvas_underline
import com.church.presenter.churchpresentermobile.strings.canvas_width
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.viewmodel.CanvasIntent
import com.church.presenter.churchpresentermobile.viewmodel.CanvasUiState
import com.church.presenter.churchpresentermobile.viewmodel.PickableSources
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import kotlin.math.roundToInt

/*
 * The options panels for the tools that place things on the page — shapes, lines,
 * text, sticky notes and pictures.
 */

@Composable
internal fun ShapesPanel(options: CanvasToolOptions, onOptions: (CanvasToolOptions) -> Unit) {
    val shapes = options.shapes
    PanelSectionLabel(stringResource(Res.string.canvas_section_shape), first = true)
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06)) {
        CanvasShape.entries.chunked(SHAPES_PER_ROW).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06)) {
                row.forEach { shape ->
                    OptionTile(
                        icon = vectorResource(shape.icon()),
                        label = stringResource(shape.label()),
                        active = shapes.shape == shape,
                        onClick = { onOptions(options.copy(shapes = shapes.copy(shape = shape))) },
                        showLabel = false,
                        modifier = Modifier.weight(1f),
                        iconModifier = if (shape == CanvasShape.DIAMOND) Modifier.rotate(DIAMOND_TURN) else Modifier,
                    )
                }
            }
        }
    }
    PanelSectionLabel(stringResource(Res.string.canvas_section_fill))
    // The design's ten fills — no fill first — and the picker, six to a line.
    SwatchGrid {
        ShapeFill.entries.forEach { fill ->
            val pick = { onOptions(options.copy(shapes = shapes.copy(fill = fill, fillCustom = null))) }
            val chosen = shapes.fill == fill && shapes.fillCustom == null
            if (fill == ShapeFill.NONE) {
                NoFillSwatch(chosen, stringResource(fill.label()), PANEL_SWATCH, pick)
            } else {
                ColorSwatch(shapeFillColor(fill), chosen, stringResource(fill.label()), pick, PANEL_SWATCH)
            }
        }
        CustomColorSwatch(shapes.fillCustom, PANEL_SWATCH) {
            onOptions(options.copy(shapes = shapes.copy(fillCustom = it)))
        }
    }
    PanelSectionLabel(stringResource(Res.string.canvas_section_border))
    SegmentedButton(
        options = listOf(
            stringResource(Res.string.canvas_border_solid),
            stringResource(Res.string.canvas_border_dashed),
            stringResource(Res.string.canvas_border_none),
        ).map { SegmentedOption(it) },
        selectedIndex = BorderStyle.entries.indexOf(shapes.border),
        onSelect = { onOptions(options.copy(shapes = shapes.copy(border = BorderStyle.entries[it]))) },
    )
    Box(Modifier.height(4.dp))
    SliderRow(
        label = stringResource(Res.string.canvas_border_width),
        value = rangeFraction(shapes.borderWidth, BORDER_WIDTH),
        onValueChange = { onOptions(options.copy(shapes = shapes.copy(borderWidth = rangeValue(it, BORDER_WIDTH)))) },
        valueText = stringResource(Res.string.canvas_px, shapes.borderWidth.roundToInt()),
    )
    PercentSlider(Res.string.canvas_opacity, shapes.opacity) {
        onOptions(options.copy(shapes = shapes.copy(opacity = it)))
    }
    PanelSectionLabel(stringResource(Res.string.canvas_section_skew))
    SliderRow(
        label = stringResource(Res.string.canvas_skew_horizontal),
        value = rangeFraction(shapes.skewX, SKEW),
        onValueChange = { onOptions(options.copy(shapes = shapes.copy(skewX = rangeValue(it, SKEW)))) },
        valueText = stringResource(Res.string.canvas_degrees, shapes.skewX.roundToInt()),
    )
    SliderRow(
        label = stringResource(Res.string.canvas_skew_vertical),
        value = rangeFraction(shapes.skewY, SKEW),
        onValueChange = { onOptions(options.copy(shapes = shapes.copy(skewY = rangeValue(it, SKEW)))) },
        valueText = stringResource(Res.string.canvas_degrees, shapes.skewY.roundToInt()),
    )
    ToggleRow(
        label = stringResource(Res.string.canvas_snap_shapes),
        checked = shapes.snap,
        onCheckedChange = {
            onOptions(options.copy(shapes = shapes.copy(snap = it)))
        },
    )
}

private const val SHAPES_PER_ROW = 4
private const val DIAMOND_TURN = 45f

/** The tile icon for each shape. Material has no diamond outline, so a square is turned on its corner. */
private fun CanvasShape.icon(): DrawableResource = when (this) {
    CanvasShape.RECTANGLE -> IconsRes.drawable.ic_crop_square_outlined
    CanvasShape.ROUNDED -> IconsRes.drawable.ic_crop_din_outlined
    CanvasShape.ELLIPSE -> IconsRes.drawable.ic_panorama_fish_eye_outlined
    CanvasShape.TRIANGLE -> IconsRes.drawable.ic_change_history_outlined
    CanvasShape.STAR -> IconsRes.drawable.ic_star_border_outlined
    CanvasShape.DIAMOND -> IconsRes.drawable.ic_crop_square_outlined
    CanvasShape.HEXAGON -> IconsRes.drawable.ic_hexagon_outlined
    CanvasShape.SPEECH -> IconsRes.drawable.ic_chat_bubble_outline_outlined
}

@Composable
internal fun LinePanel(options: CanvasToolOptions, onOptions: (CanvasToolOptions) -> Unit) {
    val line = options.line
    PanelSectionLabel(stringResource(Res.string.canvas_section_style), first = true)
    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06)) {
        listOf(
            Triple(
                LineStyle.STRAIGHT,
                vectorResource(IconsRes.drawable.ic_horizontal_rule_outlined),
                Res.string.canvas_line_straight,
            ),
            Triple(
                LineStyle.CURVE,
                vectorResource(IconsRes.drawable.ic_timeline_outlined),
                Res.string.canvas_line_curve,
            ),
            Triple(
                LineStyle.ELBOW,
                vectorResource(IconsRes.drawable.ic_polyline_outlined),
                Res.string.canvas_line_elbow,
            ),
        ).forEach { (style, icon, label) ->
            OptionTile(
                icon = icon,
                label = stringResource(label),
                active = line.style == style,
                onClick = { onOptions(options.copy(line = line.copy(style = style))) },
                modifier = Modifier.weight(1f),
                iconModifier = if (style == LineStyle.STRAIGHT) Modifier.rotate(STRAIGHT_TURN) else Modifier,
            )
        }
    }
    PanelSectionLabel(stringResource(Res.string.canvas_section_ends))
    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08)) {
        LineEndChoice(Res.string.canvas_line_start, line.start, Modifier.weight(1f)) {
            onOptions(options.copy(line = line.copy(start = it)))
        }
        LineEndChoice(Res.string.canvas_line_end, line.end, Modifier.weight(1f)) {
            onOptions(options.copy(line = line.copy(end = it)))
        }
    }
    PanelSectionLabel(stringResource(Res.string.canvas_section_color))
    InkSwatches(
        selected = line.ink,
        custom = line.custom,
        mixes = options.mixedInks,
        onPick = { onOptions(options.copy(line = line.copy(ink = it, custom = null))) },
        onReuse = { onOptions(options.copy(line = line.copy(custom = it))) },
        onMix = {
            onOptions(options.copy(line = line.copy(custom = it), mixedInks = mixedInto(options.mixedInks, it)))
        },
        size = PANEL_SWATCH,
    )
    Box(Modifier.height(4.dp))
    SliderRow(
        label = stringResource(Res.string.canvas_width),
        value = rangeFraction(line.width, LINE_WIDTH),
        onValueChange = { onOptions(options.copy(line = line.copy(width = rangeValue(it, LINE_WIDTH)))) },
        valueText = stringResource(Res.string.canvas_px, line.width.roundToInt()),
    )
    ToggleRow(
        label = stringResource(Res.string.canvas_dashed),
        checked = line.dashed,
        onCheckedChange = {
            onOptions(options.copy(line = line.copy(dashed = it)))
        },
    )
}

/** A diagonal stroke, as the design draws "straight": Material's rule is flat, so it is tipped up. */
private const val STRAIGHT_TURN = -45f

/** One end of a line: plain, arrow or dot, with what it is for underneath. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LineEndChoice(
    caption: StringResource,
    value: LineEnd,
    modifier: Modifier,
    onPick: (LineEnd) -> Unit,
) {
    Column(modifier) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06),
        ) {
            listOf(
                Triple(
                    LineEnd.NONE,
                    vectorResource(IconsRes.drawable.ic_horizontal_rule_outlined),
                    Res.string.canvas_end_none,
                ),
                Triple(
                    LineEnd.ARROW,
                    vectorResource(IconsRes.drawable.ic_arrow_right_alt_outlined),
                    Res.string.canvas_end_arrow,
                ),
                Triple(LineEnd.DOT, vectorResource(IconsRes.drawable.ic_commit_outlined), Res.string.canvas_end_dot),
            ).forEach { (end, icon, label) ->
                FilterChip(
                    label = stringResource(label),
                    selected = value == end,
                    onSelectedChange = { onPick(end) },
                    icon = icon,
                )
            }
        }
        Text(
            stringResource(caption),
            color = canvasColors.muted,
            style = AppTheme.typography.labelSmall,
            modifier = Modifier.padding(top = AppTheme.spacing.spacing06),
        )
    }
}

@Composable
internal fun TextPanel(options: CanvasToolOptions, onOptions: (CanvasToolOptions) -> Unit) {
    val text = options.text
    val set: (TextOptions) -> Unit = { onOptions(options.copy(text = it)) }
    PanelSectionLabel(stringResource(Res.string.canvas_section_font), first = true)
    FontRow(text, set)
    PanelSectionLabel(stringResource(Res.string.canvas_section_style))
    val styles = listOf(
        vectorResource(IconsRes.drawable.ic_format_bold_outlined) to Res.string.canvas_bold,
        vectorResource(IconsRes.drawable.ic_format_italic_outlined) to Res.string.canvas_italic,
        vectorResource(IconsRes.drawable.ic_format_underlined_outlined) to Res.string.canvas_underline,
        vectorResource(IconsRes.drawable.ic_format_strikethrough_outlined) to Res.string.canvas_strikethrough,
    )
    val on = listOf(text.bold, text.italic, text.underline, text.strikethrough)
    val toggled: List<(Boolean) -> TextOptions> = listOf(
        { text.copy(bold = it) },
        { text.copy(italic = it) },
        { text.copy(underline = it) },
        { text.copy(strikethrough = it) },
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
    ) {
        styles.forEachIndexed { index, (icon, label) ->
            FilterChip(
                label = stringResource(label),
                selected = on[index],
                onSelectedChange = { set(toggled[index](it)) },
                icon = icon,
            )
        }
    }
    PanelSectionLabel(stringResource(Res.string.canvas_section_align))
    SegmentedButton(
        options = listOf(
            stringResource(Res.string.canvas_align_left),
            stringResource(Res.string.canvas_align_center),
            stringResource(Res.string.canvas_align_right),
        ).map { SegmentedOption(it) },
        selectedIndex = CanvasTextAlign.entries.indexOf(text.align),
        onSelect = { set(text.copy(align = CanvasTextAlign.entries[it])) },
    )
    PanelSectionLabel(stringResource(Res.string.canvas_section_color))
    InkSwatches(
        selected = text.ink,
        custom = text.custom,
        mixes = options.mixedInks,
        onPick = { set(text.copy(ink = it, custom = null)) },
        onReuse = { set(text.copy(custom = it)) },
        onMix = {
            onOptions(options.copy(text = text.copy(custom = it), mixedInks = mixedInto(options.mixedInks, it)))
        },
        size = PANEL_SWATCH,
    )
    Box(Modifier.height(4.dp))
    ToggleRow(
        label = stringResource(Res.string.canvas_background_highlight),
        checked = text.highlight,
        onCheckedChange = {
            set(text.copy(highlight = it))
        },
    )
    ToggleRow(
        label = stringResource(Res.string.canvas_bulleted_list),
        checked = text.bulleted,
        onCheckedChange = { set(text.copy(bulleted = it)) },
    )
}

@Composable
internal fun StickyPanel(options: CanvasToolOptions, onOptions: (CanvasToolOptions) -> Unit) {
    val sticky = options.sticky
    val noteShape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomEnd = 12.dp, bottomStart = 6.dp)
    PanelSectionLabel(stringResource(Res.string.canvas_section_color), first = true)
    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08)) {
        StickyColor.entries.forEach { color ->
            Box(Modifier.weight(1f).aspectRatio(1f)) {
                ColorSwatch(
                    color = stickyColor(color),
                    selected = sticky.color == color,
                    description = stringResource(color.label()),
                    onClick = { onOptions(options.copy(sticky = sticky.copy(color = color))) },
                    size = 37.dp,
                    shape = noteShape,
                )
            }
        }
    }
    PanelSectionLabel(stringResource(Res.string.canvas_section_size))
    SegmentedButton(
        options = listOf(
            stringResource(Res.string.canvas_sticky_small),
            stringResource(Res.string.canvas_sticky_medium),
            stringResource(Res.string.canvas_sticky_large),
        ).map { SegmentedOption(it) },
        selectedIndex = StickySize.entries.indexOf(sticky.size),
        onSelect = { onOptions(options.copy(sticky = sticky.copy(size = StickySize.entries[it]))) },
    )
    PanelSectionLabel(stringResource(Res.string.canvas_section_handwriting))
    SegmentedButton(
        options = listOf(
            stringResource(Res.string.canvas_font_marker),
            stringResource(Res.string.canvas_font_neat),
            stringResource(Res.string.canvas_font_plain),
        ).map { SegmentedOption(it) },
        selectedIndex = StickyFont.entries.indexOf(sticky.font),
        onSelect = { onOptions(options.copy(sticky = sticky.copy(font = StickyFont.entries[it]))) },
    )
    Box(Modifier.height(4.dp))
    ToggleRow(
        label = stringResource(Res.string.canvas_tilt_notes),
        checked = sticky.tilt,
        onCheckedChange = {
            onOptions(options.copy(sticky = sticky.copy(tilt = it)))
        },
    )
}

/**
 * Image. "Insert from" brings a picture in from there, and makes it where a tap on
 * the board brings one from too; the
 * Adjust row works on the selected picture — a newly placed one is selected — and
 * is faded while there is none.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ImagePanel(state: CanvasUiState, onIntent: (CanvasIntent) -> Unit) {
    val options = state.options
    val onOptions: (CanvasToolOptions) -> Unit = { onIntent(CanvasIntent.SetOptions(it)) }
    val image = options.image
    val hasImage = state.selection.any { it is CanvasElement.Image && !it.locked }
    PanelSectionLabel(stringResource(Res.string.canvas_section_insert_from), first = true)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06),
    ) {
        listOf(
            ImageSource.CLIPBOARD to Res.string.canvas_source_clipboard,
            ImageSource.PHOTOS to Res.string.canvas_source_photos,
            ImageSource.CAMERA to Res.string.canvas_source_camera,
            ImageSource.FILES to Res.string.canvas_source_files,
        ).filter { (source, _) -> source in PickableSources }.forEach { (source, label) ->
            FilterChip(
                label = stringResource(label),
                selected = image.source == source,
                onSelectedChange = {
                    onOptions(options.copy(image = image.copy(source = source)))
                    onIntent(CanvasIntent.InsertImage(source))
                },
            )
        }
    }
    PanelSectionLabel(stringResource(Res.string.canvas_section_when_placed))
    SegmentedButton(
        options = listOf(
            stringResource(Res.string.canvas_place_fit),
            stringResource(Res.string.canvas_place_fill),
            stringResource(Res.string.canvas_place_original),
        ).map { SegmentedOption(it) },
        selectedIndex = ImagePlacement.entries.indexOf(image.placement),
        onSelect = { onOptions(options.copy(image = image.copy(placement = ImagePlacement.entries[it]))) },
    )
    Box(Modifier.height(4.dp))
    ToggleRow(
        label = stringResource(Res.string.canvas_rounded_corners),
        checked = image.rounded,
        onCheckedChange = {
            onOptions(options.copy(image = image.copy(rounded = it)))
        },
    )
    ToggleRow(
        label = stringResource(Res.string.canvas_drop_shadow),
        checked = image.shadow,
        onCheckedChange = {
            onOptions(options.copy(image = image.copy(shadow = it)))
        },
    )
    PercentSlider(Res.string.canvas_opacity, image.opacity) {
        onOptions(options.copy(image = image.copy(opacity = it)))
    }
    PanelSectionLabel(stringResource(Res.string.canvas_section_adjust))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06),
    ) {
        listOf(
            ImageAdjust.CROP to Res.string.canvas_crop,
            ImageAdjust.FLIP to Res.string.canvas_flip,
            ImageAdjust.ROTATE to Res.string.canvas_rotate,
            ImageAdjust.REMOVE_BACKGROUND to Res.string.canvas_remove_background,
        ).forEach { (adjust, label) ->
            ActionChip(
                label = stringResource(label),
                onClick = { onIntent(CanvasIntent.AdjustImage(adjust)) },
                enabled = hasImage,
            )
        }
    }
}
