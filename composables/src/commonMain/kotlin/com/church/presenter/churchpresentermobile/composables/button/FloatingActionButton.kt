package com.church.presenter.churchpresentermobile.composables.button

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.defaults.MobileFabDefaults
import com.church.presenter.churchpresentermobile.composables.feedback.Badge
import com.church.presenter.churchpresentermobile.composables.foundation.Spinner
import com.church.presenter.churchpresentermobile.composables.foundation.WithRipple
import com.church.presenter.churchpresentermobile.composables.foundation.disabledLook
import com.church.presenter.churchpresentermobile.composables.foundation.floatingRest
import com.church.presenter.churchpresentermobile.composables.foundation.rememberFocusRing
import com.church.presenter.churchpresentermobile.composables.foundation.rememberSpinnerVisible
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * A 56dp floating button, from the Icon and floating buttons board: a square with the icon, or,
 * given [text], an extended one that widens to the icon and the word.
 *
 * Floats at level 2; hovered rises to 3, pressed drops to 1, disabled is flat. Stacked
 * floating buttons sit 12dp apart, 16dp from the screen edge, above the tab bar.
 *
 * @param icon the icon, drawn at 24dp.
 * @param contentDescription what the button does, for a screen reader.
 * @param onClick called when the button is pressed.
 * @param modifier applied to the button.
 * @param interactionSource drives the hover, pressed and focus looks.
 * @param intent [ButtonIntent.Success] sends to the screen, [ButtonIntent.Warning] adds to the
 *   schedule, [ButtonIntent.Critical] clears or pauses, [ButtonIntent.Neutral] selects.
 * @param enabled whether the button can be pressed.
 * @param badge a count over the top-right corner; 0 shows none.
 * @param loading the request this button sent is still waiting: it stops taking presses at
 *   once, keeps its colors, and shows the spinner in place of the icon (States board timing).
 * @param loadingDescription what the spinner means, for a screen reader.
 * @param circular a circle instead of the rounded square: the player's play and pause, where
 *   the button sits among round transport controls. With [text] the ends are fully rounded.
 * @param text the word beside the icon, such as "Add"; null keeps the square. A screen reader
 *   still reads [contentDescription].
 */
@Composable
fun FloatingActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    intent: ButtonIntent = ButtonIntent.Success,
    enabled: Boolean = true,
    badge: Int = 0,
    loading: Boolean = false,
    loadingDescription: String? = null,
    text: String? = null,
    circular: Boolean = false,
) {
    val elevation = AppTheme.elevation
    // Half the height rounds the ends fully: a circle when square.
    val radius = if (circular) MobileFabDefaults.Size / 2 else MobileFabDefaults.Radius
    val rest = AppTheme.colors.floatingRest(intent)
    val active = enabled && !loading
    // Loading keeps the button's own colors; only disabled greys it out.
    val look = if (enabled) rest else AppTheme.colors.disabledLook(rest, seeThrough = false)
    val spinning by rememberSpinnerVisible(loading)
    val shadow = if (enabled) {
        FloatingActionButtonDefaults.elevation(elevation.level2, elevation.level1, elevation.level2, elevation.level3)
    } else {
        FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp)
    }
    // One node is the button, for a screen reader and a test tag alike: the caller's modifier
    // lands on the outer box (where a parent's align or padding must act), so the outer box
    // carries the label, the press, the state and the badge, and Material's button inside
    // adds none of its own.
    BadgedBox(
        badge = { Badge(badge) },
        modifier = modifier.semantics(mergeDescendants = true) {
            this.contentDescription = contentDescription
            role = Role.Button
            onClick {
                if (active) onClick()
                active
            }
            if (!active) disabled()
            if (spinning && loadingDescription != null) stateDescription = loadingDescription
        },
    ) {
        WithRipple(rest.layer, ripple = active) {
            // Material's FAB has no `enabled`: a disabled or loading one keeps its press to itself.
            FloatingActionButton(
                onClick = { if (active) onClick() },
                modifier = Modifier
                    .then(rememberFocusRing(interactionSource, active, radius))
                    .then(
                        if (text == null) {
                            Modifier.size(MobileFabDefaults.Size)
                        } else {
                            Modifier.height(MobileFabDefaults.Size).defaultMinSize(minWidth = MobileFabDefaults.Size)
                        },
                    )
                    .clearAndSetSemantics {}
                    .then(
                        look.edge?.let { Modifier.border(1.dp, it, RoundedCornerShape(radius)) }
                            ?: Modifier,
                    ),
                shape = RoundedCornerShape(radius),
                containerColor = look.container,
                contentColor = look.content,
                elevation = shadow,
                interactionSource = interactionSource,
            ) {
                // Labelled on the outer box: the icon, the spinner and the word only draw.
                if (text == null) {
                    FabIcon(icon, spinning, look.content)
                } else {
                    Row(
                        modifier = Modifier.padding(horizontal = AppTheme.spacing.spacing16),
                        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FabIcon(icon, spinning, look.content)
                        Text(text, style = AppTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            }
        }
    }
}

/** The button's icon, with the spinner over it while [spinning]; the icon keeps its room meanwhile. */
@Composable
private fun FabIcon(icon: ImageVector, spinning: Boolean, color: Color) {
    Box(contentAlignment = Alignment.Center) {
        Icon(icon, null, Modifier.size(MobileFabDefaults.IconSize).alpha(if (spinning) 0f else 1f))
        if (spinning) Spinner(color, MobileFabDefaults.IconSize, null)
    }
}
