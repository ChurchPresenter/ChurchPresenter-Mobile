package com.church.presenter.churchpresentermobile.ui.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.church.presenter.churchpresentermobile.SyncRequestHandler
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.dialog.AlertDialog
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.library.LibraryRepository
import com.church.presenter.churchpresentermobile.library.LocalBibleRepository
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.network.WsSender
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.editor_cancel
import com.church.presenter.churchpresentermobile.strings.library_delete
import com.church.presenter.churchpresentermobile.strings.library_delete_confirm_body
import com.church.presenter.churchpresentermobile.strings.library_delete_confirm_title
import org.jetbrains.compose.resources.stringResource

/** Which of the library's sheets and dialogs is open, and the last message one of them left. */
@Stable
internal class LibraryOverlays {
    var showSync by mutableStateOf(false)
    var syncSection by mutableStateOf(SyncSection.SONGS)
    var showShare by mutableStateOf(false)
    var showClear by mutableStateOf(false)
    var showAddChoices by mutableStateOf(false)

    /** The id waiting for its delete to be confirmed, and whether it is a song. */
    var pendingDelete by mutableStateOf<Pair<String, Boolean>?>(null)
    var message by mutableStateOf<String?>(null)

    fun openSync(section: SyncSection) {
        syncSection = section
        showSync = true
    }
}

/** The sheets and the delete question that open over the library, and what opens them from outside. */
@Composable
internal fun LibrarySheets(
    overlays: LibraryOverlays,
    repository: LibraryRepository,
    bibles: LocalBibleRepository,
    settings: AppSettings,
    sender: WsSender,
    addressForm: @Composable () -> Unit,
    onDelete: (id: String, isSong: Boolean) -> Unit,
) {
    IncomingShareEffect { overlays.showShare = true }

    if (overlays.showShare) {
        ShareSheet(
            repository = repository,
            onDismiss = { overlays.showShare = false },
            onMessage = { overlays.message = it },
        )
    }

    // An empty state on another tab asked for this — open on the half it asked for.
    val requestedSection by SyncRequestHandler.requested.collectAsState()
    LaunchedEffect(requestedSection) {
        requestedSection?.let {
            overlays.openSync(it)
            SyncRequestHandler.consume()
        }
    }

    if (overlays.showSync) {
        SyncSheet(
            repository = repository,
            bibles = bibles,
            settings = settings,
            sender = sender,
            addressForm = addressForm,
            initialSection = overlays.syncSection,
            onDismiss = { overlays.showSync = false },
        )
    }

    if (overlays.showClear) {
        ClearContentSheet(
            repository = repository,
            bibles = bibles,
            settings = settings,
            sender = sender,
            onDismiss = { overlays.showClear = false },
        )
    }

    overlays.pendingDelete?.let { (id, isSong) ->
        DeleteConfirmDialog(
            onConfirm = {
                onDelete(id, isSong)
                overlays.pendingDelete = null
            },
            onDismiss = { overlays.pendingDelete = null },
        )
    }
}

@Composable
private fun DeleteConfirmDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        title = stringResource(Res.string.library_delete_confirm_title),
        onDismissRequest = onDismiss,
        confirm = {
            StandardButton(
                text = stringResource(Res.string.library_delete),
                onClick = onConfirm,
                modifier = Modifier.testTag(LibraryTags.DELETE_CONFIRM),
                hierarchy = ButtonHierarchy.Tertiary,
                intent = ButtonIntent.Critical,
            )
        },
        text = stringResource(Res.string.library_delete_confirm_body),
        dismiss = {
            StandardButton(
                text = stringResource(Res.string.editor_cancel),
                onClick = onDismiss,
                modifier = Modifier.testTag(LibraryTags.DELETE_DISMISS),
                hierarchy = ButtonHierarchy.Tertiary,
                intent = ButtonIntent.Neutral,
            )
        },
    )
}
