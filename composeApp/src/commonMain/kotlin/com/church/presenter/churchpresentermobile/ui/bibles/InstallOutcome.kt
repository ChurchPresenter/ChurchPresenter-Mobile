package com.church.presenter.churchpresentermobile.ui.bibles

import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.platform.testTag
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_check
import com.church.presenter.churchpresentermobile.icons.ic_error_outline_outlined
import org.jetbrains.compose.resources.vectorResource
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.strings.bibles_done
import com.church.presenter.churchpresentermobile.strings.bibles_failed_title
import com.church.presenter.churchpresentermobile.strings.bibles_failure_checksum
import com.church.presenter.churchpresentermobile.strings.bibles_failure_corrupt
import com.church.presenter.churchpresentermobile.strings.bibles_failure_encoding
import com.church.presenter.churchpresentermobile.strings.bibles_failure_http
import com.church.presenter.churchpresentermobile.strings.bibles_failure_network
import com.church.presenter.churchpresentermobile.strings.bibles_failure_no_verses
import com.church.presenter.churchpresentermobile.strings.bibles_failure_not_a_bible
import com.church.presenter.churchpresentermobile.strings.bibles_failure_storage
import com.church.presenter.churchpresentermobile.strings.bibles_failure_unknown
import com.church.presenter.churchpresentermobile.strings.bibles_field_books
import com.church.presenter.churchpresentermobile.strings.bibles_field_license
import com.church.presenter.churchpresentermobile.strings.bibles_field_source
import com.church.presenter.churchpresentermobile.strings.bibles_field_verses
import com.church.presenter.churchpresentermobile.strings.bibles_license_not_stated
import com.church.presenter.churchpresentermobile.strings.bibles_open_in_bible
import com.church.presenter.churchpresentermobile.strings.bibles_ready_body
import com.church.presenter.churchpresentermobile.strings.bibles_ready_title
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.bibleimport.catalog.InstallFailure
import com.church.presenter.churchpresentermobile.bibleimport.catalog.InstallState
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun FailureNote(state: InstallState.Failed) {
    val colors = LocalAppColors.current
    Row(
        Modifier
            .padding(top = AppTheme.spacing.spacing16)
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.danger.copy(alpha = if (colors.isDark) 0.08f else 0.05f))
            .border(1.dp, colors.danger.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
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
                stringResource(Res.string.bibles_failed_title, state.bible.displayName),
                color = colors.danger,
                style = AppTheme.typography.labelMediumBold,
            )
            Text(
                failureText(state.failure),
                color = colors.secondary,
                style = AppTheme.typography.caption,
                modifier = Modifier.padding(top = AppTheme.spacing.spacing06),
            )
        }
    }
}

/** What went wrong, in words that say what to do about it. */
@Composable
internal fun failureText(failure: InstallFailure): String = stringResource(
    when (failure) {
        InstallFailure.NETWORK -> Res.string.bibles_failure_network
        InstallFailure.HTTP -> Res.string.bibles_failure_http
        InstallFailure.CHECKSUM -> Res.string.bibles_failure_checksum
        InstallFailure.CORRUPT -> Res.string.bibles_failure_corrupt
        InstallFailure.NOT_A_BIBLE -> Res.string.bibles_failure_not_a_bible
        InstallFailure.ENCODING -> Res.string.bibles_failure_encoding
        InstallFailure.NO_VERSES -> Res.string.bibles_failure_no_verses
        InstallFailure.STORAGE -> Res.string.bibles_failure_storage
        InstallFailure.UNKNOWN -> Res.string.bibles_failure_unknown
    },
)

/** Design 3c: the tick, "… is ready", the facts, and where to go next. */
@Composable
internal fun ReadyView(state: InstallState.Done, actions: InstallActions) {
    val bible = state.bible
    ReadyHeader(
        bible.displayName,
        stringResource(Res.string.bibles_ready_body, bible.source.format.label),
        state.installed.fileName,
    )
    FactRows(
        rows = listOf(
            stringResource(Res.string.bibles_field_books) to { FactValue(grouped(state.books)) },
            stringResource(Res.string.bibles_field_verses) to { FactValue(grouped(state.verses)) },
            stringResource(Res.string.bibles_field_source) to { FactValue(bible.source.label) },
            stringResource(Res.string.bibles_field_license) to {
                FactValue(state.installed.license.ifBlank { stringResource(Res.string.bibles_license_not_stated) })
            },
        ),
        modifier = Modifier.padding(top = AppTheme.spacing.spacing20),
    )
    ReadyButtons(actions.onDone, actions.onOpen, Modifier.padding(top = AppTheme.spacing.spacing20))
}

@Composable
internal fun ReadyHeader(title: String, body: String, fileName: String) {
    val colors = LocalAppColors.current
    val fileNameStyle = AppTheme.typography.caption.toSpanStyle().copy(color = colors.secondary)
    Column(
        Modifier.fillMaxWidth().padding(top = AppTheme.spacing.spacing06, bottom = AppTheme.spacing.spacing04),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(64.dp).clip(CircleShape).background(colors.chosenFill), contentAlignment = Alignment.Center) {
            Icon(
                vectorResource(IconsRes.drawable.ic_check),
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(30.dp),
            )
        }
        Text(
            stringResource(Res.string.bibles_ready_title, title),
            color = colors.text,
            style = AppTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = AppTheme.spacing.spacing20),
        )
        Text(
            buildAnnotatedString {
                append(body)
                append('\n')
                withStyle(fileNameStyle) { append(fileName) }
            },
            color = colors.muted,
            style = AppTheme.typography.caption,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = AppTheme.spacing.spacing10),
        )
    }
}

@Composable
internal fun ReadyButtons(onDone: () -> Unit, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10)) {
        StandardButton(
            text = stringResource(Res.string.bibles_done),
            onClick = onDone,
            modifier = Modifier.weight(1f).testTag(BiblesTags.INSTALL_DONE),
            hierarchy = ButtonHierarchy.Secondary,
            intent = ButtonIntent.Neutral,
        )
        StandardButton(
            text = stringResource(Res.string.bibles_open_in_bible),
            onClick = onOpen,
            modifier = Modifier.weight(PRIMARY_WEIGHT).testTag(BiblesTags.INSTALL_OPEN),
        )
    }
}
