package com.church.presenter.churchpresentermobile.composables.list

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.church.presenter.churchpresentermobile.composables.defaults.MobilePullToRefreshDefaults
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * Refreshing a list synced from the computer, from the Pull to refresh board: Material3's
 * [PullToRefreshBox] with its indicator in the board's colors: pull the list down past 80dp
 * and let go; the indicator follows the finger, its arc filling, then spins while
 * [refreshing].
 *
 * Not for forms.
 *
 * @param refreshing whether a refresh is running.
 * @param onRefresh called when a pull past the threshold is let go.
 * @param modifier applied to the container.
 * @param contentDescription what a screen reader says for the indicator while refreshing.
 * @param content the scrollable list.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PullToRefresh(
    refreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val state = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = onRefresh,
        modifier = modifier,
        state = state,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = state,
                isRefreshing = refreshing,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .then(
                        if (refreshing && contentDescription != null) {
                            Modifier.semantics { this.contentDescription = contentDescription }
                        } else {
                            Modifier
                        },
                    ),
                containerColor = AppTheme.colors.surface,
                color = AppTheme.colors.accent,
            )
        },
        threshold = MobilePullToRefreshDefaults.Threshold,
        content = content,
    )
}
