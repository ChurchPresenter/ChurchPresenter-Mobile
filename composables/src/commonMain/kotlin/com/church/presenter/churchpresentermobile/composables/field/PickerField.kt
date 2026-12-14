package com.church.presenter.churchpresentermobile.composables.field

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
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
    onOpen: () -> Unit,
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
        modifier = modifier.clickable(interactionSource, null, enabled, role = Role.DropdownList, onClick = onOpen),
        verticalArrangement = Arrangement.spacedBy(MobileFieldDefaults.LabelGap),
    ) {
        label?.let { BasicText(it, style = AppTheme.typography.labelMedium.copy(color = colors.label)) }
        FieldBox(state, colors, multiline = false, leading, trailing, interactionSource) {
            BasicText(
                text = text ?: placeholder.orEmpty(),
                style = AppTheme.typography.bodyLarge.copy(
                    color = if (text == null) colors.placeholder else colors.value,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        FieldMessage(colors, helper = null, error = error, warning = null)
    }
}
