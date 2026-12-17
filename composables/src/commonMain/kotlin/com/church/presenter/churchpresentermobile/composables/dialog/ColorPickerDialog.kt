package com.church.presenter.churchpresentermobile.composables.dialog

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.defaults.ColorPickerDefaults
import com.church.presenter.churchpresentermobile.composables.defaults.MobileAlertDialogDefaults
import com.church.presenter.churchpresentermobile.composables.field.TextField
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ColorPickerLabels
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

private const val CHANNEL_MAX = 255
private const val HEX_RADIX = 16
private const val RGB_DIGITS = 6
private const val RGB_MASK = 0xFFFFFF

/** "#1A2B3C" for [color], ignoring alpha. */
internal fun Color.toHex(): String =
    "#" + (toArgb() and RGB_MASK).toString(HEX_RADIX).uppercase().padStart(RGB_DIGITS, '0')

/** The opaque color "#1A2B3C" or "1a2b3c" names, or null when it names none. */
internal fun parseHex(text: String): Color? {
    val digits = text.trim().removePrefix("#")
    if (digits.length != RGB_DIGITS) return null
    val rgb = digits.toIntOrNull(HEX_RADIX) ?: return null
    return Color(
        red = (rgb shr 16 and CHANNEL_MAX) / CHANNEL_MAX.toFloat(),
        green = (rgb shr 8 and CHANNEL_MAX) / CHANNEL_MAX.toFloat(),
        blue = (rgb and CHANNEL_MAX) / CHANNEL_MAX.toFloat(),
    )
}

/**
 * Picks a color, from the Dialogs board: a preview, red/green/blue sliders, preset
 * swatches and a validated hex field.
 *
 * @param initial the color it opens on.
 * @param onSave called with the picked color.
 * @param onCancel called on Cancel, a tap outside or the back gesture.
 * @param labels the dialog's words.
 * @param modifier applied to the dialog's card.
 * @param presets one-tap choices, such as the theme's background colors.
 */
@Composable
fun ColorPickerDialog(
    initial: Color,
    onSave: (Color) -> Unit,
    onCancel: () -> Unit,
    labels: ColorPickerLabels,
    modifier: Modifier = Modifier,
    presets: List<Color> = emptyList(),
) {
    DialogCard(onCancel, modifier, maxWidth = MobileAlertDialogDefaults.PickerMaxWidth) {
        ColorPickerContent(initial, onSave, onCancel, labels, presets)
    }
}

/** The dialog's content, without the window. */
@Composable
internal fun ColorPickerContent(
    initial: Color,
    onSave: (Color) -> Unit,
    onCancel: () -> Unit,
    labels: ColorPickerLabels,
    presets: List<Color>,
) {
    var color by remember { mutableStateOf(initial.copy(alpha = 1f)) }
    var hex by remember { mutableStateOf(initial.toHex()) }
    fun pick(next: Color) {
        color = next
        hex = next.toHex()
    }
    val colors = AppTheme.colors
    Row(
        horizontalArrangement = Arrangement.spacedBy(ColorPickerDefaults.PresetGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(ColorPickerDefaults.PreviewSize)
                .background(color, RoundedCornerShape(ColorPickerDefaults.PreviewRadius))
                .border(1.dp, colors.borderStrong, RoundedCornerShape(ColorPickerDefaults.PreviewRadius)),
        )
        Text(
            text = labels.title,
            modifier = Modifier.semantics { heading() },
            style = AppTheme.typography.titleMedium.copy(color = colors.text),
        )
    }
    ChannelSlider(labels.red, color.red, Color.Red) { pick(color.copy(red = it)) }
    ChannelSlider(labels.green, color.green, Color.Green) { pick(color.copy(green = it)) }
    ChannelSlider(labels.blue, color.blue, Color.Blue) { pick(color.copy(blue = it)) }
    if (presets.isNotEmpty()) {
        Row(horizontalArrangement = Arrangement.spacedBy(ColorPickerDefaults.PresetGap)) {
            presets.forEach { preset ->
                val shape = RoundedCornerShape(ColorPickerDefaults.PresetRadius)
                Box(
                    Modifier
                        .size(ColorPickerDefaults.PresetSize)
                        .background(preset, shape)
                        .border(1.dp, colors.borderStrong, shape)
                        .semantics { contentDescription = preset.toHex() }
                        .clickable { pick(preset) },
                )
            }
        }
    }
    val parsed = parseHex(hex)
    TextField(
        value = hex,
        onValueChange = { text ->
            hex = text
            parseHex(text)?.let { color = it }
        },
        label = labels.hex,
        error = labels.invalidHex.takeIf { parsed == null },
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ColorPickerDefaults.PresetGap, Alignment.End),
    ) {
        StandardButton(labels.cancel, onCancel, hierarchy = ButtonHierarchy.Tertiary)
        StandardButton(labels.save, { onSave(color) }, hierarchy = ButtonHierarchy.Tertiary, enabled = parsed != null)
    }
}

/** One channel: its label and value, over a black-to-[channel] track with a white thumb. */
@Composable
private fun ChannelSlider(label: String, value: Float, channel: Color, onChange: (Float) -> Unit) {
    val colors = AppTheme.colors
    Column {
        Row(Modifier.fillMaxWidth()) {
            Text(label, Modifier.weight(1f), style = AppTheme.typography.labelMedium.copy(color = colors.muted))
            Text(
                text = (value * CHANNEL_MAX).toInt().toString(),
                style = AppTheme.typography.labelMedium.copy(color = colors.text),
            )
        }
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(ColorPickerDefaults.SliderTouchHeight)
                .semantics { contentDescription = label }
                .pointerInput(Unit) {
                    detectTapGestures { onChange((it.x / size.width).coerceIn(0f, 1f)) }
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, _ -> onChange((change.position.x / size.width).coerceIn(0f, 1f)) }
                },
        ) {
            val track = ColorPickerDefaults.TrackHeight.toPx()
            val thumb = ColorPickerDefaults.ThumbSize.toPx() / 2
            val y = size.height / 2
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(Color.Black, channel)),
                topLeft = Offset(0f, y - track / 2),
                size = Size(size.width, track),
                cornerRadius = CornerRadius(track / 2),
            )
            val x = (value * size.width).coerceIn(thumb, size.width - thumb)
            drawCircle(Color.White, thumb, Offset(x, y))
            drawCircle(Color.Black.copy(alpha = THUMB_RING_ALPHA), thumb, Offset(x, y), style = Stroke(1.dp.toPx()))
        }
    }
}

private const val THUMB_RING_ALPHA = 0.2f
