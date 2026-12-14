package com.church.presenter.churchpresentermobile.composables.foundation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.delay

/** When a loading spinner appears, and how long it stays, from the Standard button board. */
internal object LoadingTiming {
    /** A wait shorter than this shows no spinner at all: no flash on a fast save. */
    const val SHOW_AFTER_MILLIS = 300L

    /** Once shown, the spinner stays at least this long, so it is never a flicker. */
    const val MIN_VISIBLE_MILLIS = 500L
}

/**
 * Whether to draw the spinner for [loading]: from 300ms after it turns on, and for at
 * least 500ms once drawn. The control stops taking presses the moment [loading] is set;
 * only the spinner waits.
 */
@Composable
internal fun rememberSpinnerVisible(loading: Boolean): State<Boolean> {
    val visible = remember { mutableStateOf(false) }
    LaunchedEffect(loading) {
        if (loading) {
            delay(LoadingTiming.SHOW_AFTER_MILLIS)
            visible.value = true
        } else if (visible.value) {
            delay(LoadingTiming.MIN_VISIBLE_MILLIS)
            visible.value = false
        }
    }
    return visible
}
