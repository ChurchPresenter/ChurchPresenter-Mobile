package com.church.presenter.churchpresentermobile.composables.field

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_visibility_off_outlined
import com.church.presenter.churchpresentermobile.icons.ic_visibility_outlined
import org.jetbrains.compose.resources.vectorResource

/**
 * The Text field board's password variant: dots, and an eye button that shows the value in
 * monospace, so similar characters can be told apart.
 *
 * @param value the password.
 * @param onValueChange called with the new text as it is typed.
 * @param label the name above the field.
 * @param showContentDescription what a screen reader says for the eye while hidden: "Show password".
 * @param hideContentDescription and while shown: "Hide password".
 * @param modifier applied to the whole column.
 * @param helper a hint under the field.
 * @param error a problem with the value.
 * @param enabled whether the field takes input.
 * @param interactionSource drives the hover and focus looks.
 */
@Composable
fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    showContentDescription: String,
    hideContentDescription: String,
    modifier: Modifier = Modifier,
    helper: String? = null,
    error: String? = null,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    var shown by rememberSaveable { mutableStateOf(false) }
    val eye = vectorResource(
        if (shown) IconsRes.drawable.ic_visibility_off_outlined else IconsRes.drawable.ic_visibility_outlined,
    )
    FieldLayout(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = label,
        placeholder = null,
        leading = null,
        trailing = {
            FieldIconButton(
                icon = eye,
                contentDescription = if (shown) hideContentDescription else showContentDescription,
                onClick = { shown = !shown },
                enabled = enabled,
            )
        },
        helper = helper,
        error = error,
        warning = null,
        readOnly = false,
        enabled = enabled,
        multiline = false,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        visualTransformation = if (shown) VisualTransformation.None else PasswordVisualTransformation(),
        interactionSource = interactionSource,
        valueFont = FontFamily.Monospace.takeIf { shown },
    )
}
