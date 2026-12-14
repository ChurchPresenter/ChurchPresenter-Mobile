package com.church.presenter.churchpresentermobile.composables.foundation

import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.defaults.SpinnerDefaults

/**
 * The spinner every component shows: Material3's indeterminate [CircularProgressIndicator],
 * [diameter] across with a [stroke]-wide round-capped arc in [color], on [track].
 * [description] is what a screen reader says, when the wait needs naming.
 */
@Composable
internal fun Spinner(
    color: Color,
    diameter: Dp,
    description: String?,
    stroke: Dp = SpinnerDefaults.Stroke,
    track: Color = Color.Transparent,
) {
    CircularProgressIndicator(
        modifier = Modifier
            .size(diameter)
            .then(description?.let { text -> Modifier.semantics { contentDescription = text } } ?: Modifier),
        color = color,
        strokeWidth = stroke,
        trackColor = track,
        strokeCap = StrokeCap.Round,
        gapSize = 0.dp,
    )
}
