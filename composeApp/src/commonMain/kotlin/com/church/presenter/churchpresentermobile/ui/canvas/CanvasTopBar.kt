package com.church.presenter.churchpresentermobile.ui.canvas

import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import androidx.compose.foundation.background
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.surface.VerticalDivider
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.model.IconButtonSize
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_add_outlined
import com.church.presenter.churchpresentermobile.icons.ic_arrow_back_ios_outlined
import com.church.presenter.churchpresentermobile.icons.ic_cast_connected_outlined
import com.church.presenter.churchpresentermobile.icons.ic_cast_outlined
import com.church.presenter.churchpresentermobile.icons.ic_layers_outlined
import com.church.presenter.churchpresentermobile.icons.ic_redo_outlined
import com.church.presenter.churchpresentermobile.icons.ic_remove_outlined
import com.church.presenter.churchpresentermobile.icons.ic_undo_outlined
import org.jetbrains.compose.resources.vectorResource
import com.church.presenter.churchpresentermobile.composables.surface.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.canvas_end_live
import com.church.presenter.churchpresentermobile.strings.canvas_go_live
import com.church.presenter.churchpresentermobile.strings.canvas_layers
import com.church.presenter.churchpresentermobile.strings.canvas_live_failed
import com.church.presenter.churchpresentermobile.strings.canvas_live_unsupported
import com.church.presenter.churchpresentermobile.strings.canvas_picture_failed
import com.church.presenter.churchpresentermobile.strings.canvas_not_approved
import com.church.presenter.churchpresentermobile.strings.canvas_not_saved
import com.church.presenter.churchpresentermobile.strings.canvas_redo
import com.church.presenter.churchpresentermobile.strings.canvas_saved
import com.church.presenter.churchpresentermobile.strings.canvas_saving
import com.church.presenter.churchpresentermobile.strings.canvas_subtitle
import com.church.presenter.churchpresentermobile.strings.canvas_undo
import com.church.presenter.churchpresentermobile.strings.canvas_untitled
import com.church.presenter.churchpresentermobile.strings.canvas_waiting_approval
import com.church.presenter.churchpresentermobile.strings.canvas_zoom_in
import com.church.presenter.churchpresentermobile.strings.canvas_zoom_out
import com.church.presenter.churchpresentermobile.strings.canvas_zoom_value
import com.church.presenter.churchpresentermobile.strings.tab_more
import com.church.presenter.churchpresentermobile.model.zoomedIn
import com.church.presenter.churchpresentermobile.model.zoomedOut
import com.church.presenter.churchpresentermobile.viewmodel.CanvasIntent
import com.church.presenter.churchpresentermobile.viewmodel.CanvasPanel
import com.church.presenter.churchpresentermobile.viewmodel.CanvasUiState
import com.church.presenter.churchpresentermobile.viewmodel.LiveNote
import com.church.presenter.churchpresentermobile.viewmodel.SaveStatus
import org.jetbrains.compose.resources.stringResource

/**
 * The canvas's bar: back to More, the canvas's name and page, undo and redo on the
 * left; zoom, layers, more and Go Live on the right.
 *
 * Draws its own back link rather than using the app's [com.church.presenter.churchpresentermobile.ui.ScreenHeader]:
 * the design names where Back goes ("‹ More") beside a two-line title, which the
 * shared header has no shape for.
 */
@Composable
internal fun CanvasTopBar(
    state: CanvasUiState,
    onIntent: (CanvasIntent) -> Unit,
    onBack: () -> Unit,
    canProject: Boolean,
) {
    val colors = canvasColors
    Column(modifier = Modifier.fillMaxWidth().background(colors.chrome).statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().height(62.dp).padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            BackLink(onBack)
            VerticalDivider()
            Column(
                modifier = Modifier.padding(start = 6.dp).widthIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = state.document.title ?: stringResource(Res.string.canvas_untitled),
                    color = colors.text,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.025).em,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val saveNote = when (state.saveStatus) {
                    SaveStatus.NONE -> null
                    SaveStatus.SAVED -> Res.string.canvas_saved
                    SaveStatus.SAVING -> Res.string.canvas_saving
                    SaveStatus.FAILED -> Res.string.canvas_not_saved
                }?.let { stringResource(it) }
                val liveNote = when (state.liveNote) {
                    LiveNote.DECLINED -> Res.string.canvas_not_approved
                    LiveNote.FAILED -> Res.string.canvas_live_failed
                    LiveNote.UNSUPPORTED -> Res.string.canvas_live_unsupported
                    null -> null
                }?.let { stringResource(it) }
                Text(
                    text = listOfNotNull(
                        stringResource(Res.string.canvas_subtitle, state.pageIndex + 1, state.document.pages.size),
                        saveNote,
                        stringResource(Res.string.canvas_picture_failed).takeIf { state.pictureFailed },
                    ).joinToString(" · "),
                    color = colors.muted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                )
                // Why Go Live did not stay up, in the danger red: in the grey subtitle
                // it read as the button merely flashing.
                if (liveNote != null) {
                    Text(
                        text = liveNote,
                        color = colors.danger,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag(CanvasTags.LIVE_NOTE),
                    )
                }
            }
            UndoRedo(state, onIntent)
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ZoomControl(state.zoom, onIntent)
                BarIcon(
                    icon = vectorResource(IconsRes.drawable.ic_layers_outlined),
                    description = stringResource(Res.string.canvas_layers),
                    tag = CanvasTags.LAYERS,
                    active = state.panel == CanvasPanel.LAYERS,
                    onClick = {
                        val next = if (state.panel == CanvasPanel.LAYERS) CanvasPanel.NONE else CanvasPanel.LAYERS
                        onIntent(CanvasIntent.ShowPanel(next))
                    },
                )
                CanvasMoreMenu(state, onIntent)
                // End Live always works; Go Live only where there is somewhere to project to.
                GoLiveButton(
                    live = state.live,
                    waiting = state.awaitingApproval,
                    enabled = state.live || canProject,
                ) {
                    onIntent(CanvasIntent.SetLive(!state.live))
                }
            }
        }
        HorizontalDivider()
    }
}

/** "‹ More": the way back to the launcher, in the accent, named for where it goes. */

/** Undo and redo, side by side; each is greyed out when there is nothing to step to. */
@Composable
private fun UndoRedo(state: CanvasUiState, onIntent: (CanvasIntent) -> Unit) {
    Row(modifier = Modifier.padding(start = AppTheme.spacing.spacing08)) {
        IconButton(
            icon = vectorResource(IconsRes.drawable.ic_undo_outlined),
            contentDescription = stringResource(Res.string.canvas_undo),
            onClick = { onIntent(CanvasIntent.Undo) },
            modifier = Modifier.testTag(CanvasTags.UNDO),
            size = IconButtonSize.ExtraSmall,
            enabled = state.canUndo,
        )
        IconButton(
            icon = vectorResource(IconsRes.drawable.ic_redo_outlined),
            contentDescription = stringResource(Res.string.canvas_redo),
            onClick = { onIntent(CanvasIntent.Redo) },
            modifier = Modifier.testTag(CanvasTags.REDO),
            size = IconButtonSize.ExtraSmall,
            enabled = state.canRedo,
        )
    }
}

@Composable
private fun BackLink(onBack: () -> Unit) {
    val colors = canvasColors
    Row(
        modifier = Modifier
            .testTag(CanvasTags.BACK)
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onBack)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // The label beside it says where Back goes, so the arrow needs no description of its own.
        Icon(
            vectorResource(IconsRes.drawable.ic_arrow_back_ios_outlined),
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier.size(18.dp),
        )
        Text(
            stringResource(Res.string.tab_more),
            color = colors.accent,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** A 40dp square icon button of the bar; [active] wears the accent, as a toggled panel button should. */
@Composable
internal fun BarIcon(
    icon: ImageVector,
    description: String,
    tag: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    active: Boolean = false,
) {
    val colors = canvasColors
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .testTag(tag)
            .size(40.dp)
            .clip(shape)
            .background(if (active) colors.accentTint else Color.Transparent)
            .border(1.dp, if (active) colors.accentBorder else Color.Transparent, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .alpha(if (enabled) 1f else DISABLED_ALPHA),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, tint = if (active) colors.accent else colors.secondary, modifier = Modifier.size(20.dp))
    }
}

/** − 100% +, in one rounded well. */
@Composable
private fun ZoomControl(zoom: Int, onIntent: (CanvasIntent) -> Unit) {
    val colors = canvasColors
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .height(36.dp)
            .clip(shape)
            .background(colors.control)
            .border(1.dp, colors.border, shape)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        IconButton(
            icon = vectorResource(IconsRes.drawable.ic_remove_outlined),
            contentDescription = stringResource(Res.string.canvas_zoom_out),
            onClick = { onIntent(CanvasIntent.SetZoom(zoomedOut(zoom))) },
            modifier = Modifier.testTag(CanvasTags.ZOOM_OUT),
            size = IconButtonSize.ExtraSmall,
        )
        Text(
            text = stringResource(Res.string.canvas_zoom_value, zoom),
            color = colors.text,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 46.dp).testTag(CanvasTags.ZOOM_VALUE),
        )
        IconButton(
            icon = vectorResource(IconsRes.drawable.ic_add_outlined),
            contentDescription = stringResource(Res.string.canvas_zoom_in),
            onClick = { onIntent(CanvasIntent.SetZoom(zoomedIn(zoom))) },
            modifier = Modifier.testTag(CanvasTags.ZOOM_IN),
            size = IconButtonSize.ExtraSmall,
        )
    }
}

/**
 * Go Live, which turns into End Live — in the danger red — while the canvas is on
 * screen, and reads "Waiting for approval…" while the desktop operator decides.
 * Pressing it then withdraws the request.
 */
@Composable
private fun GoLiveButton(live: Boolean, waiting: Boolean, enabled: Boolean, onClick: () -> Unit) {
    StandardButton(
        text = stringResource(
            when {
                waiting -> Res.string.canvas_waiting_approval
                live -> Res.string.canvas_end_live
                else -> Res.string.canvas_go_live
            },
        ),
        onClick = onClick,
        modifier = Modifier.testTag(CanvasTags.GO_LIVE),
        intent = if (live) ButtonIntent.Critical else ButtonIntent.Default,
        icon = vectorResource(
            if (live) IconsRes.drawable.ic_cast_connected_outlined else IconsRes.drawable.ic_cast_outlined,
        ),
        enabled = enabled,
    )
}
