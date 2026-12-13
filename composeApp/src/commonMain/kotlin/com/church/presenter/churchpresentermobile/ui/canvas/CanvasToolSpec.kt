package com.church.presenter.churchpresentermobile.ui.canvas

import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_border_color_outlined
import com.church.presenter.churchpresentermobile.icons.ic_category_outlined
import com.church.presenter.churchpresentermobile.icons.ic_cleaning_services_outlined
import com.church.presenter.churchpresentermobile.icons.ic_edit_outlined
import com.church.presenter.churchpresentermobile.icons.ic_highlight_alt_outlined
import com.church.presenter.churchpresentermobile.icons.ic_image_outlined
import com.church.presenter.churchpresentermobile.icons.ic_near_me_outlined
import com.church.presenter.churchpresentermobile.icons.ic_north_east_outlined
import com.church.presenter.churchpresentermobile.icons.ic_sticky_note2_outlined
import com.church.presenter.churchpresentermobile.icons.ic_title_outlined
import org.jetbrains.compose.resources.vectorResource
import androidx.compose.ui.graphics.vector.ImageVector
import churchpresentermobile.composeapp.generated.resources.Res
import churchpresentermobile.composeapp.generated.resources.canvas_tool_eraser
import churchpresentermobile.composeapp.generated.resources.canvas_tool_highlighter
import churchpresentermobile.composeapp.generated.resources.canvas_tool_image
import churchpresentermobile.composeapp.generated.resources.canvas_tool_lasso
import churchpresentermobile.composeapp.generated.resources.canvas_tool_line
import churchpresentermobile.composeapp.generated.resources.canvas_tool_pen
import churchpresentermobile.composeapp.generated.resources.canvas_tool_select
import churchpresentermobile.composeapp.generated.resources.canvas_tool_shapes
import churchpresentermobile.composeapp.generated.resources.canvas_tool_sticky
import churchpresentermobile.composeapp.generated.resources.canvas_tool_text
import com.church.presenter.churchpresentermobile.model.CanvasTool
import org.jetbrains.compose.resources.StringResource

/**
 * A tool's name and icon, shared by the rail, the options panel's title and the
 * Layers panel, so one tool cannot wear two icons on one screen.
 *
 * @param mirrored Draws the icon flipped left-to-right. Material's pointer
 *   ([vectorResource(IconsRes.drawable.ic_near_me_outlined)]) points up and right; a selection cursor points up and left.
 */
internal data class CanvasToolSpec(
    val label: StringResource,
    val icon: ImageVector,
    val mirrored: Boolean = false,
)

internal fun CanvasTool.spec(): CanvasToolSpec = when (this) {
    CanvasTool.SELECT -> CanvasToolSpec(Res.string.canvas_tool_select, vectorResource(IconsRes.drawable.ic_near_me_outlined), mirrored = true)
    CanvasTool.LASSO -> CanvasToolSpec(Res.string.canvas_tool_lasso, vectorResource(IconsRes.drawable.ic_highlight_alt_outlined))
    CanvasTool.PEN -> CanvasToolSpec(Res.string.canvas_tool_pen, vectorResource(IconsRes.drawable.ic_edit_outlined))
    CanvasTool.HIGHLIGHTER -> CanvasToolSpec(Res.string.canvas_tool_highlighter, vectorResource(IconsRes.drawable.ic_border_color_outlined))
    CanvasTool.ERASER -> CanvasToolSpec(Res.string.canvas_tool_eraser, vectorResource(IconsRes.drawable.ic_cleaning_services_outlined))
    CanvasTool.SHAPES -> CanvasToolSpec(Res.string.canvas_tool_shapes, vectorResource(IconsRes.drawable.ic_category_outlined))
    CanvasTool.LINE -> CanvasToolSpec(Res.string.canvas_tool_line, vectorResource(IconsRes.drawable.ic_north_east_outlined))
    CanvasTool.TEXT -> CanvasToolSpec(Res.string.canvas_tool_text, vectorResource(IconsRes.drawable.ic_title_outlined))
    CanvasTool.STICKY -> CanvasToolSpec(Res.string.canvas_tool_sticky, vectorResource(IconsRes.drawable.ic_sticky_note2_outlined))
    CanvasTool.IMAGE -> CanvasToolSpec(Res.string.canvas_tool_image, vectorResource(IconsRes.drawable.ic_image_outlined))
}

/**
 * The rail's groups, top to bottom: picking things, drawing freehand, placing
 * things. The design draws a hairline between each.
 */
internal val CanvasToolGroups: List<List<CanvasTool>> = listOf(
    listOf(CanvasTool.SELECT, CanvasTool.LASSO),
    listOf(CanvasTool.PEN, CanvasTool.HIGHLIGHTER, CanvasTool.ERASER),
    listOf(CanvasTool.SHAPES, CanvasTool.LINE, CanvasTool.TEXT, CanvasTool.STICKY, CanvasTool.IMAGE),
)
