package com.church.presenter.churchpresentermobile.composables.feedback

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.defaults.MessageDefaults
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * Where [state]'s toasts appear: bottom-center of this box, above the tab bar.
 *
 * @param state what to show.
 * @param modifier applied to the box, which usually fills the screen.
 */
@Composable
fun ToastHost(state: ToastHostState, modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.BottomCenter) {
        val text = state.current
        AnimatedVisibility(visible = text != null, enter = fadeIn(), exit = fadeOut()) {
            text?.let { Toast(it) }
        }
    }
}

/**
 * A short confirmation, from the Messages board: "Song is now live on screen". Usually
 * shown through a [ToastHost]; wraps onto at most two lines.
 *
 * @param text the confirmation.
 * @param modifier applied to the toast.
 */
@Composable
fun Toast(text: String, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(MessageDefaults.ToastRadius)
    val hairline = AppTheme.elevation.hairline
    Row(
        modifier = modifier
            .semantics { liveRegion = LiveRegionMode.Polite }
            .shadow(AppTheme.elevation.level3, shape)
            .background(colors.accentTintStrong, shape)
            .then(hairline?.let { Modifier.border(1.dp, it, shape) } ?: Modifier)
            .padding(
                horizontal = MessageDefaults.ToastHorizontalPadding,
                vertical = MessageDefaults.ToastVerticalPadding,
            ),
        horizontalArrangement = Arrangement.spacedBy(MessageDefaults.ToastDotGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(MessageDefaults.ToastDot).background(colors.accent, AppTheme.shapes.full))
        BasicText(
            text = text,
            style = AppTheme.typography.bodyMedium.copy(color = colors.accent, fontWeight = FontWeight.Medium),
            maxLines = MessageDefaults.TOAST_MAX_LINES,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
