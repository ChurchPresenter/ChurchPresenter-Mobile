package com.church.presenter.churchpresentermobile.composables.field

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import com.church.presenter.churchpresentermobile.composables.defaults.MobileFieldDefaults
import com.church.presenter.churchpresentermobile.composables.model.FieldState
import com.church.presenter.churchpresentermobile.composables.model.fieldState
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * A read-only field that opens something to pick from: a menu, the date picker. It looks
 * Focused while [open]; the whole field, label included, is the target.
 */
@Composable
internal fun PickerField(
    label: String?,
    text: String?,
    placeholder: String?,
    open: Boolean,
    onOpen: (() -> Unit)?,
    modifier: Modifier,
    enabled: Boolean,
    interactionSource: MutableInteractionSource,
    error: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val hovered by interactionSource.collectIsHoveredAsState()
    val problem = if (error != null) FieldState.Error else null
    val state = fieldState(enabled, readOnly = false, problem = problem, focused = open, hovered = hovered)
    val colors = AppTheme.colors.fieldColors(state)
    Column(
        // With no [onOpen] the caller's modifier takes the tap (an exposed dropdown's anchor).
        modifier = modifier.then(
            onOpen?.let { Modifier.clickable(interactionSource, null, enabled, role = Role.DropdownList, onClick = it) }
                ?: Modifier.semantics(mergeDescendants = true) {
                    role = Role.DropdownList
                    if (!enabled) disabled()
                },
        ),
        verticalArrangement = Arrangement.spacedBy(MobileFieldDefaults.LabelGap),
    ) {
        label?.let { Text(it, color = colors.label, style = AppTheme.typography.labelMedium) }
        FieldDecoration(
            value = text.orEmpty(),
            colors = colors,
            multiline = false,
            enabled = enabled,
            isError = error != null,
            visualTransformation = VisualTransformation.None,
            interactionSource = interactionSource,
            placeholder = placeholder,
            leading = leading,
            trailing = trailing,
            // As wide as the field, like a text field's own box.
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = text.orEmpty(),
                color = colors.value,
                style = AppTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        FieldMessage(colors, helper = null, error = error, warning = null)
    }
}
