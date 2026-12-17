package com.church.presenter.churchpresentermobile.ui.bibles

import com.church.presenter.churchpresentermobile.composables.field.TextField
import androidx.compose.runtime.getValue
import com.church.presenter.churchpresentermobile.composables.model.SpinnerSize
import com.church.presenter.churchpresentermobile.composables.progress.ProgressSpinner
import com.church.presenter.churchpresentermobile.composables.chip.Tag
import androidx.compose.runtime.setValue
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_delete_outlined
import com.church.presenter.churchpresentermobile.icons.ic_description_outlined
import com.church.presenter.churchpresentermobile.icons.ic_error_outline_outlined
import com.church.presenter.churchpresentermobile.icons.ic_file_open_outlined
import com.church.presenter.churchpresentermobile.icons.ic_lock_outlined
import com.church.presenter.churchpresentermobile.icons.ic_menu_book_outlined
import org.jetbrains.compose.resources.vectorResource
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.strings.action_cancel
import com.church.presenter.churchpresentermobile.strings.bibles_convert_change
import com.church.presenter.churchpresentermobile.strings.bibles_convert_choose
import com.church.presenter.churchpresentermobile.strings.bibles_convert_choose_another
import com.church.presenter.churchpresentermobile.strings.bibles_convert_choose_body
import com.church.presenter.churchpresentermobile.strings.bibles_convert_field_abbreviation
import com.church.presenter.churchpresentermobile.strings.bibles_convert_field_title
import com.church.presenter.churchpresentermobile.strings.bibles_convert_from_abbreviation
import com.church.presenter.churchpresentermobile.strings.bibles_convert_install
import com.church.presenter.churchpresentermobile.strings.bibles_convert_installed_body
import com.church.presenter.churchpresentermobile.strings.bibles_convert_preview
import com.church.presenter.churchpresentermobile.strings.bibles_convert_reading
import com.church.presenter.churchpresentermobile.strings.bibles_convert_replaces
import com.church.presenter.churchpresentermobile.strings.bibles_convert_saved_as
import com.church.presenter.churchpresentermobile.strings.bibles_convert_step_detected
import com.church.presenter.churchpresentermobile.strings.bibles_convert_step_save
import com.church.presenter.churchpresentermobile.strings.bibles_convert_step_source
import com.church.presenter.churchpresentermobile.strings.bibles_convert_unreadable
import com.church.presenter.churchpresentermobile.strings.bibles_field_books
import com.church.presenter.churchpresentermobile.strings.bibles_field_format
import com.church.presenter.churchpresentermobile.strings.bibles_field_language
import com.church.presenter.churchpresentermobile.strings.bibles_field_verses
import com.church.presenter.churchpresentermobile.strings.bibles_in_use
import com.church.presenter.churchpresentermobile.strings.bibles_installed_empty
import com.church.presenter.churchpresentermobile.strings.bibles_origin_desktop
import com.church.presenter.churchpresentermobile.strings.bibles_origin_file
import com.church.presenter.churchpresentermobile.strings.bibles_remove
import com.church.presenter.churchpresentermobile.strings.bibles_remove_body
import com.church.presenter.churchpresentermobile.strings.bibles_remove_title
import com.church.presenter.churchpresentermobile.strings.bibles_use
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.bibleimport.BibleXmlFormat
import com.church.presenter.churchpresentermobile.library.InstallDetails
import com.church.presenter.churchpresentermobile.model.InstalledBible
import com.church.presenter.churchpresentermobile.ui.ScrollingDialogBody
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.viewmodel.ConvertPhase
import com.church.presenter.churchpresentermobile.viewmodel.PickedBible
import org.jetbrains.compose.resources.stringResource

/**
 * Design 4a–4d: source file, what it was detected as, what to save it as, and the button.
 *
 * The form scrolls; the button stays pinned to the bottom, in its own bar.
 */
@Composable
internal fun ConvertForm(ui: ConvertUi, actions: ConvertActions, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    Column(modifier.testTag(BiblesTags.CONVERT).fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(AppTheme.spacing.spacing16)) {
            when (val phase = ui.phase) {
                ConvertPhase.Empty -> ChooseFile(actions.onPick)
                is ConvertPhase.Installed -> {
                    ReadyHeader(
                        phase.bible.title,
                        stringResource(Res.string.bibles_convert_installed_body),
                        phase.bible.fileName,
                    )
                }
                else -> ConvertBody(ui, actions)
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .background(colors.bibleBottomBarFill)
                .padding(
                    start = AppTheme.spacing.spacing16,
                    end = AppTheme.spacing.spacing16,
                    top = AppTheme.spacing.spacing12,
                    bottom = AppTheme.spacing.spacing24,
                )
                .navigationBarsPadding(),
        ) {
            when (ui.phase) {
                is ConvertPhase.Unreadable -> StandardButton(
                    text = stringResource(Res.string.bibles_convert_choose_another),
                    onClick = actions.onPick,
                    modifier = Modifier.fillMaxWidth().testTag(BiblesTags.CONVERT_PICK),
                    hierarchy = ButtonHierarchy.Secondary,
                    intent = ButtonIntent.Neutral,
                )
                is ConvertPhase.Installed -> ReadyButtons(actions.onDone, actions.onOpen)
                ConvertPhase.Empty -> StandardButton(
                    text = stringResource(Res.string.bibles_convert_choose),
                    onClick = actions.onPick,
                    modifier = Modifier.fillMaxWidth().testTag(BiblesTags.CONVERT_PICK),
                    icon = vectorResource(IconsRes.drawable.ic_file_open_outlined),
                )
                else -> StandardButton(
                    text = stringResource(Res.string.bibles_convert_install),
                    onClick = actions.onConvert,
                    modifier = Modifier.fillMaxWidth().testTag(BiblesTags.CONVERT_INSTALL),
                    enabled = ui.phase is ConvertPhase.Ready && ui.title.isNotBlank(),
                )
            }
        }
    }
}

@Composable
private fun ChooseFile(onPick: () -> Unit) {
    val colors = LocalAppColors.current
    Column(
        Modifier.fillMaxWidth().padding(
            top = AppTheme.spacing.spacing64,
            start = AppTheme.spacing.spacing16,
            end = AppTheme.spacing.spacing16,
        ).clickable(onClick = onPick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(72.dp).clip(AppTheme.shapes.radius24).background(colors.hueOf(BibleXmlFormat.ZEFANIA).tint),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                vectorResource(IconsRes.drawable.ic_description_outlined),
                contentDescription = null,
                tint = colors.hueOf(BibleXmlFormat.ZEFANIA).fg,
                modifier = Modifier.size(32.dp),
            )
        }
        Text(
            stringResource(Res.string.bibles_convert_choose),
            color = colors.text,
            style = AppTheme.typography.titleSmall,
            modifier = Modifier.padding(top = AppTheme.spacing.spacing20),
        )
        Text(
            stringResource(Res.string.bibles_convert_choose_body),
            color = colors.muted,
            style = AppTheme.typography.caption,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = AppTheme.spacing.spacing08),
        )
    }
}

@Composable
private fun ConvertBody(ui: ConvertUi, actions: ConvertActions) {
    val colors = LocalAppColors.current
    val phase = ui.phase
    val unreadable = phase is ConvertPhase.Unreadable
    Overline(
        stringResource(Res.string.bibles_convert_step_source),
        Modifier.padding(start = AppTheme.spacing.spacing04, bottom = AppTheme.spacing.spacing10),
    )
    SourceFileCard(ui.file, unreadable, actions.onPick)
    when (phase) {
        is ConvertPhase.Unreadable -> ErrorCard(phase)
        ConvertPhase.Reading -> Row(
            Modifier.padding(top = AppTheme.spacing.spacing24, start = AppTheme.spacing.spacing04),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10),
        ) {
            ProgressSpinner(
                size = SpinnerSize.Inline,
            )
            Text(
                stringResource(Res.string.bibles_convert_reading),
                color = colors.muted,
                style = AppTheme.typography.caption,
            )
        }
        is ConvertPhase.Ready, ConvertPhase.Installing -> {
            val detected = (phase as? ConvertPhase.Ready)?.detected
            if (detected != null) {
                Overline(
                    stringResource(Res.string.bibles_convert_step_detected),
                    Modifier.padding(
                        start = AppTheme.spacing.spacing04,
                        top = AppTheme.spacing.spacing24,
                        bottom = AppTheme.spacing.spacing10,
                    ),
                )
                FactRows(
                    listOf(
                        stringResource(Res.string.bibles_field_format) to {
                            Tag(detected.format.label, allCaps = false)
                        },
                        stringResource(Res.string.bibles_field_language) to { FactValue(detected.languageName) },
                        stringResource(Res.string.bibles_field_books) to { FactValue(grouped(detected.books)) },
                        stringResource(Res.string.bibles_field_verses) to { FactValue(grouped(detected.verses)) },
                    ),
                )
            }
            SaveAs(ui, actions)
            detected?.preview?.let { (reference, text) -> Preview(reference, text) }
        }
        else -> Unit
    }
}

@Composable
private fun SourceFileCard(file: PickedBible?, unreadable: Boolean, onChange: () -> Unit) {
    val colors = LocalAppColors.current
    val zefania = colors.hueOf(BibleXmlFormat.ZEFANIA)
    val edge = if (unreadable) colors.danger.copy(alpha = 0.4f) else colors.bibleCardEdge
    BiblesCard(Modifier.fillMaxWidth(), edge = edge) {
        Row(
            Modifier.padding(AppTheme.spacing.spacing16),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
        ) {
            Box(
                Modifier
                    .size(42.dp)
                    .clip(AppTheme.shapes.radius12)
                    .background(
                        if (unreadable) colors.errorTint else zefania.tint,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    vectorResource(IconsRes.drawable.ic_description_outlined),
                    contentDescription = null,
                    tint = if (unreadable) colors.danger else zefania.fg,
                    modifier = Modifier.size(21.dp),
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    file?.fileName.orEmpty(),
                    color = colors.text,
                    style = AppTheme.typography.caption,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    sizeLabel(file?.sizeBytes ?: 0),
                    color = colors.muted,
                    style = AppTheme.typography.caption,
                    modifier = Modifier.padding(top = AppTheme.spacing.spacing06),
                )
            }
            StandardButton(
                text = stringResource(Res.string.bibles_convert_change),
                onClick = onChange,
                hierarchy = ButtonHierarchy.Tertiary,
            )
        }
    }
}

@Composable
private fun ErrorCard(phase: ConvertPhase.Unreadable) {
    val colors = LocalAppColors.current
    Row(
        Modifier
            .testTag(BiblesTags.CONVERT_ERROR)
            .padding(top = AppTheme.spacing.spacing12)
            .fillMaxWidth()
            .clip(AppTheme.shapes.radius16)
            .background(colors.danger.copy(alpha = if (colors.isDark) 0.08f else 0.05f))
            .border(1.dp, colors.danger.copy(alpha = 0.28f), AppTheme.shapes.radius16)
            .padding(AppTheme.spacing.spacing16),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10),
    ) {
        Icon(
            vectorResource(IconsRes.drawable.ic_error_outline_outlined),
            contentDescription = null,
            tint = colors.danger,
            modifier = Modifier.size(18.dp),
        )
        Column {
            Text(
                stringResource(Res.string.bibles_convert_unreadable),
                color = colors.danger,
                style = AppTheme.typography.labelMediumBold,
            )
            Text(
                failureText(phase.failure),
                color = colors.secondary,
                style = AppTheme.typography.caption,
                modifier = Modifier.padding(top = AppTheme.spacing.spacing06),
            )
        }
    }
}

@Composable
private fun SaveAs(ui: ConvertUi, actions: ConvertActions) {
    val colors = LocalAppColors.current
    Overline(
        stringResource(Res.string.bibles_convert_step_save),
        Modifier.padding(
            start = AppTheme.spacing.spacing04,
            top = AppTheme.spacing.spacing24,
            bottom = AppTheme.spacing.spacing10,
        ),
    )
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10)) {
        TextField(
            value = ui.title,
            onValueChange = actions.onTitle,
            modifier = Modifier.testTag(BiblesTags.CONVERT_TITLE),
            label = stringResource(Res.string.bibles_convert_field_title),
        )
        TextField(
            value = ui.abbreviation,
            onValueChange = actions.onAbbreviation,
            modifier = Modifier.testTag(BiblesTags.CONVERT_ABBREVIATION),
            label = stringResource(Res.string.bibles_convert_field_abbreviation),
        )
        Row(
            Modifier.padding(
                start = AppTheme.spacing.spacing04,
                end = AppTheme.spacing.spacing04,
                top = AppTheme.spacing.spacing04,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
        ) {
            Icon(
                vectorResource(IconsRes.drawable.ic_lock_outlined),
                contentDescription = null,
                tint = colors.muted,
                modifier = Modifier.size(13.dp),
            )
            Text(
                stringResource(Res.string.bibles_convert_saved_as),
                color = colors.muted,
                style = AppTheme.typography.caption,
            )
            Text(
                ui.savedFileName,
                color = colors.text,
                style = AppTheme.typography.labelSmall,
            )
            Box(Modifier.weight(1f))
            Text(
                stringResource(Res.string.bibles_convert_from_abbreviation),
                color = colors.muted,
                style = AppTheme.typography.caption,
            )
        }
        if (ui.replaces) {
            Text(
                stringResource(Res.string.bibles_convert_replaces, ui.savedFileName),
                color = colors.warning,
                style = AppTheme.typography.caption,
                modifier = Modifier.testTag(
                    BiblesTags.CONVERT_REPLACES,
                ).padding(horizontal = AppTheme.spacing.spacing04),
            )
        }
    }
}

@Composable
private fun Preview(reference: String, text: String) {
    val colors = LocalAppColors.current
    BiblesCard(Modifier.padding(top = AppTheme.spacing.spacing16).fillMaxWidth(), radius = AppTheme.radius.radius12) {
        Column(Modifier.padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing12)) {
            Text(
                stringResource(Res.string.bibles_convert_preview, reference).uppercase(),
                color = colors.muted,
                style = AppTheme.typography.overline,
                modifier = Modifier.padding(bottom = AppTheme.spacing.spacing08),
            )
            Text(
                text,
                color = colors.secondary,
                style = AppTheme.typography.caption,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * The translations on this device — "Manage" on a phone, "Installed" on a tablet. Choosing one
 * makes it the one read; removing asks first, since a service may be relying on it.
 */
@Composable
internal fun InstalledList(
    installed: List<InstalledBible>,
    activeId: String,
    onUse: (String) -> Unit,
    onRemove: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    var confirming by remember { mutableStateOf<InstalledBible?>(null) }
    Column(
        modifier.testTag(
            BiblesTags.INSTALLED,
        ).fillMaxWidth().verticalScroll(rememberScrollState()).padding(AppTheme.spacing.spacing16),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
    ) {
        if (installed.isEmpty()) {
            Text(
                stringResource(Res.string.bibles_installed_empty),
                color = colors.muted,
                style = AppTheme.typography.caption,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = AppTheme.spacing.spacing48),
            )
        }
        installed.forEach { bible ->
            InstalledRow(bible, bible.id == activeId, { onUse(bible.id) }, { confirming = bible })
        }
    }
    confirming?.let { bible ->
        AlertDialog(
            onDismissRequest = { confirming = null },
            containerColor = colors.sheetBackground,
            title = { Text(stringResource(Res.string.bibles_remove_title, bible.title), color = colors.text) },
            text = {
                ScrollingDialogBody { Text(stringResource(Res.string.bibles_remove_body), color = colors.secondary) }
            },
            confirmButton = {
                StandardButton(
                    text = stringResource(Res.string.bibles_remove),
                    onClick = { onRemove(bible.id); confirming = null },
                    modifier = Modifier.testTag(BiblesTags.REMOVE_CONFIRM),
                    hierarchy = ButtonHierarchy.Tertiary,
                    intent = ButtonIntent.Critical,
                )
            },
            dismissButton = {
                StandardButton(
                    text = stringResource(Res.string.action_cancel),
                    onClick = { confirming = null },
                    hierarchy = ButtonHierarchy.Tertiary,
                    intent = ButtonIntent.Neutral,
                )
            },
        )
    }
}

@Composable
private fun InstalledRow(bible: InstalledBible, active: Boolean, onUse: () -> Unit, onRemove: () -> Unit) {
    val colors = LocalAppColors.current
    val origin = when {
        bible.origin == InstallDetails.ORIGIN_FILE -> stringResource(Res.string.bibles_origin_file)
        bible.origin.isNotBlank() -> bible.origin
        else -> stringResource(Res.string.bibles_origin_desktop)
    }
    val shape = AppTheme.shapes.radius16
    Row(
        Modifier
            .testTag(BiblesTags.installedRow(bible.id))
            .semantics { selected = active }
            .fillMaxWidth()
            .clip(shape)
            .background(if (active) colors.bibleChosenFill else colors.bibleCardFill)
            .border(1.dp, if (active) colors.bibleChosenEdge else colors.bibleCardEdge, shape)
            .clickable(onClick = onUse)
            .padding(
                start = AppTheme.spacing.spacing16,
                top = AppTheme.spacing.spacing12,
                bottom = AppTheme.spacing.spacing12,
                end = AppTheme.spacing.spacing06,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
    ) {
        Icon(
            vectorResource(IconsRes.drawable.ic_menu_book_outlined),
            contentDescription = null,
            tint = if (active) colors.accent else colors.muted,
            modifier = Modifier.size(18.dp),
        )
        Column(Modifier.weight(1f)) {
            Text(
                bible.title,
                color = colors.text,
                style = AppTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                listOf(bible.abbreviation, bible.languageName, bible.coverage, origin, sizeLabel(bible.sizeBytes))
                    .filter { it.isNotBlank() }
                    .joinToString(" · "),
                color = colors.bibleSelectorSubtle,
                style = AppTheme.typography.caption,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = AppTheme.spacing.spacing06),
            )
        }
        Text(
            stringResource(if (active) Res.string.bibles_in_use else Res.string.bibles_use),
            color = if (active) colors.accent else colors.muted,
            style = AppTheme.typography.labelSmallBold,
        )
        IconButton(
            icon = vectorResource(IconsRes.drawable.ic_delete_outlined),
            contentDescription = stringResource(Res.string.bibles_remove),
            onClick = onRemove,
            modifier = Modifier.testTag(BiblesTags.remove(bible.id)),
        )
    }
}

