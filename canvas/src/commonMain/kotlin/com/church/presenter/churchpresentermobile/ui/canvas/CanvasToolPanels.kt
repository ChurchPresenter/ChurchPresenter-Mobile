package com.church.presenter.churchpresentermobile.ui.canvas

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.button.SegmentedButton
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.chip.ActionChip
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.model.SegmentedOption
import com.church.presenter.churchpresentermobile.composables.selection.SliderRow
import com.church.presenter.churchpresentermobile.composables.selection.ToggleRow
import com.church.presenter.churchpresentermobile.composables.surface.HorizontalDivider
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_brush_outlined
import com.church.presenter.churchpresentermobile.icons.ic_create
import com.church.presenter.churchpresentermobile.icons.ic_crop_free_outlined
import com.church.presenter.churchpresentermobile.icons.ic_draw_outlined
import com.church.presenter.churchpresentermobile.icons.ic_edit_outlined
import com.church.presenter.churchpresentermobile.icons.ic_gesture_outlined
import com.church.presenter.churchpresentermobile.icons.ic_panorama_fish_eye_outlined
import com.church.presenter.churchpresentermobile.model.CanvasBounds
import com.church.presenter.churchpresentermobile.model.CanvasElement
import com.church.presenter.churchpresentermobile.model.CanvasTool
import com.church.presenter.churchpresentermobile.model.CanvasToolOptions
import com.church.presenter.churchpresentermobile.model.EraserMode
import com.church.presenter.churchpresentermobile.model.HighlightPalette
import com.church.presenter.churchpresentermobile.model.LassoPicks
import com.church.presenter.churchpresentermobile.model.LassoShape
import com.church.presenter.churchpresentermobile.model.PenType
import com.church.presenter.churchpresentermobile.model.mixedInto
import com.church.presenter.churchpresentermobile.model.paletteSlots
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.canvas_align
import com.church.presenter.churchpresentermobile.strings.canvas_back
import com.church.presenter.churchpresentermobile.strings.canvas_clear_page
import com.church.presenter.churchpresentermobile.strings.canvas_distribute
import com.church.presenter.churchpresentermobile.strings.canvas_draw_behind
import com.church.presenter.churchpresentermobile.strings.canvas_erase_area
import com.church.presenter.churchpresentermobile.strings.canvas_erase_highlighter_only
import com.church.presenter.churchpresentermobile.strings.canvas_erase_pixel
import com.church.presenter.churchpresentermobile.strings.canvas_erase_stroke
import com.church.presenter.churchpresentermobile.strings.canvas_everything
import com.church.presenter.churchpresentermobile.strings.canvas_freeform
import com.church.presenter.churchpresentermobile.strings.canvas_front
import com.church.presenter.churchpresentermobile.strings.canvas_group
import com.church.presenter.churchpresentermobile.strings.canvas_include_partial
import com.church.presenter.churchpresentermobile.strings.canvas_ink_only
import com.church.presenter.churchpresentermobile.strings.canvas_objects
import com.church.presenter.churchpresentermobile.strings.canvas_opacity
import com.church.presenter.churchpresentermobile.strings.canvas_pen_ballpoint
import com.church.presenter.churchpresentermobile.strings.canvas_pen_brush
import com.church.presenter.churchpresentermobile.strings.canvas_pen_fountain
import com.church.presenter.churchpresentermobile.strings.canvas_pen_pencil
import com.church.presenter.churchpresentermobile.strings.canvas_percent
import com.church.presenter.churchpresentermobile.strings.canvas_pressure
import com.church.presenter.churchpresentermobile.strings.canvas_px
import com.church.presenter.churchpresentermobile.strings.canvas_rectangle
import com.church.presenter.churchpresentermobile.strings.canvas_section_arrange
import com.church.presenter.churchpresentermobile.strings.canvas_section_color
import com.church.presenter.churchpresentermobile.strings.canvas_section_mode
import com.church.presenter.churchpresentermobile.strings.canvas_section_pen_type
import com.church.presenter.churchpresentermobile.strings.canvas_section_picks_up
import com.church.presenter.churchpresentermobile.strings.canvas_section_selection
import com.church.presenter.churchpresentermobile.strings.canvas_section_shape
import com.church.presenter.churchpresentermobile.strings.canvas_select_hint
import com.church.presenter.churchpresentermobile.strings.canvas_select_locked
import com.church.presenter.churchpresentermobile.strings.canvas_size
import com.church.presenter.churchpresentermobile.strings.canvas_smart_guides
import com.church.presenter.churchpresentermobile.strings.canvas_smoothing
import com.church.presenter.churchpresentermobile.strings.canvas_snap_to_grid
import com.church.presenter.churchpresentermobile.strings.canvas_straight_only
import com.church.presenter.churchpresentermobile.strings.canvas_ungroup
import com.church.presenter.churchpresentermobile.strings.canvas_width
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.viewmodel.ArrangeAction
import com.church.presenter.churchpresentermobile.viewmodel.CanvasChrome
import com.church.presenter.churchpresentermobile.viewmodel.CanvasIntent
import com.church.presenter.churchpresentermobile.viewmodel.CanvasUiState
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import kotlin.math.roundToInt

/**
 * The active tool's options, out beside the rail: a titled card with a pointer on
 * its left edge at [pointerY], level with the tool's button.
 *
 * @param measureSelection Where each selected element lies, for the Arrange buttons.
 * @param measureBox An element's own upright box, for the Transform numbers.
 * @param pointerY Where the pointer sits, measured from the card's top.
 */
@Composable
internal fun ToolOptionsPanel(
    state: CanvasUiState,
    onIntent: (CanvasIntent) -> Unit,
    measureSelection: () -> Map<String, CanvasBounds>,
    measureBox: (CanvasElement) -> CanvasBounds,
    pointerY: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val spec = state.tool.spec()
    val minimized = CanvasChrome.OPTIONS in state.minimized
    Box(modifier = modifier.testTag(CanvasTags.OPTIONS)) {
        Column(
            modifier = Modifier
                .width(290.dp)
                .floatingPanel(colors, AppTheme.elevation, AppTheme.shapes.radius16)
                .padding(
                    start = AppTheme.spacing.spacing16,
                    end = AppTheme.spacing.spacing16,
                    top = AppTheme.spacing.spacing16,
                    bottom = AppTheme.spacing.spacing16,
                ),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(
                    bottom = if (minimized) 0.dp else AppTheme.spacing.spacing10,
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10),
            ) {
                Image(
                    imageVector = vectorResource(spec.icon),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(colors.accent),
                    modifier = Modifier.size(18.dp).then(if (spec.mirrored) Modifier.scale(-1f, 1f) else Modifier),
                )
                BasicText(
                    text = stringResource(spec.label),
                    style = AppTheme.typography.bodyLargeBold.copy(color = colors.text),
                    modifier = Modifier.weight(1f),
                )
                ChromeToggle(
                    CanvasChrome.OPTIONS,
                    minimized,
                    onToggle = { onIntent(CanvasIntent.Minimize(CanvasChrome.OPTIONS, it)) },
                )
            }
            // Minimized, the panel is its title bar: still there to reopen, out of the way of the board.
            if (!minimized) {
                HorizontalDivider()
                Column(modifier = Modifier.padding(top = AppTheme.spacing.spacing12)) {
                    ToolOptionsBody(state, onIntent, measureSelection, measureBox)
                }
            }
        }
        PanelPointer(Modifier.offset(x = (-7).dp, y = pointerY - 6.dp))
    }
}

/**
 * The design's pointer: a small square turned 45° so its left half pokes out of
 * the card, outlined on the two sides that show.
 */
@Composable
private fun PanelPointer(modifier: Modifier) {
    val colors = AppTheme.colors
    Box(
        modifier = modifier
            .size(12.dp)
            .rotate(POINTER_TURN)
            .background(colors.surfaceElevated)
            .drawBehind {
                val stroke = 1.dp.toPx()
                drawLine(colors.border, Offset(0f, 0f), Offset(0f, size.height), stroke)
                drawLine(colors.border, Offset(0f, size.height), Offset(size.width, size.height), stroke)
            },
    )
}

private const val POINTER_TURN = 45f

@Composable
private fun ToolOptionsBody(
    state: CanvasUiState,
    onIntent: (CanvasIntent) -> Unit,
    measureSelection: () -> Map<String, CanvasBounds>,
    measureBox: (CanvasElement) -> CanvasBounds,
) {
    val options = state.options
    val onOptions: (CanvasToolOptions) -> Unit = { onIntent(CanvasIntent.SetOptions(it)) }
    when (state.tool) {
        CanvasTool.SELECT -> SelectPanel(state, onIntent, measureSelection, measureBox)
        CanvasTool.LASSO -> LassoPanel(options, onOptions)
        CanvasTool.PEN -> PenPanel(options, onOptions)
        CanvasTool.HIGHLIGHTER -> HighlighterPanel(options, onOptions)
        CanvasTool.ERASER -> EraserPanel(state, onIntent)
        CanvasTool.SHAPES -> ShapesPanel(options, onOptions)
        CanvasTool.LINE -> LinePanel(options, onOptions)
        CanvasTool.TEXT -> TextPanel(options, onOptions)
        CanvasTool.STICKY -> StickyPanel(options, onOptions)
        CanvasTool.IMAGE -> ImagePanel(state, onIntent)
    }
}

/**
 * Select. The Arrange buttons act on the selection, and each is pressable only
 * when it has something to do: Align and Group need two, Distribute three, and
 * Group turns into Ungroup on a selection that is already one group.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectPanel(
    state: CanvasUiState,
    onIntent: (CanvasIntent) -> Unit,
    measureSelection: () -> Map<String, CanvasBounds>,
    measureBox: (CanvasElement) -> CanvasBounds,
) {
    val options = state.options
    val onOptions: (CanvasToolOptions) -> Unit = { onIntent(CanvasIntent.SetOptions(it)) }
    val select = options.select
    val count = state.selection.size
    val groups = state.selection.map { it.group }.toSet()
    val grouped = count > 0 && groups.size == 1 && groups.single() != null
    val arrange: (ArrangeAction) -> Unit = { onIntent(CanvasIntent.Arrange(it, measureSelection())) }
    PanelSectionLabel(stringResource(Res.string.canvas_section_selection), first = true)
    ToggleRow(
        label = stringResource(Res.string.canvas_snap_to_grid),
        checked = select.snapToGrid,
        onCheckedChange = {
            onOptions(options.copy(select = select.copy(snapToGrid = it)))
        },
    )
    ToggleRow(
        label = stringResource(Res.string.canvas_smart_guides),
        checked = select.smartGuides,
        onCheckedChange = {
            onOptions(options.copy(select = select.copy(smartGuides = it)))
        },
    )
    ToggleRow(
        label = stringResource(Res.string.canvas_select_locked),
        checked = select.selectLocked,
        onCheckedChange = {
            onOptions(options.copy(select = select.copy(selectLocked = it)))
        },
    )
    PanelSectionLabel(stringResource(Res.string.canvas_section_arrange))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06),
    ) {
        listOf(
            Triple(ArrangeAction.ALIGN, Res.string.canvas_align, count >= 2),
            Triple(ArrangeAction.DISTRIBUTE, Res.string.canvas_distribute, count >= MIN_TO_DISTRIBUTE),
            Triple(
                ArrangeAction.GROUP,
                if (grouped) Res.string.canvas_ungroup else Res.string.canvas_group,
                count >= 2 || grouped,
            ),
            Triple(ArrangeAction.FRONT, Res.string.canvas_front, count >= 1),
            Triple(ArrangeAction.BACK, Res.string.canvas_back, count >= 1),
        ).forEach { (action, label, enabled) ->
            ActionChip(label = stringResource(label), onClick = { arrange(action) }, enabled = enabled)
        }
    }
    // Exact numbers for one item; a locked one stays where it is.
    state.selected?.takeIf { !it.locked && state.selection.size == 1 }?.let { single ->
        TransformSection(single, measureBox(single), options, onIntent)
    }
    BasicText(
        text = stringResource(Res.string.canvas_select_hint),
        style = AppTheme.typography.caption.copy(color = AppTheme.colors.muted),
        modifier = Modifier.padding(top = AppTheme.spacing.spacing12),
    )
}

@Composable
private fun LassoPanel(options: CanvasToolOptions, onOptions: (CanvasToolOptions) -> Unit) {
    val lasso = options.lasso
    PanelSectionLabel(stringResource(Res.string.canvas_section_shape), first = true)
    SegmentedButton(
        options = listOf(
            stringResource(Res.string.canvas_freeform),
            stringResource(Res.string.canvas_rectangle),
        ).map { SegmentedOption(it) },
        selectedIndex = LassoShape.entries.indexOf(lasso.shape),
        onSelect = { onOptions(options.copy(lasso = lasso.copy(shape = LassoShape.entries[it]))) },
    )
    PanelSectionLabel(stringResource(Res.string.canvas_section_picks_up))
    SegmentedButton(
        options = listOf(
            stringResource(Res.string.canvas_everything),
            stringResource(Res.string.canvas_ink_only),
            stringResource(Res.string.canvas_objects),
        ).map { SegmentedOption(it) },
        selectedIndex = LassoPicks.entries.indexOf(lasso.picks),
        onSelect = { onOptions(options.copy(lasso = lasso.copy(picks = LassoPicks.entries[it]))) },
    )
    Box(Modifier.padding(top = AppTheme.spacing.spacing04)) {
        ToggleRow(
            label = stringResource(Res.string.canvas_include_partial),
            checked = lasso.partial,
            onCheckedChange = {
                onOptions(options.copy(lasso = lasso.copy(partial = it)))
            },
        )
    }
}

@Composable
private fun PenPanel(options: CanvasToolOptions, onOptions: (CanvasToolOptions) -> Unit) {
    val pen = options.pen
    PanelSectionLabel(stringResource(Res.string.canvas_section_pen_type), first = true)
    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06)) {
        listOf(
            Triple(
                PenType.BALLPOINT,
                vectorResource(IconsRes.drawable.ic_edit_outlined),
                Res.string.canvas_pen_ballpoint,
            ),
            Triple(
                PenType.FOUNTAIN,
                vectorResource(IconsRes.drawable.ic_draw_outlined),
                Res.string.canvas_pen_fountain,
            ),
            Triple(PenType.BRUSH, vectorResource(IconsRes.drawable.ic_brush_outlined), Res.string.canvas_pen_brush),
            Triple(PenType.PENCIL, vectorResource(IconsRes.drawable.ic_create), Res.string.canvas_pen_pencil),
        ).forEach { (type, icon, label) ->
            OptionTile(
                icon = icon,
                label = stringResource(label),
                active = pen.type == type,
                onClick = { onOptions(options.copy(pen = pen.copy(type = type))) },
                modifier = Modifier.weight(1f),
            )
        }
    }
    PanelSectionLabel(stringResource(Res.string.canvas_section_color))
    InkSwatches(
        selected = pen.ink,
        custom = pen.custom,
        mixes = options.mixedInks,
        onPick = { onOptions(options.copy(pen = pen.copy(ink = it, custom = null))) },
        onReuse = { onOptions(options.copy(pen = pen.copy(custom = it))) },
        onMix = { onOptions(options.copy(pen = pen.copy(custom = it), mixedInks = mixedInto(options.mixedInks, it))) },
        size = PANEL_SWATCH,
    )
    Box(Modifier.height(4.dp))
    SliderRow(
        label = stringResource(Res.string.canvas_width),
        value = rangeFraction(pen.width, PEN_WIDTH),
        onValueChange = { onOptions(options.copy(pen = pen.copy(width = rangeValue(it, PEN_WIDTH)))) },
        valueText = stringResource(Res.string.canvas_px, pen.width.roundToInt()),
    )
    PercentSlider(Res.string.canvas_opacity, pen.opacity) { onOptions(options.copy(pen = pen.copy(opacity = it))) }
    PercentSlider(Res.string.canvas_smoothing, pen.smoothing) {
        onOptions(options.copy(pen = pen.copy(smoothing = it)))
    }
    ToggleRow(
        label = stringResource(Res.string.canvas_pressure),
        checked = pen.pressure,
        onCheckedChange = {
            onOptions(options.copy(pen = pen.copy(pressure = it)))
        },
    )
}

@Composable
private fun HighlighterPanel(options: CanvasToolOptions, onOptions: (CanvasToolOptions) -> Unit) {
    val marker = options.highlighter
    PanelSectionLabel(stringResource(Res.string.canvas_section_color), first = true)
    SwatchGrid {
        paletteSlots(options.mixedHighlights, HighlightPalette).forEach { slot ->
            PaletteSwatch(
                slot = slot,
                custom = marker.custom,
                isPreset = { it == marker.color },
                presetColor = ::highlightColor,
                presetLabel = { stringResource(it.label()) },
                onPick = { onOptions(options.copy(highlighter = marker.copy(color = it, custom = null))) },
                onReuse = { onOptions(options.copy(highlighter = marker.copy(custom = it))) },
                size = PANEL_SWATCH,
            )
        }
        CustomColorSwatch(current = null, size = PANEL_SWATCH, startFrom = marker.custom) {
            onOptions(
                options.copy(
                    highlighter = marker.copy(custom = it),
                    mixedHighlights = mixedInto(options.mixedHighlights, it),
                ),
            )
        }
    }
    Box(Modifier.height(4.dp))
    SliderRow(
        label = stringResource(Res.string.canvas_width),
        value = rangeFraction(marker.width, HIGHLIGHTER_WIDTH),
        onValueChange = {
            onOptions(options.copy(highlighter = marker.copy(width = rangeValue(it, HIGHLIGHTER_WIDTH))))
        },
        valueText = stringResource(Res.string.canvas_px, marker.width.roundToInt()),
    )
    PercentSlider(Res.string.canvas_opacity, marker.opacity) {
        onOptions(options.copy(highlighter = marker.copy(opacity = it)))
    }
    ToggleRow(
        label = stringResource(Res.string.canvas_straight_only),
        checked = marker.straightOnly,
        onCheckedChange = {
            onOptions(options.copy(highlighter = marker.copy(straightOnly = it)))
        },
    )
    ToggleRow(
        label = stringResource(Res.string.canvas_draw_behind),
        checked = marker.behindInk,
        onCheckedChange = {
            onOptions(options.copy(highlighter = marker.copy(behindInk = it)))
        },
    )
}

/** Eraser, with Clear page at the foot — pressable while the page has anything on it. */
@Composable
private fun EraserPanel(state: CanvasUiState, onIntent: (CanvasIntent) -> Unit) {
    val options = state.options
    val onOptions: (CanvasToolOptions) -> Unit = { onIntent(CanvasIntent.SetOptions(it)) }
    val eraser = options.eraser
    val canClear = state.page.elements.isNotEmpty()
    val colors = AppTheme.colors
    PanelSectionLabel(stringResource(Res.string.canvas_section_mode), first = true)
    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06)) {
        listOf(
            Triple(
                EraserMode.STROKE,
                vectorResource(IconsRes.drawable.ic_gesture_outlined),
                Res.string.canvas_erase_stroke,
            ),
            Triple(
                EraserMode.PIXEL,
                vectorResource(IconsRes.drawable.ic_panorama_fish_eye_outlined),
                Res.string.canvas_erase_pixel,
            ),
            Triple(
                EraserMode.AREA,
                vectorResource(IconsRes.drawable.ic_crop_free_outlined),
                Res.string.canvas_erase_area,
            ),
        ).forEach { (mode, icon, label) ->
            OptionTile(
                icon = icon,
                label = stringResource(label),
                active = eraser.mode == mode,
                onClick = { onOptions(options.copy(eraser = eraser.copy(mode = mode))) },
                modifier = Modifier.weight(1f),
            )
        }
    }
    Box(Modifier.height(4.dp))
    SliderRow(
        label = stringResource(Res.string.canvas_size),
        value = rangeFraction(eraser.size, ERASER_SIZE),
        onValueChange = { onOptions(options.copy(eraser = eraser.copy(size = rangeValue(it, ERASER_SIZE)))) },
        valueText = stringResource(Res.string.canvas_px, eraser.size.roundToInt()),
    )
    ToggleRow(
        label = stringResource(Res.string.canvas_erase_highlighter_only),
        checked = eraser.highlighterOnly,
        onCheckedChange = {
            onOptions(options.copy(eraser = eraser.copy(highlighterOnly = it)))
        },
    )
    StandardButton(
        text = stringResource(Res.string.canvas_clear_page),
        onClick = { onIntent(CanvasIntent.ClearPage) },
        modifier = Modifier.padding(top = AppTheme.spacing.spacing12),
        hierarchy = ButtonHierarchy.Secondary,
        intent = ButtonIntent.Critical,
        enabled = canClear,
        fullWidth = true,
    )
}

/** A labelled 0–100% slider over a 0–1 value. */
@Composable
internal fun PercentSlider(
    label: StringResource,
    value: Float,
    onValue: (Float) -> Unit,
) {
    SliderRow(
        label = stringResource(label),
        value = value,
        onValueChange = onValue,
        valueText = stringResource(Res.string.canvas_percent, (value * PERCENT).roundToInt()),
    )
}

private const val PERCENT = 100

/** How faded a control is while it has nothing to act on. */
internal const val DISABLED_ALPHA = 0.4f

private const val MIN_TO_DISTRIBUTE = 3

/** Each slider's range, set so the design's default lands where the design draws its knob. */
internal val PEN_WIDTH = 0f..14f
internal val HIGHLIGHTER_WIDTH = 6f..26f
internal val ERASER_SIZE = 4f..54f
internal val BORDER_WIDTH = 0f..10f

/** How far a shape can lean either way, in degrees; past 45 it stops reading as the shape. */
internal val SKEW = -45f..45f
internal val LINE_WIDTH = 1f..11f
