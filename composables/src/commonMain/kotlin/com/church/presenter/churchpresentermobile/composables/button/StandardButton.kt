package com.church.presenter.churchpresentermobile.composables.button

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.style.TextOverflow
import com.church.presenter.churchpresentermobile.composables.defaults.MobileButtonDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.ControlFrame
import com.church.presenter.churchpresentermobile.composables.foundation.ControlLook
import com.church.presenter.churchpresentermobile.composables.foundation.Spinner
import com.church.presenter.churchpresentermobile.composables.foundation.TintedIcon
import com.church.presenter.churchpresentermobile.composables.foundation.buttonRest
import com.church.presenter.churchpresentermobile.composables.foundation.rememberSpinnerVisible
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * A button with a text label and an optional leading icon, from the Standard button board.
 *
 * 48dp tall, at least 88dp wide; one [ButtonHierarchy.Primary] per area.
 *
 * @param text the label: sentence case, one line.
 * @param onClick called when the button is pressed.
 * @param modifier applied to the outermost layout.
 * @param interactionSource drives the hover, pressed and focus looks; pass one to watch or freeze them.
 * @param hierarchy how much the button stands out.
 * @param intent what the button does, which picks its colors.
 * @param icon an optional 20dp icon before the label.
 * @param enabled whether the button can be pressed.
 * @param loading stops presses at once, and after 300ms shows a spinner in place of the icon
 *   (or over the label, keeping the width); the spinner then stays at least 500ms.
 * @param loadingDescription what a screen reader says while [loading], such as "Saving…".
 * @param fullWidth fills the width it is given: in sheets, phone dialogs and empty states.
 */
@Composable
fun StandardButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    hierarchy: ButtonHierarchy = ButtonHierarchy.Primary,
    intent: ButtonIntent = ButtonIntent.Default,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    loadingDescription: String? = null,
    fullWidth: Boolean = false,
) {
    val tertiary = hierarchy == ButtonHierarchy.Tertiary
    val spinning by rememberSpinnerVisible(loading)
    val padding = if (tertiary) {
        MobileButtonDefaults.TertiaryHorizontalPadding
    } else {
        MobileButtonDefaults.HorizontalPadding
    }
    ControlFrame(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
            .defaultMinSize(minWidth = MobileButtonDefaults.MinWidth)
            .height(MobileButtonDefaults.Height),
        look = ControlLook(
            rest = AppTheme.colors.buttonRest(hierarchy, intent),
            radius = MobileButtonDefaults.Radius,
            seeThrough = tertiary,
        ),
        enabled = enabled,
        loading = loading,
    ) { content ->
        Box(contentAlignment = Alignment.Center) {
            Row(
                modifier = Modifier
                    .padding(horizontal = padding)
                    .alpha(if (spinning && icon == null) 0f else 1f),
                horizontalArrangement = Arrangement.spacedBy(MobileButtonDefaults.IconGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (icon != null) {
                    if (spinning) {
                        Spinner(content, MobileButtonDefaults.SpinnerSize, loadingDescription)
                    } else {
                        TintedIcon(rememberVectorPainter(icon), content, Modifier.size(MobileButtonDefaults.IconSize))
                    }
                }
                BasicText(
                    text = text,
                    style = AppTheme.typography.labelLarge.copy(color = content),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (spinning && icon == null) Spinner(content, MobileButtonDefaults.SpinnerSize, loadingDescription)
        }
    }
}
