package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_cast
import com.church.presenter.churchpresentermobile.icons.ic_checklist_outlined
import com.church.presenter.churchpresentermobile.icons.ic_playlist_add
import org.jetbrains.compose.resources.vectorResource
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import churchpresentermobile.composeapp.generated.resources.Res
import churchpresentermobile.composeapp.generated.resources.cd_cast
import churchpresentermobile.composeapp.generated.resources.cd_select
import churchpresentermobile.composeapp.generated.resources.cd_waiting_for_desktop
import churchpresentermobile.composeapp.generated.resources.label_add_to_schedule
import com.church.presenter.churchpresentermobile.ui.theme.AppDimens
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import org.jetbrains.compose.resources.stringResource

/**
 * Vertical FAB stack shown bottom-right on content screens (Songs detail,
 * Bible verses, Media, Presentation). Order top→bottom:
 *   1. Select (multi-select) — elevated neutral surface, checklist icon.
 *   2. Add to schedule — amber, list+plus icon (primary queue action).
 *   3. Cast / Project — accent, monitor+wifi icon, with a red count badge.
 *
 * Each action is optional; pass null to hide that FAB.
 */
@Composable
fun FabStack(
    modifier: Modifier = Modifier,
    onSelect: (() -> Unit)? = null,
    onAddToSchedule: (() -> Unit)? = null,
    onCast: (() -> Unit)? = null,
    castBadgeCount: Int = 0,
    /** A schedule request is waiting on the desktop: spin, and take no more taps. */
    scheduleBusy: Boolean = false,
    /** A Go Live (or clear) request is waiting on the desktop. */
    castBusy: Boolean = false,
) {
    val colors = LocalAppColors.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        onSelect?.let {
            SquareFab(
                modifier = Modifier.testTag(UiTags.FAB_SELECT),
                icon = vectorResource(IconsRes.drawable.ic_checklist_outlined),
                contentDescription = stringResource(Res.string.cd_select),
                containerColor = colors.surfaceElevated,
                iconColor = colors.accent,
                shadowColor = if (colors.isDark) Color.Black.copy(alpha = 0.5f) else Color.Black.copy(alpha = 0.18f),
                onClick = it,
            )
        }
        onAddToSchedule?.let {
            SquareFab(
                modifier = Modifier.testTag(UiTags.FAB_ADD_TO_SCHEDULE),
                icon = vectorResource(IconsRes.drawable.ic_playlist_add),
                contentDescription = stringResource(Res.string.label_add_to_schedule),
                containerColor = colors.amber,
                iconColor = colors.amberStroke,
                shadowColor = colors.amber.copy(alpha = if (colors.isDark) 0.4f else 0.45f),
                onClick = it,
                busy = scheduleBusy,
            )
        }
        onCast?.let {
            Box {
                SquareFab(
                    modifier = Modifier.testTag(UiTags.FAB_CAST),
                    icon = vectorResource(IconsRes.drawable.ic_cast),
                    contentDescription = stringResource(Res.string.cd_cast),
                    containerColor = colors.accent,
                    iconColor = colors.onAccent,
                    shadowColor = colors.accent.copy(alpha = if (colors.isDark) 0.35f else 0.3f),
                    onClick = it,
                    busy = castBusy,
                )
                if (castBadgeCount > 0) {
                    Box(
                        modifier = Modifier
                            .testTag(UiTags.FAB_CAST_BADGE)
                            .align(Alignment.TopEnd)
                            .offset(x = 4.dp, y = (-4).dp)
                            .sizeIn(minWidth = 18.dp, minHeight = 18.dp)
                            .background(colors.background, CircleShape) // 2px border effect via padding
                            .padding(2.dp)
                            .background(colors.danger, CircleShape)
                            .padding(horizontal = 5.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = castBadgeCount.toString(),
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

/**
 * 50×50 rounded-square FAB with a colored drop shadow — the redesign's FAB shape.
 *
 * @param busy The request this button sent is still waiting for an answer: it
 *   shows a spinner in place of its icon and takes no taps, so a press that
 *   seems to do nothing is not pressed again.
 */
@Composable
fun SquareFab(
    icon: ImageVector,
    contentDescription: String,
    containerColor: Color,
    iconColor: Color,
    shadowColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    busy: Boolean = false,
) {
    val shape = RoundedCornerShape(AppDimens.radiusFab)
    val waiting = stringResource(Res.string.cd_waiting_for_desktop)
    Box(
        modifier = modifier
            .size(AppDimens.fabSize)
            .shadow(elevation = 14.dp, shape = shape, spotColor = shadowColor, ambientColor = shadowColor)
            .clip(shape)
            .background(containerColor)
            .clickable(enabled = !busy, onClick = onClick)
            .semantics { if (busy) stateDescription = waiting },
        contentAlignment = Alignment.Center,
    ) {
        if (busy) {
            CircularProgressIndicator(
                color = iconColor,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(22.dp),
            )
        }
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            // Kept, invisible, while busy: it is the button's only label.
            tint = if (busy) Color.Transparent else iconColor,
            modifier = Modifier.size(22.dp),
        )
    }
}
