package com.church.presenter.churchpresentermobile.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.model.IconButtonSize
import com.church.presenter.churchpresentermobile.composables.model.IconButtonStyle
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_add
import com.church.presenter.churchpresentermobile.icons.ic_arrow_downward
import com.church.presenter.churchpresentermobile.icons.ic_arrow_upward
import com.church.presenter.churchpresentermobile.icons.ic_call_split
import com.church.presenter.churchpresentermobile.icons.ic_delete
import org.jetbrains.compose.resources.vectorResource
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.editor_add_section
import com.church.presenter.churchpresentermobile.strings.editor_cancel
import com.church.presenter.churchpresentermobile.strings.editor_discard_body
import com.church.presenter.churchpresentermobile.strings.editor_discard_confirm
import com.church.presenter.churchpresentermobile.strings.editor_discard_title
import com.church.presenter.churchpresentermobile.strings.editor_field_author
import com.church.presenter.churchpresentermobile.strings.editor_field_book
import com.church.presenter.churchpresentermobile.strings.editor_field_copyright
import com.church.presenter.churchpresentermobile.strings.editor_field_number
import com.church.presenter.churchpresentermobile.strings.editor_field_title
import com.church.presenter.churchpresentermobile.strings.editor_keep_editing
import com.church.presenter.churchpresentermobile.strings.editor_move_down
import com.church.presenter.churchpresentermobile.strings.editor_move_up
import com.church.presenter.churchpresentermobile.strings.editor_preview
import com.church.presenter.churchpresentermobile.strings.editor_remove_section
import com.church.presenter.churchpresentermobile.strings.editor_save
import com.church.presenter.churchpresentermobile.strings.editor_section_text_placeholder
import com.church.presenter.churchpresentermobile.strings.editor_sections
import com.church.presenter.churchpresentermobile.strings.editor_song_edit_title
import com.church.presenter.churchpresentermobile.strings.editor_song_new_title
import com.church.presenter.churchpresentermobile.strings.editor_split_section
import com.church.presenter.churchpresentermobile.strings.section_bridge
import com.church.presenter.churchpresentermobile.strings.section_chorus
import com.church.presenter.churchpresentermobile.strings.section_ending
import com.church.presenter.churchpresentermobile.strings.section_tag
import com.church.presenter.churchpresentermobile.strings.section_verse
import com.church.presenter.churchpresentermobile.library.LibraryRepository
import com.church.presenter.churchpresentermobile.model.LibraryField
import com.church.presenter.churchpresentermobile.model.LibraryValidation
import com.church.presenter.churchpresentermobile.model.SectionType
import com.church.presenter.churchpresentermobile.ui.layoutSafe
import com.church.presenter.churchpresentermobile.ui.ScreenHeader
import com.church.presenter.churchpresentermobile.ui.SCREEN_ASPECT_RATIO
import com.church.presenter.churchpresentermobile.ui.ScrollingDialogBody
import com.church.presenter.churchpresentermobile.ui.SegmentedControl
import com.church.presenter.churchpresentermobile.ui.standalone.StandaloneOutputScreen
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.viewmodel.LibraryEditorViewModel
import org.jetbrains.compose.resources.stringResource

/**
 * Creates and edits a song held on this device.
 *
 * The preview strip is the point of the screen: it renders through the same
 * [StandaloneOutputScreen] the TV uses, so an author sees a section that will
 * not fit *while typing it* rather than discovering it mid-service.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongEditorScreen(
    repository: LibraryRepository,
    songId: String?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: LibraryEditorViewModel = viewModel(key = "editor_song_$songId") {
        LibraryEditorViewModel(repository)
    }
    val colors = LocalAppColors.current

    LaunchedEffect(songId) { viewModel.editSong(songId) }

    val song by viewModel.song.collectAsState()
    val validation by viewModel.validation.collectAsState()
    val isDirty by viewModel.isDirty.collectAsState()
    val preview by viewModel.previewSlide.collectAsState()

    var showDiscardPrompt by remember { mutableStateOf(false) }
    val close = { if (isDirty) showDiscardPrompt = true else onClose() }

    if (showDiscardPrompt) {
        DiscardDialog(
            onDiscard = { showDiscardPrompt = false; onClose() },
            onKeepEditing = { showDiscardPrompt = false },
        )
    }

    Column(modifier = modifier.fillMaxSize().background(colors.background).imePadding()) {
        ScreenHeader(
            title = stringResource(
                if (songId == null) Res.string.editor_song_new_title else Res.string.editor_song_edit_title
            ),
            largeTitle = false,
            onBack = close,
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = AppTheme.spacing.spacing16)
                .testTag(LibraryTags.EDITOR_LIST),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
        ) {
            item {
                EditorField(
                    label = stringResource(Res.string.editor_field_title),
                    value = song.title,
                    onValueChange = viewModel::setSongTitle,
                    error = validation.errors[LibraryField.TITLE],
                    modifier = Modifier.testTag(LibraryTags.FIELD_TITLE),
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08)) {
                    EditorField(
                        label = stringResource(Res.string.editor_field_number),
                        value = song.number,
                        onValueChange = viewModel::setSongNumber,
                        warning = validation.warnings[LibraryField.NUMBER],
                        modifier = Modifier.weight(1f).testTag(LibraryTags.FIELD_NUMBER),
                    )
                    EditorField(
                        label = stringResource(Res.string.editor_field_book),
                        value = song.bookName.orEmpty(),
                        onValueChange = viewModel::setSongBook,
                        modifier = Modifier.weight(2f).testTag(LibraryTags.FIELD_BOOK),
                    )
                }
            }
            item {
                EditorField(
                    label = stringResource(Res.string.editor_field_author),
                    value = song.author.orEmpty(),
                    onValueChange = viewModel::setSongAuthor,
                    modifier = Modifier.testTag(LibraryTags.FIELD_AUTHOR),
                )
            }
            item {
                EditorField(
                    label = stringResource(Res.string.editor_field_copyright),
                    value = song.copyright.orEmpty(),
                    onValueChange = viewModel::setSongCopyright,
                    modifier = Modifier.testTag(LibraryTags.FIELD_COPYRIGHT),
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(Res.string.editor_preview),
                        color = colors.muted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(SCREEN_ASPECT_RATIO)
                            .clip(AppTheme.shapes.radius12),
                    ) {
                        StandaloneOutputScreen(preview)
                    }
                }
            }

            item {
                Text(
                    text = stringResource(Res.string.editor_sections),
                    color = colors.accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                validation.errors[LibraryField.SECTIONS]?.let { ProblemText(it, isError = true) }
                validation.warnings[LibraryField.SECTIONS]?.let { ProblemText(it, isError = false) }
            }

            itemsIndexed(song.sections) { index, section ->
                SectionCard(
                    index = index,
                    type = section.type,
                    text = section.text,
                    isFirst = index == 0,
                    isLast = index == song.sections.lastIndex,
                    onTypeChange = { viewModel.setSectionType(index, it) },
                    onTextChange = {
                        viewModel.setSectionText(index, it)
                        viewModel.previewSection(index)
                    },
                    onFocus = { viewModel.previewSection(index) },
                    onMoveUp = { viewModel.moveSectionUp(index) },
                    onMoveDown = { viewModel.moveSectionDown(index) },
                    onRemove = { viewModel.removeSection(index) },
                    onSplit = { viewModel.splitSection(index) },
                )
            }

            item {
                StandardButton(
                    text = stringResource(Res.string.editor_add_section),
                    onClick = { viewModel.addSection() },
                    modifier = Modifier.testTag(LibraryTags.ADD_VERSE),
                    hierarchy = ButtonHierarchy.Tertiary,
                    icon = vectorResource(IconsRes.drawable.ic_add),
                )
            }
            item { Box(Modifier.size(AppTheme.spacing.spacing16)) }
        }

        EditorActions(
            canSave = validation.isValid,
            onCancel = close,
            onSave = { if (viewModel.saveSong()) onClose() },
        )
    }
}

@Composable
private fun SectionCard(
    index: Int,
    type: SectionType,
    text: String,
    isFirst: Boolean,
    isLast: Boolean,
    onTypeChange: (SectionType) -> Unit,
    onTextChange: (String) -> Unit,
    onFocus: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
    onSplit: () -> Unit,
) {
    val colors = LocalAppColors.current
    // Splitting only makes sense when there is a blank line to split on.
    val canSplit = text.contains(Regex("\\n\\s*\\n"))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AppTheme.shapes.radius16)
            .background(colors.surface)
            .padding(AppTheme.spacing.spacing12),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
    ) {
        SegmentedControl(
            options = SECTION_TYPES.map { it.label() },
            selectedIndex = SECTION_TYPES.indexOf(type).coerceAtLeast(0),
            onSelect = { onTypeChange(SECTION_TYPES[it]) },
            optionTag = { LibraryTags.verseType(index, it) },
        )

        OutlinedTextField(
            value = text.take(MAX_FIELD_CHARS).layoutSafe(),
            onValueChange = { onTextChange(it.take(MAX_FIELD_CHARS).layoutSafe()) },
            placeholder = { Text(stringResource(Res.string.editor_section_text_placeholder), fontSize = 13.sp) },
            minLines = 3,
            // Past this the field scrolls inside itself. Grown to fit, a section that is really a
            // whole file outgrows what Compose can measure, and opening the song crashes.
            maxLines = SECTION_MAX_LINES,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(LibraryTags.verse(index))
                .clickable(onClick = onFocus),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "${index + 1}",
                color = colors.muted,
                fontSize = 11.sp,
                modifier = Modifier.padding(end = AppTheme.spacing.spacing08),
            )
            if (canSplit) {
                IconAction(
                    icon = vectorResource(IconsRes.drawable.ic_call_split),
                    description = stringResource(Res.string.editor_split_section),
                    onClick = onSplit,
                    modifier = Modifier.testTag(LibraryTags.verseSplit(index)),
                )
            }
            if (!isFirst) {
                IconAction(
                    icon = vectorResource(IconsRes.drawable.ic_arrow_upward),
                    description = stringResource(Res.string.editor_move_up),
                    onClick = onMoveUp,
                    modifier = Modifier.testTag(LibraryTags.verseUp(index)),
                )
            }
            if (!isLast) {
                IconAction(
                    icon = vectorResource(IconsRes.drawable.ic_arrow_downward),
                    description = stringResource(Res.string.editor_move_down),
                    onClick = onMoveDown,
                    modifier = Modifier.testTag(LibraryTags.verseDown(index)),
                )
            }
            Box(Modifier.weight(1f))
            IconAction(
                icon = vectorResource(IconsRes.drawable.ic_delete),
                description = stringResource(Res.string.editor_remove_section),
                onClick = onRemove,
                style = IconButtonStyle.Critical,
                modifier = Modifier.testTag(LibraryTags.verseRemove(index)),
            )
        }
    }
}

@Composable
private fun IconAction(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    style: IconButtonStyle = IconButtonStyle.Plain,
    modifier: Modifier = Modifier,
) {
    IconButton(icon, description, onClick, modifier, style = style, size = IconButtonSize.ExtraSmall)
}

@Composable
internal fun EditorField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
    warning: String? = null,
    minLines: Int = 1,
) {
    val colors = LocalAppColors.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = colors.muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        OutlinedTextField(
            value = value.take(MAX_FIELD_CHARS).layoutSafe(),
            onValueChange = { onValueChange(it.take(MAX_FIELD_CHARS).layoutSafe()) },
            isError = error != null,
            minLines = minLines,
            // Capped for the reason the section fields are: a value that is really a whole
            // file — an imported song whose copyright is its lyrics, a notice pasted from a
            // document — grown to fit outgrows what Compose's Constraints can hold, and
            // measuring the editor throws. Past the cap the field scrolls inside itself.
            maxLines = SECTION_MAX_LINES.coerceAtLeast(minLines),
            modifier = Modifier.fillMaxWidth(),
        )
        error?.let { ProblemText(it, isError = true) }
        if (error == null) warning?.let { ProblemText(it, isError = false) }
    }
}

@Composable
internal fun ProblemText(message: String, isError: Boolean) {
    val colors = LocalAppColors.current
    Text(
        text = message,
        color = if (isError) colors.danger else colors.amber,
        fontSize = 11.sp,
    )
}

@Composable
internal fun EditorActions(canSave: Boolean, onCancel: () -> Unit, onSave: () -> Unit) {
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background)
            .padding(AppTheme.spacing.spacing16),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .testTag(LibraryTags.CANCEL)
                .clip(AppTheme.shapes.radius12)
                .background(colors.surface)
                .clickable(onClick = onCancel)
                .padding(vertical = 13.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(stringResource(Res.string.editor_cancel), color = colors.text, fontSize = 14.sp)
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .testTag(LibraryTags.SAVE)
                .clip(AppTheme.shapes.radius12)
                .background(if (canSave) colors.accent else colors.surface)
                .clickable(enabled = canSave, onClick = onSave)
                .padding(vertical = 13.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(Res.string.editor_save),
                color = if (canSave) colors.onAccent else colors.muted,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
internal fun DiscardDialog(onDiscard: () -> Unit, onKeepEditing: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKeepEditing,
        title = { Text(stringResource(Res.string.editor_discard_title)) },
        text = { ScrollingDialogBody { Text(stringResource(Res.string.editor_discard_body)) } },
        confirmButton = {
            StandardButton(
                text = stringResource(Res.string.editor_discard_confirm),
                onClick = onDiscard,
                modifier = Modifier.testTag(LibraryTags.DISCARD),
                hierarchy = ButtonHierarchy.Tertiary,
                intent = ButtonIntent.Critical,
            )
        },
        dismissButton = {
            StandardButton(
                text = stringResource(Res.string.editor_keep_editing),
                onClick = onKeepEditing,
                modifier = Modifier.testTag(LibraryTags.KEEP_EDITING),
                hierarchy = ButtonHierarchy.Tertiary,
                intent = ButtonIntent.Neutral,
            )
        },
    )
}

@Composable
private fun SectionType.label(): String = when (this) {
    SectionType.VERSE -> stringResource(Res.string.section_verse)
    SectionType.CHORUS -> stringResource(Res.string.section_chorus)
    SectionType.BRIDGE -> stringResource(Res.string.section_bridge)
    SectionType.TAG -> stringResource(Res.string.section_tag)
    SectionType.ENDING -> stringResource(Res.string.section_ending)
}

private val SECTION_TYPES = SectionType.entries

/** Taller than any real verse, chorus or notice, so an ordinary one never has to scroll. */
private const val SECTION_MAX_LINES = 12

/**
 * The most text an editor field will hold. A text field lays out all of its text, not just
 * the lines it shows, and on a low-end device a few hundred kilobytes held the main thread
 * long enough for an ANR. Five times the longest section that can be saved still leaves
 * room to paste a long block and split it.
 */
private const val MAX_FIELD_CHARS = LibraryValidation.MAX_SECTION_CHARS * 5
