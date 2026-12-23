package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import com.church.presenter.churchpresentermobile.composables.feedback.ToastHostState
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.toast_song_added_to_schedule
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

/**
 * [add], followed by a toast on [toast] naming what was added. Null when [add] is, so a screen with
 * no schedule to add to leaves its button out.
 *
 * For a schedule kept on this phone, where adding cannot fail.
 */
@Composable
fun <T> addToScheduleWithToast(toast: ToastHostState, add: ((T) -> Unit)?, title: (T) -> String): ((T) -> Unit)? {
    val scope = rememberCoroutineScope()
    if (add == null) return null
    return { item ->
        add(item)
        scope.launch { toast.show(getString(Res.string.toast_song_added_to_schedule, title(item))) }
    }
}
