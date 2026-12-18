package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.model.ColorPickerLabels
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.color_blue
import com.church.presenter.churchpresentermobile.strings.color_green
import com.church.presenter.churchpresentermobile.strings.color_picker_hex
import com.church.presenter.churchpresentermobile.strings.color_picker_invalid_hex
import com.church.presenter.churchpresentermobile.strings.color_red
import com.church.presenter.churchpresentermobile.strings.qa_admin_cancel
import com.church.presenter.churchpresentermobile.strings.settings_save
import com.church.presenter.churchpresentermobile.ui.HEX_RADIX
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/**
 * The words on the shared
 * [ColorPickerDialog][com.church.presenter.churchpresentermobile.composables.dialog.ColorPickerDialog],
 * which every color picker in the app opens.
 */
@Composable
internal fun colorPickerLabels(title: String): ColorPickerLabels = ColorPickerLabels(
    title = title,
    red = stringResource(Res.string.color_red),
    green = stringResource(Res.string.color_green),
    blue = stringResource(Res.string.color_blue),
    hex = stringResource(Res.string.color_picker_hex),
    invalidHex = stringResource(Res.string.color_picker_invalid_hex),
    save = stringResource(Res.string.settings_save),
    cancel = stringResource(Res.string.qa_admin_cancel),
)

/** A picked color as the `#RRGGBB` that settings and slides store. */
internal fun Color.toRgbHex(): String =
    rgbToHex((red * MAX_CHANNEL).roundToInt(), (green * MAX_CHANNEL).roundToInt(), (blue * MAX_CHANNEL).roundToInt())

/** A swatch that opens the picker — the whole point being that it is tappable. */
@Composable
internal fun ColorSwatch(color: Color?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    Box(
        modifier
            .size(26.dp)
            .clip(AppTheme.shapes.radius08)
            .background(color ?: Color.Transparent)
            .border(1.dp, colors.borderSubtle, AppTheme.shapes.radius08)
            .clickable(onClick = onClick),
    )
}

internal fun rgbToHex(red: Int, green: Int, blue: Int): String =
    "#" + listOf(red, green, blue).joinToString("") { channel ->
        channel.coerceIn(0, MAX_CHANNEL.toInt()).toString(HEX_RADIX).uppercase().padStart(2, '0')
    }

private const val MAX_CHANNEL = 255f

/**
 * Names the open color picker for UI tests, set on the shared dialog by each caller. Its
 * labels come from compose-resources, which render empty in the wasmJs test runtime.
 */
internal const val COLOR_PICKER = "standaloneColor:picker"
