package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.viewmodel.compose.viewModel
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.chip.FilterChip
import com.church.presenter.churchpresentermobile.composables.field.TextField
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_open_in_new_outlined
import com.church.presenter.churchpresentermobile.icons.ic_send
import com.church.presenter.churchpresentermobile.network.ContactReporter
import com.church.presenter.churchpresentermobile.openUrl
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.contact_email_invalid
import com.church.presenter.churchpresentermobile.strings.contact_email_label
import com.church.presenter.churchpresentermobile.strings.contact_error
import com.church.presenter.churchpresentermobile.strings.contact_message_label
import com.church.presenter.churchpresentermobile.strings.contact_name_label
import com.church.presenter.churchpresentermobile.strings.contact_network_error
import com.church.presenter.churchpresentermobile.strings.contact_open_browser
import com.church.presenter.churchpresentermobile.strings.contact_rate_limited_browser
import com.church.presenter.churchpresentermobile.strings.contact_send
import com.church.presenter.churchpresentermobile.strings.contact_sending
import com.church.presenter.churchpresentermobile.strings.contact_sent
import com.church.presenter.churchpresentermobile.strings.contact_type_bug
import com.church.presenter.churchpresentermobile.strings.contact_type_feature
import com.church.presenter.churchpresentermobile.strings.contact_type_feedback
import com.church.presenter.churchpresentermobile.strings.contact_type_label
import com.church.presenter.churchpresentermobile.strings.contact_type_testimonial
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.viewmodel.ContactType
import com.church.presenter.churchpresentermobile.viewmodel.ContactViewModel
import com.church.presenter.churchpresentermobile.viewmodel.SendStatus
import com.church.presenter.churchpresentermobile.viewmodel.isAcceptableContactEmail
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * Send a feature request, bug report, feedback or testimonial to the
 * ChurchPresenter team. The mobile counterpart of the desktop's Contact Us
 * dialog, feeding the same inbox.
 *
 * Available in both modes: the endpoint is a public HTTPS one, so this needs no
 * desktop — only an internet connection. The browser button is always offered,
 * both as the rate-limit escape hatch and for anyone who would rather use the
 * public web form.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContactScreen(
    appVersion: String,
    modifier: Modifier = Modifier,
    /**
     * Injected only by tests, matching the seam [SongsTable] and
     * [PicturesScreen] already use. The screen still owns its ViewModel in every
     * real caller — this is how the send path is reachable without a socket.
     */
    providedViewModel: ContactViewModel? = null,
) {
    val colors = LocalAppColors.current
    val vm: ContactViewModel = providedViewModel
        ?: viewModel(key = "contact") { ContactViewModel(appVersion) }

    val type by vm.type.collectAsState()
    val name by vm.name.collectAsState()
    val email by vm.email.collectAsState()
    val message by vm.message.collectAsState()
    val status by vm.status.collectAsState()
    val showEmailError by vm.showEmailError.collectAsState()

    // Captured in composable scope so the ViewModel can report without resource lookups.
    val errorText = stringResource(Res.string.contact_error)
    val networkText = stringResource(Res.string.contact_network_error)
    val rateLimitedText = stringResource(Res.string.contact_rate_limited_browser)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(rememberScrollState())
            .padding(AppTheme.spacing.spacing16),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing16),
    ) {
        Text(
            text = stringResource(Res.string.contact_type_label),
            color = colors.muted,
            style = AppTheme.typography.labelSmall,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08)) {
            typeLabels.forEach { (value, label) ->
                FilterChip(
                    label = stringResource(label),
                    selected = type == value,
                    onSelectedChange = { vm.setType(value) },
                    modifier = Modifier.testTag(UiTags.contactType(value.key)),
                )
            }
        }

        ContactFields(
            name = name,
            email = email,
            message = message,
            showEmailError = showEmailError && !isAcceptableContactEmail(email),
            onName = vm::setName,
            onEmail = vm::setEmail,
            onEmailLeft = vm::onEmailFieldLeft,
            onMessage = vm::setMessage,
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10),
            modifier = Modifier.fillMaxWidth(),
        ) {
            StandardButton(
                text = if (status is SendStatus.Sending) {
                    stringResource(Res.string.contact_sending)
                } else {
                    stringResource(Res.string.contact_send)
                },
                onClick = { vm.send(errorText, networkText, rateLimitedText) },
                modifier = Modifier.weight(1f).testTag(UiTags.CONTACT_SEND),
                hierarchy = ButtonHierarchy.Secondary,
                intent = ButtonIntent.Neutral,
                icon = vectorResource(IconsRes.drawable.ic_send),
                fullWidth = true,
            )
            StandardButton(
                text = stringResource(Res.string.contact_open_browser),
                onClick = { openUrl(ContactReporter.WEB_CONTACT_URL) },
                modifier = Modifier.weight(1f).testTag(UiTags.CONTACT_OPEN_BROWSER),
                hierarchy = ButtonHierarchy.Secondary,
                intent = ButtonIntent.Neutral,
                icon = vectorResource(IconsRes.drawable.ic_open_in_new_outlined),
                fullWidth = true,
            )
        }

        when (val s = status) {
            SendStatus.Sent -> Text(
                text = stringResource(Res.string.contact_sent),
                color = colors.accent,
                style = AppTheme.typography.caption,
                modifier = Modifier.testTag(UiTags.CONTACT_SENT),
            )
            is SendStatus.Error -> Text(
                text = s.text,
                color = colors.danger,
                style = AppTheme.typography.caption,
                modifier = Modifier.testTag(UiTags.CONTACT_ERROR),
            )
            else -> Unit
        }
    }
}

/** Who is writing, how to answer them, and what they want to say. */
@Composable
private fun ContactFields(
    name: String,
    email: String,
    message: String,
    showEmailError: Boolean,
    onName: (String) -> Unit,
    onEmail: (String) -> Unit,
    onEmailLeft: () -> Unit,
    onMessage: (String) -> Unit,
) {
    TextField(
        value = name,
        onValueChange = onName,
        modifier = Modifier.fillMaxWidth().testTag(UiTags.CONTACT_NAME),
        label = stringResource(Res.string.contact_name_label),
    )
    TextField(
        value = email,
        onValueChange = onEmail,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(UiTags.CONTACT_EMAIL)
            // Left, not merely unfocused: the field reports through its column.
            .onFocusChanged { if (!it.hasFocus) onEmailLeft() },
        label = stringResource(Res.string.contact_email_label),
        error = stringResource(Res.string.contact_email_invalid).takeIf { showEmailError },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
    )
    TextField(
        value = message,
        onValueChange = onMessage,
        modifier = Modifier.fillMaxWidth().testTag(UiTags.CONTACT_MESSAGE),
        label = stringResource(Res.string.contact_message_label),
        multiline = true,
    )
}

private val typeLabels: List<Pair<ContactType, StringResource>> = listOf(
    ContactType.FEATURE to Res.string.contact_type_feature,
    ContactType.FEEDBACK to Res.string.contact_type_feedback,
    ContactType.TESTIMONIAL to Res.string.contact_type_testimonial,
    ContactType.BUG to Res.string.contact_type_bug,
)
