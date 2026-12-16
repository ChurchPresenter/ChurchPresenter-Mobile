package com.church.presenter.churchpresentermobile.composables.field

import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.VisualTransformation
import com.church.presenter.churchpresentermobile.composables.defaults.MobileFieldDefaults
import com.church.presenter.churchpresentermobile.composables.feedback.InlineMessage
import com.church.presenter.churchpresentermobile.composables.model.FieldState
import com.church.presenter.churchpresentermobile.composables.model.MessageIntent
import com.church.presenter.churchpresentermobile.composables.model.fieldState
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * A text field with its label above and its helper or problem below, from the Text field board:
 * Material3's outlined text field, decorated with [OutlinedTextFieldDefaults.DecorationBox] in
 * the board's colors, padding and borders.
 *
 * 52dp tall (multiline: from 112dp, growing to six lines and then scrolling). The focused
 * look shows on a tap as well as from the keyboard: the field is where typing goes.
 * An [error] replaces a [warning], and either replaces the [helper].
 *
 * @param value the text.
 * @param onValueChange called with the new text as it is typed.
 * @param modifier applied to the whole column: label, field and message.
 * @param label the name above the field; null for a search field.
 * @param placeholder shown while [value] is empty.
 * @param leadingIcon a 20dp icon before the text, such as search.
 * @param trailing a 40dp control inside the end of the field: clear, show password, swatch.
 * @param helper a hint under the field.
 * @param error a problem with the value; turns the field red.
 * @param warning a caution about the value; turns the border amber.
 * @param readOnly the value can be selected and copied but not changed.
 * @param enabled whether the field takes input at all.
 * @param multiline lets the value wrap onto more lines.
 * @param keyboardOptions the keyboard to show: numbers for a number field.
 * @param keyboardActions what the keyboard's action key does: Go in an address bar, Done in a number field.
 * @param visualTransformation how the value is drawn: dots for a password.
 * @param interactionSource drives the hover and focus looks..
 */
@Composable
fun TextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    leadingIcon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
    helper: String? = null,
    error: String? = null,
    warning: String? = null,
    readOnly: Boolean = false,
    enabled: Boolean = true,
    multiline: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    FieldLayout(
        value, onValueChange, modifier, label, placeholder,
        leading = leadingIcon?.let { icon -> { FieldLeadingIcon(icon) } },
        trailing, helper, error, warning, readOnly, enabled, multiline,
        keyboardOptions, visualTransformation, interactionSource,
        keyboardActions = keyboardActions,
    )
}

/** [TextField]'s body, with the field's leading slot open to any picture and a value font. */
@Suppress("LongParameterList")
@Composable
internal fun FieldLayout(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier,
    label: String?,
    placeholder: String?,
    leading: (@Composable () -> Unit)?,
    trailing: (@Composable () -> Unit)?,
    helper: String?,
    error: String?,
    warning: String?,
    readOnly: Boolean,
    enabled: Boolean,
    multiline: Boolean,
    keyboardOptions: KeyboardOptions,
    visualTransformation: VisualTransformation,
    interactionSource: MutableInteractionSource,
    valueFont: FontFamily? = null,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    // Pasted or synced text can carry paragraph separators Android's text layout crashes on.
    val safeValue = value.layoutSafe()
    val focused by interactionSource.collectIsFocusedAsState()
    val hovered by interactionSource.collectIsHoveredAsState()
    val problem = when {
        error != null -> FieldState.Error
        warning != null -> FieldState.Warning
        else -> null
    }
    val state = fieldState(enabled, readOnly, problem, focused, hovered)
    val colors = AppTheme.colors.fieldColors(state)
    val typography = AppTheme.typography
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(MobileFieldDefaults.LabelGap)) {
        label?.let { Text(it, color = colors.label, style = typography.labelMedium) }
        BasicTextField(
            value = safeValue,
            onValueChange = { onValueChange(it.layoutSafe()) },
            modifier = Modifier
                .fillMaxWidth()
                .hoverable(interactionSource, enabled)
                // Read aloud with the field, as Material's own fields do: a red border alone says nothing.
                .semantics { if (error != null) error(error) },
            enabled = enabled,
            readOnly = readOnly,
            textStyle = typography.bodyLarge.copy(color = colors.value).let { style ->
                valueFont?.let { style.copy(fontFamily = it) } ?: style
            },
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            singleLine = !multiline,
            maxLines = if (multiline) MobileFieldDefaults.MULTILINE_MAX_LINES else 1,
            visualTransformation = visualTransformation,
            interactionSource = interactionSource,
            cursorBrush = SolidColor(AppTheme.colors.accent),
            decorationBox = { inner ->
                FieldDecoration(
                    value = safeValue,
                    colors = colors,
                    multiline = multiline,
                    enabled = enabled,
                    isError = error != null,
                    visualTransformation = visualTransformation,
                    interactionSource = interactionSource,
                    placeholder = placeholder,
                    leading = leading,
                    trailing = trailing,
                    inner = inner,
                )
            },
        )
        FieldMessage(colors, helper, error, warning)
    }
}

/**
 * The field's box: Material3's [OutlinedTextFieldDefaults.DecorationBox] and its outlined
 * container, every state in the colors [colors] says for the one the field is in, with the
 * board's 52dp height and padding.
 */
@Suppress("LongParameterList")
@Composable
internal fun FieldDecoration(
    value: String,
    colors: FieldColors,
    multiline: Boolean,
    enabled: Boolean,
    isError: Boolean,
    visualTransformation: VisualTransformation,
    interactionSource: MutableInteractionSource,
    placeholder: String?,
    leading: (@Composable () -> Unit)?,
    trailing: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    inner: @Composable () -> Unit,
) {
    val material = materialFieldColors(colors)
    val shape = RoundedCornerShape(MobileFieldDefaults.Radius)
    val vertical = if (multiline) MobileFieldDefaults.StartPadding else MobileFieldDefaults.VerticalPadding
    val minHeight = if (multiline) MobileFieldDefaults.MultilineMinHeight else MobileFieldDefaults.Height
    // Passes the field's width down, so a caller's fillMaxWidth reaches Material's box.
    Box(modifier.heightIn(min = minHeight), propagateMinConstraints = true) {
        OutlinedTextFieldDefaults.DecorationBox(
            value = value,
            innerTextField = inner,
            enabled = enabled,
            singleLine = !multiline,
            visualTransformation = visualTransformation,
            interactionSource = interactionSource,
            isError = isError,
            placeholder = placeholder?.let { { Text(it, style = AppTheme.typography.bodyLarge, maxLines = 1) } },
            leadingIcon = leading,
            trailingIcon = trailing,
            colors = material,
            contentPadding = PaddingValues(
                start = MobileFieldDefaults.StartPadding,
                end = MobileFieldDefaults.StartPadding,
                top = vertical,
                bottom = vertical,
            ),
            container = {
                OutlinedTextFieldDefaults.Container(
                    enabled = enabled,
                    isError = isError,
                    interactionSource = interactionSource,
                    colors = material,
                    shape = shape,
                    focusedBorderThickness = colors.borderWidth,
                    unfocusedBorderThickness = colors.borderWidth,
                )
            },
        )
    }
}

/** [colors] for every Material state: the field already worked out which one it is in. */
@Composable
private fun materialFieldColors(colors: FieldColors): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = colors.value,
    unfocusedTextColor = colors.value,
    disabledTextColor = colors.value,
    errorTextColor = colors.value,
    focusedContainerColor = colors.fill,
    unfocusedContainerColor = colors.fill,
    disabledContainerColor = colors.fill,
    errorContainerColor = colors.fill,
    cursorColor = AppTheme.colors.accent,
    errorCursorColor = AppTheme.colors.accent,
    focusedBorderColor = colors.border,
    unfocusedBorderColor = colors.border,
    disabledBorderColor = colors.border,
    errorBorderColor = colors.border,
    focusedLeadingIconColor = colors.icon,
    unfocusedLeadingIconColor = colors.icon,
    disabledLeadingIconColor = colors.icon,
    errorLeadingIconColor = colors.icon,
    focusedTrailingIconColor = colors.icon,
    unfocusedTrailingIconColor = colors.icon,
    disabledTrailingIconColor = colors.icon,
    errorTrailingIconColor = colors.icon,
    focusedPlaceholderColor = colors.placeholder,
    unfocusedPlaceholderColor = colors.placeholder,
    disabledPlaceholderColor = colors.placeholder,
    errorPlaceholderColor = colors.placeholder,
)

/** The line under a field: an error, else a warning, else the helper. */
@Composable
internal fun FieldMessage(colors: FieldColors, helper: String?, error: String?, warning: String?) {
    when {
        error != null -> InlineMessage(error, MessageIntent.Error)
        warning != null -> InlineMessage(warning, MessageIntent.Warning)
        helper != null -> Text(helper, color = colors.message, style = AppTheme.typography.caption)
    }
}

/** A 20dp leading icon; its color is the field's. */
@Composable
internal fun FieldLeadingIcon(icon: ImageVector) {
    Icon(icon, null, Modifier.size(MobileFieldDefaults.IconSize))
}
