package com.church.presenter.churchpresentermobile.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.import_cancel
import com.church.presenter.churchpresentermobile.strings.import_conflict_count
import com.church.presenter.churchpresentermobile.strings.import_conflict_question
import com.church.presenter.churchpresentermobile.strings.import_confirm
import com.church.presenter.churchpresentermobile.strings.import_done
import com.church.presenter.churchpresentermobile.strings.import_error_empty
import com.church.presenter.churchpresentermobile.strings.import_error_too_new
import com.church.presenter.churchpresentermobile.strings.import_error_unreadable
import com.church.presenter.churchpresentermobile.strings.import_error_wrong_format
import com.church.presenter.churchpresentermobile.strings.import_keep_mine
import com.church.presenter.churchpresentermobile.strings.import_new_count
import com.church.presenter.churchpresentermobile.strings.import_nothing
import com.church.presenter.churchpresentermobile.strings.import_replace
import com.church.presenter.churchpresentermobile.strings.share_explain
import com.church.presenter.churchpresentermobile.strings.share_export
import com.church.presenter.churchpresentermobile.strings.share_import
import com.church.presenter.churchpresentermobile.strings.share_import_many
import com.church.presenter.churchpresentermobile.strings.share_title
import com.church.presenter.churchpresentermobile.library.LibraryRepository
import com.church.presenter.churchpresentermobile.model.ConflictResolution
import com.church.presenter.churchpresentermobile.model.CpsetError
import com.church.presenter.churchpresentermobile.model.ImportPreview
import com.church.presenter.churchpresentermobile.ui.TextDocumentExporter
import com.church.presenter.churchpresentermobile.ui.TextDocumentWriter
import com.church.presenter.churchpresentermobile.ui.MultiDocumentPicker
import com.church.presenter.churchpresentermobile.ui.TextDocumentPicker
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.ui.verticalScrollWithScrollbar
import com.church.presenter.churchpresentermobile.viewmodel.LibraryShareViewModel
import com.church.presenter.churchpresentermobile.viewmodel.ShareUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource

/**
 * Moves libraries and service sets between phones.
 *
 * An import always previews first: it names how many items are new and how many
 * the user already has, and makes them choose what happens to the overlap. A
 * silent merge would be quicker and much worse — an operator would have no way
 * to know their version had been replaced.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareSheet(
    repository: LibraryRepository,
    onDismiss: () -> Unit,
    onMessage: (String) -> Unit,
    /** Supplied by tests only; the sheet owns its own otherwise. */
    providedViewModel: LibraryShareViewModel? = null,
) {
    val viewModel: LibraryShareViewModel = providedViewModel
        ?: viewModel(key = "library_share") { LibraryShareViewModel(repository) }
    val colors = LocalAppColors.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.sheetBackground,
    ) {
        ShareSheetContent(viewModel = viewModel, onMessage = onMessage)
    }
}

/**
 * The sheet's body, without the sheet around it.
 *
 * `internal` and separate so the import flow can be exercised without a
 * `ModalBottomSheet`'s spring animation: the preview, the conflict question and
 * the two answers to it are the part that decides whether someone's own edits
 * survive an import.
 */
@Composable
internal fun ShareSheetContent(
    viewModel: LibraryShareViewModel,
    onMessage: (String) -> Unit,
) {
    val colors = LocalAppColors.current
    val state by viewModel.uiState.collectAsState()
    // Reading a picked file and applying an import parse and re-encode the whole library: off
    // the main thread, or a large one holds the UI until it is done and Android reports an ANR.
    // One at a time, so a second tap while one runs does nothing.
    val scope = rememberCoroutineScope()
    var working by remember { mutableStateOf(false) }
    val offMain: (() -> Unit) -> Unit = { work ->
        if (!working) {
            working = true
            scope.launch {
                try {
                    withContext(Dispatchers.Default) { work() }
                } finally {
                    working = false
                }
            }
        }
    }

    PreviewIncomingShare(busy = working) { files -> offMain { viewModel.onFilesPicked(files) } }

    run {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScrollWithScrollbar(rememberScrollState())
                .padding(horizontal = AppTheme.spacing.spacing20, vertical = AppTheme.spacing.spacing08),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
        ) {
            Text(
                text = stringResource(Res.string.share_title),
                color = colors.text,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(Res.string.share_explain),
                color = colors.muted,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )

            when (val current = state) {
                is ShareUiState.Previewing -> PreviewCard(
                    preview = current.preview,
                    onResolve = { resolution -> offMain { viewModel.confirmImport(resolution) } },
                    onCancel = viewModel::dismiss,
                )

                is ShareUiState.Imported -> ResultText(
                    text = stringResource(Res.string.import_done, current.count.toString()),
                    tint = colors.accent,
                    modifier = Modifier.testTag(LibraryTags.SHARE_RESULT),
                )

                is ShareUiState.Error -> ResultText(
                    text = stringResource(current.error.messageResource()),
                    tint = colors.danger,
                    modifier = Modifier.testTag(LibraryTags.SHARE_RESULT),
                )

                ShareUiState.Idle -> ShareActions(
                    writer = viewModel::writeExport,
                    exportName = viewModel.exportFileName(),
                    onFilePicked = { text, name -> offMain { viewModel.onFilePicked(text, name) } },
                    onFilesPicked = { files -> offMain { viewModel.onFilesPicked(files) } },
                    onMessage = onMessage,
                )
            }

            Box(Modifier.padding(bottom = AppTheme.spacing.spacing16))
        }
    }
}

/** Nothing in hand yet: export the library, or import one file or several. */
@Composable
private fun ShareActions(
    writer: TextDocumentWriter,
    exportName: String,
    onFilePicked: (text: String, fileName: String) -> Unit,
    onFilesPicked: (List<Pair<String, ByteArray>>) -> Unit,
    onMessage: (String) -> Unit,
) {
    TextDocumentExporter(onError = onMessage) { share ->
        StandardButton(
            text = stringResource(Res.string.share_export),
            onClick = { share(writer, exportName) },
            modifier = Modifier.testTag(LibraryTags.SHARE_EXPORT),
            fullWidth = true,
        )
    }
    TextDocumentPicker(
        onPicked = { file ->
            file?.let { onFilePicked(it.text, it.fileName) }
        },
        onError = onMessage,
    ) { launch ->
        StandardButton(
            text = stringResource(Res.string.share_import),
            onClick = launch,
            modifier = Modifier.testTag(LibraryTags.SHARE_IMPORT),
            hierarchy = ButtonHierarchy.Secondary,
            intent = ButtonIntent.Neutral,
            fullWidth = true,
        )
    }
    MultiDocumentPicker(
        onPicked = { files ->
            if (files.isNotEmpty()) {
                onFilesPicked(files.map { it.fileName to it.bytes })
            }
        },
        onError = onMessage,
    ) { launch ->
        StandardButton(
            text = stringResource(Res.string.share_import_many),
            onClick = launch,
            modifier = Modifier.testTag(LibraryTags.SHARE_IMPORT_MANY),
            hierarchy = ButtonHierarchy.Secondary,
            intent = ButtonIntent.Neutral,
            fullWidth = true,
        )
    }

}

@Composable
private fun PreviewCard(
    preview: ImportPreview,
    onResolve: (ConflictResolution) -> Unit,
    onCancel: () -> Unit,
) {
    val colors = LocalAppColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(LibraryTags.SHARE_PREVIEW)
            .clip(AppTheme.shapes.radius16)
            .background(colors.surface)
            .padding(AppTheme.spacing.spacing16),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
    ) {
        if (preview.isEmpty) {
            Text(stringResource(Res.string.import_nothing), color = colors.muted, fontSize = 13.sp)
            StandardButton(
                text = stringResource(Res.string.import_cancel),
                onClick = onCancel,
                modifier = Modifier.testTag(LibraryTags.SHARE_PREVIEW_CANCEL),
                hierarchy = ButtonHierarchy.Secondary,
                intent = ButtonIntent.Neutral,
                fullWidth = true,
            )
            return@Column
        }

        Text(
            text = stringResource(Res.string.import_new_count, preview.newCount.toString()),
            color = colors.text,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
        )
        if (preview.conflictCount > 0) {
            Text(
                text = stringResource(Res.string.import_conflict_count, preview.conflictCount.toString()),
                color = colors.amber,
                fontSize = 12.sp,
            )
            Text(
                text = stringResource(Res.string.import_conflict_question),
                color = colors.muted,
                fontSize = 12.sp,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08)) {
                Box(Modifier.weight(1f)) {
                    StandardButton(
                        text = stringResource(Res.string.import_keep_mine),
                        onClick = {
                            onResolve(ConflictResolution.KEEP_MINE)
                        },
                        modifier = Modifier.testTag(LibraryTags.shareResolve("keepMine")),
                        hierarchy = ButtonHierarchy.Secondary,
                        intent = ButtonIntent.Neutral,
                        fullWidth = true,
                    )
                }
                Box(Modifier.weight(1f)) {
                    StandardButton(
                        text = stringResource(Res.string.import_replace),
                        onClick = {
                            onResolve(ConflictResolution.REPLACE)
                        },
                        modifier = Modifier.testTag(LibraryTags.shareResolve("replace")),
                        fullWidth = true,
                    )
                }
            }
        } else {
            StandardButton(
                text = stringResource(Res.string.import_confirm),
                onClick = {
                    onResolve(ConflictResolution.KEEP_MINE)
                },
                modifier = Modifier.testTag(LibraryTags.shareResolve("confirm")),
                fullWidth = true,
            )
        }
    }
}

@Composable
private fun ResultText(
    text: String,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    Text(
        text = text,
        color = tint,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        modifier = modifier
            .fillMaxWidth()
            .clip(AppTheme.shapes.radius16)
            .background(colors.surface)
            .padding(AppTheme.spacing.spacing16),
    )
}

/**
 * What the operator is told when an imported `.cpset` will not open.
 *
 * `internal` so the mapping can be checked: each reason points at a different
 * fix — re-export, pick a different file, update the app — and two of them
 * sharing a message would send someone down the wrong one.
 */
internal fun CpsetError.messageResource() = when (this) {
    CpsetError.UNREADABLE -> Res.string.import_error_unreadable
    CpsetError.WRONG_FORMAT -> Res.string.import_error_wrong_format
    CpsetError.TOO_NEW -> Res.string.import_error_too_new
    CpsetError.EMPTY -> Res.string.import_error_empty
}
