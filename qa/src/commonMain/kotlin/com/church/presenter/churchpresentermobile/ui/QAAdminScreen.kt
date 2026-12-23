package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.church.presenter.churchpresentermobile.composables.button.FloatingActionButton
import com.church.presenter.churchpresentermobile.composables.button.SegmentedButton
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.dialog.AlertDialog
import com.church.presenter.churchpresentermobile.composables.feedback.ToastHostState
import com.church.presenter.churchpresentermobile.composables.field.TextField
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.model.SegmentedOption
import com.church.presenter.churchpresentermobile.composables.model.SpinnerSize
import com.church.presenter.churchpresentermobile.composables.progress.ProgressSpinner
import com.church.presenter.churchpresentermobile.composables.sheet.BottomSheet
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_add
import com.church.presenter.churchpresentermobile.icons.ic_delete_outlined
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.Question
import com.church.presenter.churchpresentermobile.model.QuestionStatus
import com.church.presenter.churchpresentermobile.network.QAService
import com.church.presenter.churchpresentermobile.network.ServerEventService
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.qa_admin_add_question
import com.church.presenter.churchpresentermobile.strings.qa_admin_add_question_hint
import com.church.presenter.churchpresentermobile.strings.qa_admin_add_question_name
import com.church.presenter.churchpresentermobile.strings.qa_admin_add_question_name_hint
import com.church.presenter.churchpresentermobile.strings.qa_admin_cancel
import com.church.presenter.churchpresentermobile.strings.qa_admin_edit_hint
import com.church.presenter.churchpresentermobile.strings.qa_admin_error_retry
import com.church.presenter.churchpresentermobile.strings.qa_admin_finished_tab
import com.church.presenter.churchpresentermobile.strings.qa_admin_incoming_tab
import com.church.presenter.churchpresentermobile.strings.qa_admin_no_finished
import com.church.presenter.churchpresentermobile.strings.qa_admin_no_incoming
import com.church.presenter.churchpresentermobile.strings.qa_admin_save
import com.church.presenter.churchpresentermobile.strings.qa_char_counter
import com.church.presenter.churchpresentermobile.strings.qa_delete_question
import com.church.presenter.churchpresentermobile.strings.qa_edit_question_title
import com.church.presenter.churchpresentermobile.strings.qa_submitted_by
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.viewmodel.QAUiState
import com.church.presenter.churchpresentermobile.viewmodel.QAViewModel
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * The Q&A tab.
 *
 * @param settingsSaveToken Goes up each time Settings are saved, which reloads the questions.
 * @param serviceFactory How the tab reaches the desktop; tests pass a fake one.
 */
@Composable
fun QAAdminScreen(
    appSettings: AppSettings,
    eventService: ServerEventService,
    modifier: Modifier = Modifier,
    settingsSaveToken: Int = 0,
    serviceFactory: (AppSettings) -> QAService = { QAService(it) },
) {
    val viewModel: QAViewModel = viewModel(key = "qa") {
        QAViewModel(appSettings, eventService, serviceFactory)
    }
    val colors = LocalAppColors.current
    val uiState by viewModel.uiState.collectAsState()
    val actionError by viewModel.actionError.collectAsState()
    val needsAuthorName by viewModel.needsAuthorName.collectAsState()
    val toastState = remember { ToastHostState() }

    // Re-fetch when the user saves Settings so a newly-entered API key is used
    // immediately (otherwise the tab would stay on the pre-key 401).
    LaunchedEffect(settingsSaveToken) {
        if (settingsSaveToken > 0) viewModel.onSettingsSaved()
    }

    LaunchedEffect(actionError) {
        actionError?.let {
            toastState.show(it)
            viewModel.clearActionError()
        }
    }

    Box(modifier = modifier.fillMaxSize().background(colors.background)) {
        when (val state = uiState) {
            is QAUiState.Loading -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                ProgressSpinner(
                    modifier = Modifier.testTag(UiTags.QA_LOADING),
                    size = SpinnerSize.Large,
                )
            }
            is QAUiState.Error -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
                    modifier = Modifier.padding(AppTheme.spacing.spacing24),
                ) {
                    Text(
                        state.message,
                        color = colors.danger,
                        modifier = Modifier.testTag(UiTags.QA_ERROR),
                    )
                    StandardButton(
                        text = stringResource(Res.string.qa_admin_error_retry),
                        onClick = { viewModel.loadQuestions() },
                        modifier = Modifier.testTag(UiTags.QA_RETRY),
                    )
                }
            }
            is QAUiState.PasswordRequired -> QAPasswordForm(
                refused = state.refused,
                onSubmit = viewModel::submitPassword,
            )
            is QAUiState.Admin -> QAAdminContent(
                state = state,
                onApprove = viewModel::approveQuestion,
                onDeny = viewModel::denyQuestion,
                onEdit = viewModel::editQuestion,
                onDisplay = viewModel::displayQuestion,
                onApproveAndDisplay = viewModel::approveAndDisplay,
                onDelete = viewModel::deleteQuestion,
                onAddQuestion = viewModel::addQuestion,
                askForName = needsAuthorName,
                onClearDisplay = viewModel::clearDisplay,
                votingEnabled = state.votingEnabled,
            )
        }

        BottomToastHost(toastState, besideButtons = true)
    }
}

/**
 * The board itself: the two tabs, the question cards and their actions.
 *
 * `internal` and separate from [QAAdminScreen] so the whole of it can be
 * exercised without a desktop. Everything it does is decided here from plain
 * values and reported through plain callbacks; the screen above only supplies a
 * ViewModel's state and forwards them.
 */
@Composable
internal fun QAAdminContent(
    state: QAUiState.Admin,
    onApprove: (String) -> Unit,
    onDeny: (String) -> Unit,
    onEdit: (String, String) -> Unit,
    onDisplay: (String) -> Unit,
    onApproveAndDisplay: (String) -> Unit,
    onDelete: (String) -> Unit,
    onAddQuestion: (text: String, name: String) -> Unit,
    askForName: Boolean = false,
    onClearDisplay: () -> Unit,
    votingEnabled: Boolean = false,
) {
    var selectedTab by remember { mutableStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingQuestion by remember { mutableStateOf<Question?>(null) }

    val incoming = state.questions.filter {
        it.status == QuestionStatus.PENDING || it.status == QuestionStatus.APPROVED
    }.sortedBy { it.timestamp }

    val finished = state.questions.filter {
        it.status == QuestionStatus.DONE || it.status == QuestionStatus.DENIED
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // ── Segmented filter (Incoming / Answered) ────────────────────
            SegmentedButton(
                options = listOf(
                    stringResource(Res.string.qa_admin_incoming_tab, incoming.size),
                    stringResource(Res.string.qa_admin_finished_tab, finished.size),
                ).mapIndexed { segment, label ->
                    SegmentedOption(label, modifier = Modifier.testTag(UiTags.qaTab(segment)))
                },
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
                modifier = Modifier.padding(
                    horizontal = AppTheme.spacing.spacing16,
                    vertical = AppTheme.spacing.spacing12,
                ),
            )

            val displayedList = if (selectedTab == 0) incoming else finished

            if (displayedList.isEmpty()) {
                EmptyQuestionList(incoming = selectedTab == 0)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = AppTheme.spacing.spacing16,
                        end = AppTheme.spacing.spacing16,
                        bottom = 90.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10),
                ) {
                    items(displayedList, key = { it.id }) { question ->
                        QuestionCard(
                            question = question,
                            isDisplayed = question.id == state.displayedQuestionId,
                            showVotes = votingEnabled,
                            onApprove = { onApprove(question.id) },
                            onDeny = { onDeny(question.id) },
                            onStartEdit = { editingQuestion = question },
                            onDisplay = { onDisplay(question.id) },
                            onApproveAndDisplay = { onApproveAndDisplay(question.id) },
                            onDelete = { onDelete(question.id) },
                            onStop = onClearDisplay,
                        )
                    }
                }
            }
        }

        // Add-question FAB (accent)
        FloatingActionButton(
            icon = vectorResource(IconsRes.drawable.ic_add),
            contentDescription = stringResource(Res.string.qa_admin_add_question),
            intent = ButtonIntent.Success,
            onClick = { showAddDialog = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(AppTheme.spacing.spacing16).testTag(UiTags.QA_ADD),
        )
    }

    if (showAddDialog) {
        AddQuestionDialog(
            askForName = askForName,
            onConfirm = { text, name ->
                onAddQuestion(text, name)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false },
        )
    }

    editingQuestion?.let { q ->
        EditQuestionSheet(
            question = q,
            onSave = { text ->
                onEdit(q.id, text)
                editingQuestion = null
            },
            onDelete = {
                onDelete(q.id)
                editingQuestion = null
            },
            onDismiss = { editingQuestion = null },
        )
    }
}

/** What a tab with no questions says: [incoming] picks the Incoming tab's words over Answered's. */
@Composable
private fun EmptyQuestionList(incoming: Boolean) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            if (incoming) {
                stringResource(Res.string.qa_admin_no_incoming)
            } else {
                stringResource(Res.string.qa_admin_no_finished)
            },
            color = LocalAppColors.current.muted,
            style = AppTheme.typography.labelLargeRegular,
            modifier = Modifier.testTag(if (incoming) UiTags.QA_EMPTY_INCOMING else UiTags.QA_EMPTY_FINISHED),
        )
    }
}

/** Bottom-sheet editor for a question (design screens 6c/6d). */
@Composable
private fun EditQuestionSheet(
    question: Question,
    onSave: (String) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalAppColors.current
    BottomSheet(onDismiss = onDismiss) {
        QuestionEditor(
            question = question,
            onSave = onSave,
            onDelete = onDelete,
            onDismiss = onDismiss,
        )
    }
}

/**
 * The editor's body, without the sheet around it.
 *
 * `internal` for the same reason [EntryDetail] is: a [BottomSheet] brings a
 * scrim and a spring animation that say nothing about editing a question, and
 * none of the fields below are reachable until that animation settles.
 */
@Composable
internal fun QuestionEditor(
    question: Question,
    onSave: (String) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalAppColors.current
    var text by remember(question.id) { mutableStateOf(question.text) }

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScrollWithScrollbar(rememberScrollState())
            .padding(
                start = AppTheme.spacing.spacing20,
                end = AppTheme.spacing.spacing20,
                bottom = AppTheme.spacing.spacing28,
            ),
    ) {
        QuestionEditorHeader(onSave = { if (text.isNotBlank()) onSave(text.trim()) }, onDismiss = onDismiss)

        Spacer(Modifier.height(AppTheme.spacing.spacing16))
        // Editable text field with accent focus ring
        TextField(
            value = text,
            onValueChange = { if (it.length <= QUESTION_MAX_CHARS) text = it },
            modifier = Modifier.fillMaxWidth().testTag(UiTags.QA_EDIT_TEXT),
            placeholder = stringResource(Res.string.qa_admin_edit_hint),
            multiline = true,
        )

        Spacer(Modifier.height(AppTheme.spacing.spacing08))
        // Meta: submitter + char counter
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                if (question.submitterName.isNotBlank()) {
                    stringResource(Res.string.qa_submitted_by, question.submitterName)
                } else {
                    ""
                },
                color = colors.muted,
                style = AppTheme.typography.caption,
                modifier = Modifier.testTag(UiTags.QA_EDIT_SUBMITTER),
            )
            Text(
                stringResource(Res.string.qa_char_counter, text.length),
                color = colors.muted,
                style = AppTheme.typography.caption,
                modifier = Modifier.testTag(UiTags.QA_EDIT_COUNTER),
            )
        }

        Spacer(Modifier.height(AppTheme.spacing.spacing20))
        // Full-width delete button
        StandardButton(
            text = stringResource(Res.string.qa_delete_question),
            onClick = onDelete,
            modifier = Modifier.testTag(UiTags.QA_EDIT_DELETE),
            hierarchy = ButtonHierarchy.Secondary,
            intent = ButtonIntent.Critical,
            icon = vectorResource(IconsRes.drawable.ic_delete_outlined),
            fullWidth = true,
        )
    }
}

/** The editor's top bar: Cancel, the title, and Save. */
@Composable
private fun QuestionEditorHeader(onSave: () -> Unit, onDismiss: () -> Unit) {
    val colors = LocalAppColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        StandardButton(
            text = stringResource(Res.string.qa_admin_cancel),
            onClick = onDismiss,
            modifier = Modifier.testTag(UiTags.QA_EDIT_CANCEL),
            hierarchy = ButtonHierarchy.Tertiary,
            intent = ButtonIntent.Neutral,
        )
        Text(
            stringResource(Res.string.qa_edit_question_title),
            color = colors.text,
            style = AppTheme.typography.bodyLargeSemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        StandardButton(
            text = stringResource(Res.string.qa_admin_save),
            onClick = onSave,
            modifier = Modifier.testTag(UiTags.QA_EDIT_SAVE),
            hierarchy = ButtonHierarchy.Primary,
        )
    }
}

@Composable
internal fun AddQuestionDialog(
    askForName: Boolean,
    onConfirm: (text: String, name: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    AlertDialog(
        title = stringResource(Res.string.qa_admin_add_question),
        onDismissRequest = onDismiss,
        confirm = {
            StandardButton(
                text = stringResource(Res.string.qa_admin_save),
                onClick = { if (text.isNotBlank()) onConfirm(text.trim(), name.trim()) },
                modifier = Modifier.testTag(UiTags.QA_ADD_CONFIRM),
                enabled = text.isNotBlank(),
            )
        },
        dismiss = {
            StandardButton(
                text = stringResource(Res.string.qa_admin_cancel),
                onClick = onDismiss,
                modifier = Modifier.testTag(UiTags.QA_ADD_CANCEL),
                hierarchy = ButtonHierarchy.Secondary,
                intent = ButtonIntent.Neutral,
            )
        },
        content = {
            ScrollingDialogBody(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08)) {
                TextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth().testTag(UiTags.QA_ADD_TEXT),
                    placeholder = stringResource(Res.string.qa_admin_add_question_hint),
                    multiline = true,
                )
                // Only while nobody has said who they are — once given, the name is
                // remembered in Settings and this field stops appearing.
                if (askForName) {
                    TextField(
                        value = name,
                        onValueChange = { name = it },
                        modifier = Modifier.fillMaxWidth().testTag(UiTags.QA_ADD_NAME),
                        label = stringResource(Res.string.qa_admin_add_question_name),
                        placeholder = stringResource(Res.string.qa_admin_add_question_name_hint),
                    )
                }
            }
        },
    )
}

/** The longest question the editor lets the operator type. */
private const val QUESTION_MAX_CHARS = 200
