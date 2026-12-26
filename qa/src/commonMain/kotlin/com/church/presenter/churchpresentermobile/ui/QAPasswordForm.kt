package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.field.PasswordField
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.qa_password_continue
import com.church.presenter.churchpresentermobile.strings.qa_password_hide
import com.church.presenter.churchpresentermobile.strings.qa_password_hint
import com.church.presenter.churchpresentermobile.strings.qa_password_label
import com.church.presenter.churchpresentermobile.strings.qa_password_refused
import com.church.presenter.churchpresentermobile.strings.qa_password_show
import com.church.presenter.churchpresentermobile.strings.qa_password_title
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import org.jetbrains.compose.resources.stringResource

/**
 * Asks for the desktop's Q&A password, in place of the board it guards.
 *
 * @param refused The desktop did not accept the last one.
 * @param onSubmit Called with the password typed; never blank.
 */
@Composable
internal fun QAPasswordForm(
    refused: Boolean,
    onSubmit: (String) -> Unit,
) {
    var password by remember { mutableStateOf("") }
    Box(modifier = Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.Center) {
        Column(
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing16),
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(AppTheme.spacing.spacing24)
                .widthIn(max = AppTheme.sizes.size600),
        ) {
            Text(
                stringResource(Res.string.qa_password_title),
                color = AppTheme.colors.text,
                style = AppTheme.typography.titleLarge,
            )
            PasswordField(
                value = password,
                onValueChange = { password = it },
                label = stringResource(Res.string.qa_password_label),
                showContentDescription = stringResource(Res.string.qa_password_show),
                hideContentDescription = stringResource(Res.string.qa_password_hide),
                modifier = Modifier.testTag(UiTags.QA_PASSWORD),
                helper = stringResource(Res.string.qa_password_hint),
                error = if (refused && password.isEmpty()) stringResource(Res.string.qa_password_refused) else null,
            )
            StandardButton(
                text = stringResource(Res.string.qa_password_continue),
                onClick = {
                    onSubmit(password)
                    // An empty field is what lets the refusal show: this form may still be here when it comes.
                    password = ""
                },
                modifier = Modifier.testTag(UiTags.QA_PASSWORD_SUBMIT),
                enabled = password.isNotBlank(),
                fullWidth = true,
            )
        }
    }
}
