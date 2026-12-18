package com.church.presenter.churchpresentermobile.composables.selection

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.church.presenter.churchpresentermobile.composables.defaults.MobileSwitchDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.WithRipple
import com.church.presenter.churchpresentermobile.composables.foundation.rememberFocusRing
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_check
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import org.jetbrains.compose.resources.vectorResource

/**
 * An instant on/off setting, from the Switch board: Material3's
 * [androidx.compose.material3.Switch], restyled. A 52×32dp track in a 48dp-tall touch area. In a
 * settings list, use [ToggleRow] so the whole row is the target.
 *
 * @param checked whether it is on.
 * @param onCheckedChange called with the new value.
 * @param modifier applied to the touch area.
 * @param interactionSource drives the ripple and the focus ring.
 * @param enabled whether it can be switched.
 */
@Composable
fun Switch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    enabled: Boolean = true,
) {
    WithRipple(AppTheme.colors.text) {
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = modifier.then(
                rememberFocusRing(
                    interactionSource,
                    enabled,
                    null,
                    height = MobileSwitchDefaults.TrackHeight,
                ),
            ),
            thumbContent = if (checked) {
                { Icon(vectorResource(IconsRes.drawable.ic_check), null, Modifier.size(MobileSwitchDefaults.Check)) }
            } else {
                null
            },
            enabled = enabled,
            colors = boardSwitchColors(),
            interactionSource = interactionSource,
        )
    }
}

/** The Switch board's four looks, from [switchColors], as Material3's colors. */
@Composable
private fun boardSwitchColors(): SwitchColors {
    val colors = AppTheme.colors
    val on = colors.switchColors(checked = true, enabled = true)
    val off = colors.switchColors(checked = false, enabled = true)
    val onDisabled = colors.switchColors(checked = true, enabled = false)
    val offDisabled = colors.switchColors(checked = false, enabled = false)
    return SwitchColors(
        checkedThumbColor = on.knob,
        checkedTrackColor = on.track,
        checkedBorderColor = on.edge ?: on.track,
        checkedIconColor = colors.accent,
        uncheckedThumbColor = off.knob,
        uncheckedTrackColor = off.track,
        uncheckedBorderColor = off.edge ?: off.track,
        uncheckedIconColor = off.track,
        disabledCheckedThumbColor = onDisabled.knob,
        disabledCheckedTrackColor = onDisabled.track,
        disabledCheckedBorderColor = onDisabled.edge ?: onDisabled.track,
        disabledCheckedIconColor = onDisabled.track,
        disabledUncheckedThumbColor = offDisabled.knob,
        disabledUncheckedTrackColor = offDisabled.track,
        disabledUncheckedBorderColor = offDisabled.edge ?: offDisabled.track,
        disabledUncheckedIconColor = offDisabled.track,
    )
}
