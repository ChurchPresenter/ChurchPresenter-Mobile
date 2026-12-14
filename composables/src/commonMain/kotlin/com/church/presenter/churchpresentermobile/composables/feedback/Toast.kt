package com.church.presenter.churchpresentermobile.composables.feedback

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.defaults.MessageDefaults
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * Where [state]'s toasts appear: bottom-center of this box, above the tab bar. Material3's
 * [SnackbarHost], drawing each as a [Toast].
 *
 * @param state what to show.
 * @param modifier applied to the box, which usually fills the screen.
 */
@Composable
fun ToastHost(state: ToastHostState, modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.BottomCenter) {
        SnackbarHost(state.snackbars) { Toast(it.visuals.message) }
    }
}

/**
 * A short confirmation, from the Messages board: "Song is now live on screen". Usually
 * shown through a [ToastHost]; wraps onto at most two lines. A pill on a Material3 [Surface]
 * rather than Material's full-width snackbar.
 *
 * @param text the confirmation.
 * @param modifier applied to the toast.
 */
@Composable
fun Toast(text: String, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Surface(
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        shape = AppTheme.shapes.radius16,
        color = colors.accentTintStrong,
        contentColor = colors.accent,
        shadowElevation = AppTheme.elevation.level3,
        border = AppTheme.elevation.hairline?.let { BorderStroke(1.dp, it) },
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = MessageDefaults.ToastHorizontalPadding,
                vertical = MessageDefaults.ToastVerticalPadding,
            ),
            horizontalArrangement = Arrangement.spacedBy(MessageDefaults.ToastDotGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(MessageDefaults.ToastDot).background(colors.accent, AppTheme.shapes.full))
            Text(
                text = text,
                style = AppTheme.typography.bodyMediumMedium,
                maxLines = MessageDefaults.TOAST_MAX_LINES,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
