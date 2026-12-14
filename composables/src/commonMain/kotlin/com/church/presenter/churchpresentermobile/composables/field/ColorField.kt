package com.church.presenter.churchpresentermobile.composables.field

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.defaults.MobileFieldDefaults
import com.church.presenter.churchpresentermobile.composables.dialog.ColorPickerDialog
import com.church.presenter.churchpresentermobile.composables.dialog.parseHex
import com.church.presenter.churchpresentermobile.composables.dialog.toHex
import com.church.presenter.churchpresentermobile.composables.model.ColorPickerLabels
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * The Field variants board's color field: a 24dp swatch and the hex value. Tapping the
 * swatch opens the [ColorPickerDialog]; the hex can also be typed, and a bad one shows
 * [ColorPickerLabels.invalidHex] under the field.
 *
 * @param color the color, or null for none: the swatch is then the page color with a border.
 * @param onColorChange called with the color picked, or typed once the hex is valid.
 * @param label the name above the field.
 * @param labels the picker's words.
 * @param modifier applied to the field.
 * @param presets the picker's one-tap choices.
 * @param enabled whether the field takes input.
 * @param interactionSource drives the hover and focus looks.
 */
@Composable
fun ColorField(
    color: Color?,
    onColorChange: (Color) -> Unit,
    label: String,
    labels: ColorPickerLabels,
    modifier: Modifier = Modifier,
    presets: List<Color> = emptyList(),
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    var picking by remember { mutableStateOf(false) }
    var typed by remember(color) { mutableStateOf(color?.toHex().orEmpty()) }
    val invalid = typed.isNotEmpty() && parseHex(typed) == null
    FieldLayout(
        value = typed,
        onValueChange = { text ->
            typed = text
            parseHex(text)?.let(onColorChange)
        },
        modifier = modifier,
        label = label,
        placeholder = null,
        leading = {
            Box(
                Modifier
                    .size(MobileFieldDefaults.TrailingButtonSize)
                    .semantics { contentDescription = labels.title }
                    .clickable(enabled = enabled, role = Role.Button) { picking = true },
                contentAlignment = Alignment.Center,
            ) { Swatch(color) }
        },
        trailing = null,
        helper = null,
        error = if (invalid) labels.invalidHex else null,
        warning = null,
        readOnly = false,
        enabled = enabled,
        multiline = false,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Characters,
            autoCorrectEnabled = false,
        ),
        visualTransformation = VisualTransformation.None,
        interactionSource = interactionSource,
    )
    if (picking) {
        ColorPickerDialog(
            initial = color ?: AppTheme.colors.background,
            onSave = {
                picking = false
                typed = it.toHex()
                onColorChange(it)
            },
            onCancel = { picking = false },
            labels = labels,
            presets = presets,
        )
    }
}

@Composable
private fun Swatch(color: Color?) {
    val shape = RoundedCornerShape(MobileFieldDefaults.SwatchRadius)
    Box(
        Modifier
            .size(MobileFieldDefaults.SwatchSize)
            .background(color ?: AppTheme.colors.background, shape)
            .border(1.dp, AppTheme.colors.borderStrong, shape),
    )
}
