package com.church.presenter.churchpresentermobile.ui.canvas

import androidx.compose.foundation.background
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.model.IconButtonSize
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_camera_alt_outlined
import com.church.presenter.churchpresentermobile.icons.ic_content_paste_outlined
import com.church.presenter.churchpresentermobile.icons.ic_drag_indicator_outlined
import com.church.presenter.churchpresentermobile.icons.ic_folder_outlined
import com.church.presenter.churchpresentermobile.icons.ic_lock_outlined
import com.church.presenter.churchpresentermobile.icons.ic_photo_library_outlined
import com.church.presenter.churchpresentermobile.icons.ic_visibility_off_outlined
import com.church.presenter.churchpresentermobile.icons.ic_visibility_outlined
import org.jetbrains.compose.resources.vectorResource
import com.church.presenter.churchpresentermobile.composables.surface.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.canvas_drag_hint
import com.church.presenter.churchpresentermobile.strings.canvas_files_hint
import com.church.presenter.churchpresentermobile.strings.canvas_hide
import com.church.presenter.churchpresentermobile.strings.canvas_insert_image
import com.church.presenter.churchpresentermobile.strings.canvas_layer_reorder
import com.church.presenter.churchpresentermobile.strings.canvas_layers
import com.church.presenter.churchpresentermobile.strings.canvas_layers_done
import com.church.presenter.churchpresentermobile.strings.canvas_paste_clipboard
import com.church.presenter.churchpresentermobile.strings.canvas_paste_clipboard_hint
import com.church.presenter.churchpresentermobile.strings.canvas_photo_library
import com.church.presenter.churchpresentermobile.strings.canvas_photo_library_hint
import com.church.presenter.churchpresentermobile.strings.canvas_replace_image
import com.church.presenter.churchpresentermobile.strings.canvas_show
import com.church.presenter.churchpresentermobile.strings.canvas_source_files
import com.church.presenter.churchpresentermobile.strings.canvas_take_photo
import com.church.presenter.churchpresentermobile.strings.canvas_take_photo_hint
import com.church.presenter.churchpresentermobile.strings.canvas_unlock
import com.church.presenter.churchpresentermobile.model.CanvasElement
import com.church.presenter.churchpresentermobile.model.CanvasTool
import com.church.presenter.churchpresentermobile.model.ImageSource
import com.church.presenter.churchpresentermobile.model.InkKind
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.viewmodel.CanvasIntent
import com.church.presenter.churchpresentermobile.viewmodel.CanvasPanel
import com.church.presenter.churchpresentermobile.viewmodel.CanvasUiState
import com.church.presenter.churchpresentermobile.viewmodel.PickableSources
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The page's elements, top-most first, as the design's Layers panel lists them.
 *
 * Tapping a row selects that element; the lock (shown only on a locked element)
 * unlocks it, the eye hides or shows it, and dragging a row by its handle moves
 * it up or down the drawing order.
 */
@Composable
internal fun LayersPanel(state: CanvasUiState, onIntent: (CanvasIntent) -> Unit, modifier: Modifier = Modifier) {
    val colors = canvasColors
    Column(
        modifier = modifier
            .testTag(CanvasTags.LAYERS_PANEL)
            .width(310.dp)
            .fillMaxHeight()
            .floatingPanel(colors, RoundedCornerShape(18.dp)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(
                start = AppTheme.spacing.spacing16,
                end = AppTheme.spacing.spacing16,
                top = AppTheme.spacing.spacing16,
                bottom = AppTheme.spacing.spacing12,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(Res.string.canvas_layers),
                color = colors.text,
                style = AppTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
            StandardButton(
                text = stringResource(Res.string.canvas_layers_done),
                onClick = { onIntent(CanvasIntent.ShowPanel(CanvasPanel.NONE)) },
                modifier = Modifier.testTag(CanvasTags.LAYERS_DONE),
                hierarchy = ButtonHierarchy.Tertiary,
            )
        }
        HorizontalDivider()
        val list = rememberLazyListState()
        val drag = remember { LayerDrag() }
        LazyColumn(
            state = list,
            modifier = Modifier
                .padding(AppTheme.spacing.spacing08)
                .reorderLayers(list, HANDLE_ZONE, drag) { id, steps -> onIntent(CanvasIntent.MoveLayer(id, steps)) },
        ) {
            items(state.page.elements.asReversed(), key = { it.id }) { element ->
                val dragged = drag.id == element.id
                LayerRow(
                    element = element,
                    selected = element.id in state.selectedIds,
                    onIntent = onIntent,
                    modifier = Modifier
                        .zIndex(if (dragged) 1f else 0f)
                        .graphicsLayer { translationY = if (dragged) drag.offset else 0f },
                )
            }
        }
    }
}

/** The strip down a layer row's leading edge that drags it: the handle and the row's padding round it. */
private val HANDLE_ZONE = 40.dp

@Composable
private fun LayerRow(
    element: CanvasElement,
    selected: Boolean,
    onIntent: (CanvasIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = canvasColors
    val shape = RoundedCornerShape(11.dp)
    val spec = element.tool().spec()
    Row(
        modifier = modifier
            .testTag(CanvasTags.layer(element.id))
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) colors.accentTint else Color.Transparent)
            .border(1.dp, if (selected) colors.accentBorder else Color.Transparent, shape)
            .semantics { this.selected = selected }
            .clickable { onIntent(CanvasIntent.Select(element.id)) }
            .padding(AppTheme.spacing.spacing10),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
    ) {
        Icon(
            vectorResource(IconsRes.drawable.ic_drag_indicator_outlined),
            contentDescription = stringResource(Res.string.canvas_layer_reorder),
            tint = colors.muted,
            modifier = Modifier.size(16.dp),
        )
        Box(
            modifier = Modifier.size(34.dp).clip(RoundedCornerShape(9.dp)).background(colors.control),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                vectorResource(spec.icon),
                contentDescription = null,
                tint = colors.secondary,
                modifier = Modifier.size(18.dp),
            )
        }
        Text(
            text = element.layerName(),
            color = if (selected) colors.accent else colors.text,
            style = if (selected) AppTheme.typography.bodyMediumBold else AppTheme.typography.bodyMediumMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (element.locked) {
            IconButton(
                icon = vectorResource(IconsRes.drawable.ic_lock_outlined),
                contentDescription = stringResource(Res.string.canvas_unlock),
                onClick = { onIntent(CanvasIntent.ToggleLock(element.id)) },
                modifier = Modifier.testTag(CanvasTags.layerLock(element.id)),
                size = IconButtonSize.ExtraSmall,
            )
        }
        IconButton(
            icon = vectorResource(
                if (element.hidden) IconsRes.drawable.ic_visibility_off_outlined
                else IconsRes.drawable.ic_visibility_outlined,
            ),
            contentDescription = stringResource(if (element.hidden) Res.string.canvas_show else Res.string.canvas_hide),
            onClick = { onIntent(CanvasIntent.ToggleHidden(element.id)) },
            modifier = Modifier.testTag(CanvasTags.layerVisibility(element.id)),
            size = IconButtonSize.ExtraSmall,
        )
    }
}

/** What a layer row calls [this]: its own name, a picture's file name, or the name of its kind. */
@Composable
private fun CanvasElement.layerName(): String =
    label ?: (this as? CanvasElement.Image)?.fileName ?: kindLabel()?.let { stringResource(it) }.orEmpty()

/** The tool [this] would have been made with, for its icon in the Layers panel. */
private fun CanvasElement.tool(): CanvasTool = when (this) {
    is CanvasElement.Text -> CanvasTool.TEXT
    is CanvasElement.Ink -> when (kind) {
        InkKind.PEN -> CanvasTool.PEN
        InkKind.HIGHLIGHTER -> CanvasTool.HIGHLIGHTER
        InkKind.ARROW -> CanvasTool.LINE
        InkKind.ERASER -> CanvasTool.ERASER
    }
    is CanvasElement.Image -> CanvasTool.IMAGE
    is CanvasElement.Shape -> CanvasTool.SHAPES
    is CanvasElement.Sticky -> CanvasTool.STICKY
}

/**
 * Where a picture can come from, shown while the image tool is out or after
 * Replace. Picking a source brings a picture in from it — or, for Replace, puts it
 * in the selected picture's place — and makes it the image tool's default.
 * Only the sources this device can pick from are offered ([PickableSources]).
 */
@Composable
internal fun InsertImagePanel(state: CanvasUiState, onIntent: (CanvasIntent) -> Unit, modifier: Modifier = Modifier) {
    val colors = canvasColors
    val image = state.options.image
    Column(
        modifier = modifier
            .testTag(CanvasTags.INSERT_PANEL)
            .width(330.dp)
            .floatingPanel(colors, RoundedCornerShape(18.dp))
            .padding(AppTheme.spacing.spacing16),
    ) {
        Text(
            stringResource(
                if (state.replaceTarget != null) Res.string.canvas_replace_image else Res.string.canvas_insert_image,
            ).uppercase(),
            color = colors.muted,
            style = AppTheme.typography.overline,
            modifier = Modifier.padding(
                start = AppTheme.spacing.spacing04,
                end = AppTheme.spacing.spacing04,
                top = AppTheme.spacing.spacing02,
                bottom = AppTheme.spacing.spacing10,
            ),
        )
        listOf(
            InsertRow(
                ImageSource.CLIPBOARD,
                vectorResource(IconsRes.drawable.ic_content_paste_outlined),
                Res.string.canvas_paste_clipboard,
                Res.string.canvas_paste_clipboard_hint,
            ),
            InsertRow(
                ImageSource.PHOTOS,
                vectorResource(IconsRes.drawable.ic_photo_library_outlined),
                Res.string.canvas_photo_library,
                Res.string.canvas_photo_library_hint,
            ),
            InsertRow(
                ImageSource.CAMERA,
                vectorResource(IconsRes.drawable.ic_camera_alt_outlined),
                Res.string.canvas_take_photo,
                Res.string.canvas_take_photo_hint,
            ),
            InsertRow(
                ImageSource.FILES,
                vectorResource(IconsRes.drawable.ic_folder_outlined),
                Res.string.canvas_source_files,
                Res.string.canvas_files_hint,
            ),
        ).filter { it.source in PickableSources }.forEach { row ->
            InsertSource(row, active = image.source == row.source) {
                onIntent(CanvasIntent.SetOptions(state.options.copy(image = image.copy(source = row.source))))
                onIntent(CanvasIntent.InsertImage(row.source))
            }
        }
        Text(
            text = stringResource(Res.string.canvas_drag_hint),
            color = colors.muted,
            style = AppTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(top = AppTheme.spacing.spacing12)
                .fillMaxWidth()
                .drawBehind {
                    drawRoundRect(
                        color = colors.accentBorder,
                        cornerRadius = CornerRadius(12.dp.toPx()),
                        style = Stroke(
                            width = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())),
                        ),
                    )
                }
                .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing12),
        )
    }
}

private class InsertRow(
    val source: ImageSource,
    val icon: ImageVector,
    val title: StringResource,
    val hint: StringResource,
)

@Composable
private fun InsertSource(row: InsertRow, active: Boolean, onClick: () -> Unit) {
    val colors = canvasColors
    val shape = RoundedCornerShape(13.dp)
    Row(
        modifier = Modifier
            .testTag(CanvasTags.insertSource(row.source))
            .fillMaxWidth()
            .clip(shape)
            .background(if (active) colors.accentTint else Color.Transparent)
            .border(1.dp, if (active) colors.accentBorder else Color.Transparent, shape)
            .semantics { selected = active }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing16),
    ) {
        Box(
            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(colors.control),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                row.icon,
                contentDescription = null,
                tint = if (active) colors.accent else colors.secondary,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06)) {
            Text(stringResource(row.title), color = colors.text, style = AppTheme.typography.labelLarge)
            Text(stringResource(row.hint), color = colors.muted, style = AppTheme.typography.caption)
        }
    }
}
