package com.church.presenter.churchpresentermobile.screenshot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.ui.OverlineRow
import kotlin.test.Test

/**
 * The shared building blocks in `ui/DesignComponents.kt`.
 *
 * These are the pieces every screen is assembled from, so they are where a
 * design-token change shows up first — and where it is cheapest to look at. Each
 * test captures one component in the states it can actually be in: a field with
 * and without a value, a control with its selection at either end, an error
 * showing and not.
 */
class DesignComponentsScreenshotTest {

    /** Small components are captured with room around them, not flush to the edge. */
    @Composable
    private fun Padded(content: @Composable () -> Unit) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) { content() }
    }



    @Test
    fun overlineRowLabelOnly() = screenshot("overline-row__label-only") {
        Padded { OverlineRow(label = "Songbooks") }
    }

    @Test
    fun overlineRowWithTrailing() = screenshot("overline-row__with-trailing") {
        Padded { OverlineRow(label = "Songbooks", trailing = "3 selected") }
    }
}
