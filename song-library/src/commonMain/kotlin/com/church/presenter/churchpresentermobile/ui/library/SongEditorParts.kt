package com.church.presenter.churchpresentermobile.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import com.church.presenter.churchpresentermobile.composables.field.TextField
import com.church.presenter.churchpresentermobile.model.LibraryField
import com.church.presenter.churchpresentermobile.model.LibraryValidation
import com.church.presenter.churchpresentermobile.model.LocalSong
import com.church.presenter.churchpresentermobile.model.ValidationResult
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.editor_field_author
import com.church.presenter.churchpresentermobile.strings.editor_field_book
import com.church.presenter.churchpresentermobile.strings.editor_field_copyright
import com.church.presenter.churchpresentermobile.strings.editor_field_number
import com.church.presenter.churchpresentermobile.strings.editor_preview
import com.church.presenter.churchpresentermobile.strings.editor_sections
import com.church.presenter.churchpresentermobile.ui.SCREEN_ASPECT_RATIO
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import org.jetbrains.compose.resources.stringResource

/** A song's number and the book it is in, side by side. */
@Composable
internal fun NumberAndBook(
    song: LocalSong,
    numberWarning: String?,
    onNumber: (String) -> Unit,
    onBook: (String) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08)) {
        TextField(
            value = song.number.take(LibraryValidation.MAX_FIELD_CHARS),
            onValueChange = { onNumber(it.take(LibraryValidation.MAX_FIELD_CHARS)) },
            modifier = Modifier.weight(1f).testTag(LibraryTags.FIELD_NUMBER),
            label = stringResource(Res.string.editor_field_number),
            warning = numberWarning,
        )
        TextField(
            value = (song.bookName.orEmpty()).take(LibraryValidation.MAX_FIELD_CHARS),
            onValueChange = { onBook(it.take(LibraryValidation.MAX_FIELD_CHARS)) },
            modifier = Modifier.weight(2f).testTag(LibraryTags.FIELD_BOOK),
            label = stringResource(Res.string.editor_field_book),
        )
    }
}

/** Who wrote a song and who holds its copyright. */
@Composable
internal fun CreditFields(song: LocalSong, onAuthor: (String) -> Unit, onCopyright: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12)) {
        TextField(
            value = (song.author.orEmpty()).take(LibraryValidation.MAX_FIELD_CHARS),
            onValueChange = { onAuthor(it.take(LibraryValidation.MAX_FIELD_CHARS)) },
            modifier = Modifier.testTag(LibraryTags.FIELD_AUTHOR),
            label = stringResource(Res.string.editor_field_author),
        )
        TextField(
            value = (song.copyright.orEmpty()).take(LibraryValidation.MAX_FIELD_CHARS),
            onValueChange = { onCopyright(it.take(LibraryValidation.MAX_FIELD_CHARS)) },
            modifier = Modifier.testTag(LibraryTags.FIELD_COPYRIGHT),
            label = stringResource(Res.string.editor_field_copyright),
        )
    }
}

/** The slide being written, in a screen-shaped frame under its label. */
@Composable
internal fun PreviewStrip(slide: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06)) {
        Text(
            text = stringResource(Res.string.editor_preview),
            color = LocalAppColors.current.muted,
            style = AppTheme.typography.labelSmall,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(SCREEN_ASPECT_RATIO)
                .clip(AppTheme.shapes.radius12),
        ) {
            slide()
        }
    }
}

/** The label over a song's sections, with what is wrong with them as a whole. */
@Composable
internal fun SectionsHeading(validation: ValidationResult) {
    Text(
        text = stringResource(Res.string.editor_sections),
        color = LocalAppColors.current.accent,
        style = AppTheme.typography.labelMedium,
    )
    validation.errors[LibraryField.SECTIONS]?.let { ProblemText(it, isError = true) }
    validation.warnings[LibraryField.SECTIONS]?.let { ProblemText(it, isError = false) }
}
