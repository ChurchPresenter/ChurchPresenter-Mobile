package com.church.presenter.churchpresentermobile.composables.field

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.VisualTransformation
import com.church.presenter.churchpresentermobile.composables.defaults.MobileFieldDefaults
import com.church.presenter.churchpresentermobile.composables.feedback.InlineMessage
import com.church.presenter.churchpresentermobile.composables.foundation.EaseOut
import com.church.presenter.churchpresentermobile.composables.foundation.TRANSITION_MILLIS
import com.church.presenter.churchpresentermobile.composables.foundation.TintedIcon
import com.church.presenter.churchpresentermobile.composables.model.FieldState
import com.church.presenter.churchpresentermobile.composables.model.MessageIntent
import com.church.presenter.churchpresentermobile.composables.model.fieldState
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * A text field with its label above and its helper or problem below, from the Text field board.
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
 * @param visualTransformation how the value is drawn: dots for a password.
 * @param interactionSource drives the hover and focus looks.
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
    visualTransformation: VisualTransformation = VisualTransformation.None,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    FieldLayout(
        value, onValueChange, modifier, label, placeholder,
        leading = leadingIcon?.let { icon -> { FieldLeadingIcon(icon) } },
        trailing, helper, error, warning, readOnly, enabled, multiline,
        keyboardOptions, visualTransformation, interactionSource,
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
) {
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
        label?.let { BasicText(it, style = typography.labelMedium.copy(color = colors.label)) }
        FieldBox(
            state = state,
            colors = colors,
            multiline = multiline,
            leading = leading,
            trailing = trailing,
            interactionSource = interactionSource,
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
                enabled = enabled,
                readOnly = readOnly,
                textStyle = typography.bodyLarge.copy(color = colors.value).let { style ->
                    valueFont?.let { style.copy(fontFamily = it) } ?: style
                },
                keyboardOptions = keyboardOptions,
                singleLine = !multiline,
                maxLines = if (multiline) MobileFieldDefaults.MULTILINE_MAX_LINES else 1,
                visualTransformation = visualTransformation,
                interactionSource = interactionSource,
                cursorBrush = SolidColor(AppTheme.colors.accent),
                decorationBox = { inner ->
                    Box {
                        if (value.isEmpty() && placeholder != null) {
                            BasicText(
                                text = placeholder,
                                style = typography.bodyLarge.copy(color = colors.placeholder),
                                maxLines = 1,
                            )
                        }
                        inner()
                    }
                },
            )
        }
        FieldMessage(colors, helper, error, warning)
    }
}

/** The line under a field: an error, else a warning, else the helper. */
@Composable
internal fun FieldMessage(colors: FieldColors, helper: String?, error: String?, warning: String?) {
    when {
        error != null -> InlineMessage(error, MessageIntent.Error)
        warning != null -> InlineMessage(warning, MessageIntent.Warning)
        helper != null -> BasicText(helper, style = AppTheme.typography.caption.copy(color = colors.message))
    }
}

/** A 20dp leading icon in text-muted. */
@Composable
internal fun FieldLeadingIcon(icon: ImageVector) {
    TintedIcon(rememberVectorPainter(icon), AppTheme.colors.muted, Modifier.size(MobileFieldDefaults.IconSize))
}

/** The field's box: fill, border, padding, and the leading and trailing slots around [text]. */
@Composable
internal fun FieldBox(
    state: FieldState,
    colors: FieldColors,
    multiline: Boolean,
    leading: (@Composable () -> Unit)?,
    trailing: (@Composable () -> Unit)?,
    interactionSource: MutableInteractionSource,
    text: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(MobileFieldDefaults.Radius)
    val fill by animateColorAsState(colors.fill, tween(TRANSITION_MILLIS, easing = EaseOut))
    val border by animateColorAsState(colors.border, tween(TRANSITION_MILLIS, easing = EaseOut))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (multiline) MobileFieldDefaults.MultilineMinHeight else MobileFieldDefaults.Height)
            .background(fill, shape)
            .border(colors.borderWidth, border, shape)
            .hoverable(interactionSource, enabled = state != FieldState.Disabled)
            .then(
                if (multiline) {
                    Modifier.padding(MobileFieldDefaults.StartPadding)
                } else {
                    Modifier.padding(start = MobileFieldDefaults.StartPadding, end = MobileFieldDefaults.EndPadding)
                },
            ),
        horizontalArrangement = Arrangement.spacedBy(MobileFieldDefaults.IconGap),
        verticalAlignment = if (multiline) Alignment.Top else Alignment.CenterVertically,
    ) {
        leading?.invoke()
        Box(Modifier.weight(1f)) { text() }
        trailing?.invoke()
    }
}
