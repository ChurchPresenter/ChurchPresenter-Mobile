package com.church.presenter.churchpresentermobile.composables.foundation

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.Painter

/**
 * An icon drawn in [tint]. Decorative unless given a [description]: a control's own
 * label already names it, so most callers leave it null.
 */
@Composable
internal fun TintedIcon(icon: Painter, tint: Color, modifier: Modifier, description: String? = null) {
    Image(painter = icon, contentDescription = description, modifier = modifier, colorFilter = ColorFilter.tint(tint))
}
