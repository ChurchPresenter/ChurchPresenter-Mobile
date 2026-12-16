package com.church.presenter.churchpresentermobile.ui.canvas

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.menu.Menu
import com.church.presenter.churchpresentermobile.composables.menu.MenuItem
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_more_horiz_outlined
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.canvas_cancel
import com.church.presenter.churchpresentermobile.strings.canvas_clear
import com.church.presenter.churchpresentermobile.strings.canvas_clear_canvas
import com.church.presenter.churchpresentermobile.strings.canvas_clear_canvas_body
import com.church.presenter.churchpresentermobile.strings.canvas_clear_canvas_title
import com.church.presenter.churchpresentermobile.strings.canvas_clear_page
import com.church.presenter.churchpresentermobile.strings.canvas_delete_page
import com.church.presenter.churchpresentermobile.strings.canvas_duplicate_page
import com.church.presenter.churchpresentermobile.strings.canvas_more_options
import com.church.presenter.churchpresentermobile.strings.canvas_rename
import com.church.presenter.churchpresentermobile.strings.canvas_rename_label
import com.church.presenter.churchpresentermobile.strings.canvas_rename_title
import com.church.presenter.churchpresentermobile.strings.canvas_save
import com.church.presenter.churchpresentermobile.ui.layoutSafe
import com.church.presenter.churchpresentermobile.viewmodel.CanvasIntent
import com.church.presenter.churchpresentermobile.viewmodel.CanvasUiState
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * The bar's "more" button and the menu it opens: rename the canvas; duplicate,
 * delete or clear the page on screen; or clear the whole canvas, after asking.
 * Delete is offered only while there is another page to fall back to, and each
 * Clear only while there is something for it to clear.
 */
@Composable
internal fun CanvasMoreMenu(state: CanvasUiState, onIntent: (CanvasIntent) -> Unit) {
    var open by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var clearing by remember { mutableStateOf(false) }
    Box {
        BarIcon(
            icon = vectorResource(IconsRes.drawable.ic_more_horiz_outlined),
            description = stringResource(Res.string.canvas_more_options),
            tag = CanvasTags.MORE,
            active = open,
            onClick = { open = true },
        )
        Menu(expanded = open, onDismiss = { open = false }) {
            MenuItem(
                text = stringResource(Res.string.canvas_rename),
                onClick = {
                    open = false
                    renaming = true
                },
                modifier = Modifier.testTag(CanvasTags.MENU_RENAME),
            )
            MenuItem(
                text = stringResource(Res.string.canvas_duplicate_page),
                onClick = {
                    open = false
                    onIntent(CanvasIntent.DuplicatePage)
                },
                modifier = Modifier.testTag(CanvasTags.MENU_DUPLICATE_PAGE),
            )
            MenuItem(
                text = stringResource(Res.string.canvas_delete_page),
                onClick = {
                    open = false
                    onIntent(CanvasIntent.DeletePage)
                },
                modifier = Modifier.testTag(CanvasTags.MENU_DELETE_PAGE),
                danger = true,
                enabled = state.document.pages.size > 1,
            )
            MenuItem(
                text = stringResource(Res.string.canvas_clear_page),
                onClick = {
                    open = false
                    onIntent(CanvasIntent.ClearPage)
                },
                modifier = Modifier.testTag(CanvasTags.MENU_CLEAR_PAGE),
                danger = true,
                enabled = state.page.elements.isNotEmpty(),
            )
            MenuItem(
                text = stringResource(Res.string.canvas_clear_canvas),
                onClick = {
                    open = false
                    clearing = true
                },
                modifier = Modifier.testTag(CanvasTags.MENU_CLEAR_CANVAS),
                danger = true,
                enabled = state.document.pages.size > 1 || state.page.elements.isNotEmpty() ||
                    state.document.title != null,
            )
        }
    }
    if (clearing) {
        ClearCanvasDialog(
            onClear = {
                onIntent(CanvasIntent.ClearCanvas)
                clearing = false
            },
            onDismiss = { clearing = false },
        )
    }
    if (renaming) {
        RenameDialog(
            current = state.document.title.orEmpty(),
            onSave = {
                onIntent(CanvasIntent.Rename(it))
                renaming = false
            },
            onDismiss = { renaming = false },
        )
    }
}

/**
 * Asks before clearing the whole canvas — every page goes, which is too much to
 * lose to a slip of the finger, even though Undo would bring it back.
 */
@Composable
private fun ClearCanvasDialog(onClear: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.canvas_clear_canvas_title)) },
        text = { Text(stringResource(Res.string.canvas_clear_canvas_body)) },
        confirmButton = {
            StandardButton(
                text = stringResource(Res.string.canvas_clear),
                onClick = onClear,
                modifier = Modifier.testTag(CanvasTags.CLEAR_CANVAS_CONFIRM),
                hierarchy = ButtonHierarchy.Tertiary,
                intent = ButtonIntent.Critical,
            )
        },
        dismissButton = {
            StandardButton(
                text = stringResource(Res.string.canvas_cancel),
                onClick = onDismiss,
                hierarchy = ButtonHierarchy.Tertiary,
                intent = ButtonIntent.Neutral,
            )
        },
    )
}

/** Names the canvas. Saving an empty name puts it back to "Untitled canvas". */
@Composable
private fun RenameDialog(current: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.canvas_rename_title)) },
        text = {
            OutlinedTextField(
                value = name.layoutSafe(),
                onValueChange = { name = it.layoutSafe() },
                label = { Text(stringResource(Res.string.canvas_rename_label)) },
                singleLine = true,
                modifier = Modifier.testTag(CanvasTags.RENAME_FIELD),
            )
        },
        confirmButton = {
            StandardButton(
                text = stringResource(Res.string.canvas_save),
                onClick = { onSave(name) },
                modifier = Modifier.testTag(CanvasTags.RENAME_SAVE),
                hierarchy = ButtonHierarchy.Tertiary,
            )
        },
        dismissButton = {
            StandardButton(
                text = stringResource(Res.string.canvas_cancel),
                onClick = onDismiss,
                hierarchy = ButtonHierarchy.Tertiary,
                intent = ButtonIntent.Neutral,
            )
        },
    )
}
