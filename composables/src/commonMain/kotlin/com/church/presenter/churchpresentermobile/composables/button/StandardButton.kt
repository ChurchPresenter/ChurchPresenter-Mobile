package com.church.presenter.churchpresentermobile.composables.button

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.defaults.MobileButtonDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.Spinner
import com.church.presenter.churchpresentermobile.composables.foundation.WithRipple
import com.church.presenter.churchpresentermobile.composables.foundation.buttonRest
import com.church.presenter.churchpresentermobile.composables.foundation.inactiveLook
import com.church.presenter.churchpresentermobile.composables.foundation.rememberFocusRing
import com.church.presenter.churchpresentermobile.composables.foundation.rememberSpinnerVisible
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * A text button from the Standard button board: Material3's [Button] (Primary),
 * [OutlinedButton] (Secondary) or [TextButton] (Tertiary), restyled to the board.
 *
 * 48dp tall, 12dp corners, at least 88dp wide. Hover and press are Material's ripple in
 * the content color; disabled is solid and the same for every intent; loading keeps the
 * colors, stops presses, and after 300ms shows a spinner in place of the icon, or of the
 * label when there is no icon.
 *
 * @param text the label.
 * @param onClick called when the button is pressed.
 * @param modifier applied to the button.
 * @param interactionSource drives the ripple and the focus ring.
 * @param hierarchy Primary (filled), Secondary (outlined card) or Tertiary (text only).
 * @param intent Default, Neutral or Critical; Success and Warning are kept for later use.
 * @param icon an optional 20dp icon before the label.
 * @param enabled false greys the button out and stops presses.
 * @param loading true stops presses and shows the spinner.
 * @param loadingDescription what the spinner means, for a screen reader.
 * @param fullWidth fill the width, for a form's main action.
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
    val rest = AppTheme.colors.buttonRest(hierarchy, intent)
    val inactive = AppTheme.colors.inactiveLook(rest, seeThrough = tertiary, loading = loading)
    val colors = ButtonColors(rest.container, rest.content, inactive.container, inactive.content)
    val active = enabled && !loading
    val edge = (if (active) rest.edge else inactive.edge)?.let { BorderStroke(1.dp, it) }
    val shape = RoundedCornerShape(MobileButtonDefaults.Radius)
    val padding = PaddingValues(
        horizontal = if (tertiary) {
            MobileButtonDefaults.TertiaryHorizontalPadding
        } else {
            MobileButtonDefaults.HorizontalPadding
        },
    )
    val frame = modifier
        .then(rememberFocusRing(interactionSource, enabled, MobileButtonDefaults.Radius))
        .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
        .defaultMinSize(minWidth = MobileButtonDefaults.MinWidth)
        .height(MobileButtonDefaults.Height)
    val label: @Composable RowScope.() -> Unit = {
        ButtonLabel(text, icon, loading, loadingDescription, if (active || loading) rest.content else inactive.content)
    }
    WithRipple(rest.layer) {
        when (hierarchy) {
            ButtonHierarchy.Primary ->
                Button(onClick, frame, active, shape, colors, null, edge, padding, interactionSource, label)
            ButtonHierarchy.Secondary ->
                OutlinedButton(onClick, frame, active, shape, colors, null, edge, padding, interactionSource, label)
            ButtonHierarchy.Tertiary ->
                TextButton(onClick, frame, active, shape, colors, null, edge, padding, interactionSource, label)
        }
    }
}

/** The icon and label, with the spinner over or in place of them while loading. */
@Composable
private fun ButtonLabel(
    text: String,
    icon: ImageVector?,
    loading: Boolean,
    loadingDescription: String?,
    content: Color,
) {
    val spinning by rememberSpinnerVisible(loading)
    Box(contentAlignment = Alignment.Center) {
        Row(
            modifier = Modifier.alpha(if (spinning && icon == null) 0f else 1f),
            horizontalArrangement = Arrangement.spacedBy(MobileButtonDefaults.IconGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                if (spinning) {
                    Spinner(content, MobileButtonDefaults.SpinnerSize, loadingDescription)
                } else {
                    Icon(icon, null, Modifier.size(MobileButtonDefaults.IconSize), tint = content)
                }
            }
            Text(
                text = text,
                color = content,
                style = AppTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (spinning && icon == null) Spinner(content, MobileButtonDefaults.SpinnerSize, loadingDescription)
    }
}
