package com.church.presenter.churchpresentermobile.composables.screenshot

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.church.presenter.churchpresentermobile.composables.live.LiveBar
import com.church.presenter.churchpresentermobile.composables.live.LiveChip
import com.church.presenter.churchpresentermobile.composables.model.LiveBarLabels
import com.church.presenter.churchpresentermobile.composables.model.LiveState
import kotlin.test.Test

/** What the screen is showing: the chip and the bar. */
class LiveScreenshotTest {

    @Test
    fun liveChips() {
        stateSheets("live-chip", LiveState.entries, disabled = false) { state, source, _ ->
            LiveChip(state, state.name, {}, position = "3/8", interactionSource = source)
        }
    }

    @Test
    fun liveBars() {
        val labels = LiveBarLabels("Previous slide", "Next slide", "Blank the screen")
        screenshot("live-bar__variants", width = PHONE) {
            Sheet {
                LiveBar("Amazing Grace", labels, {}, {}, {}, position = "3/8")
                LiveBar("Amazing Grace", labels, {}, {}, {}, position = "1/8", hasPrevious = false, floating = false)
                LiveBar(
                    "John 3:16–21, a passage with a title long enough to be cut short",
                    labels,
                    {},
                    {},
                    {},
                    position = "8/8",
                    hasNext = false,
                    thumbnail = { Box(Modifier.fillMaxSize().background(Color(0xFF1D4ED8))) },
                )
            }
        }
    }
}
