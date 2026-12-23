package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.feedback.ToastHost
import com.church.presenter.churchpresentermobile.composables.feedback.ToastHostState
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * Where a screen's toasts appear: at the very bottom of its content, just over the tab bar or the keyboard.
 *
 * One place for every screen, so they cannot drift apart.
 *
 * @param besideButtons True while the floating buttons are in the bottom corner. The toast then keeps
 *   to the space beside them, so "Song is live" never covers the button the operator reaches for next.
 */
@Composable
fun BoxScope.BottomToastHost(state: ToastHostState, besideButtons: Boolean = false) {
    val edge = AppTheme.spacing.spacing16
    val buttons = if (besideButtons) edge + AppTheme.sizes.size56 else 0.dp
    ToastHost(
        state = state,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .imePadding()
            .padding(start = edge, end = edge + buttons, bottom = AppTheme.spacing.spacing08)
            .testTag(UiTags.TOAST_HOST),
    )
}
