@file:OptIn(ExperimentalTestApi::class)

package com.church.presenter.churchpresentermobile.composables

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.button.SegmentedButton
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.model.NavigationItem
import com.church.presenter.churchpresentermobile.composables.model.SegmentedOption
import com.church.presenter.churchpresentermobile.composables.navigation.NavigationBar
import com.church.presenter.churchpresentermobile.composables.navigation.NavigationRail
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_music_note
import org.jetbrains.compose.resources.vectorResource
import kotlin.test.Test

/**
 * Focus that arrives without a press is keyboard focus, which draws the ring: around a
 * button, a tab's pill (a pill radius), and inside a segment or rail row.
 */
class FocusTest {

    @Test
    fun everyControlTakesKeyboardFocus() = runComposeUiTest {
        themed {
            val icon = vectorResource(IconsRes.drawable.ic_music_note)
            Column {
                StandardButton("Save", {})
                IconButton(icon, "Gear", {})
                SegmentedButton(listOf(SegmentedOption("One"), SegmentedOption("Two")), 0, {})
                NavigationBar(listOf(NavigationItem("songs", "Songs tab", icon)), "songs", {})
                NavigationRail(listOf(NavigationItem("songs", "Songs row", icon)), "songs", {})
            }
        }
        listOf(
            onNodeWithText("Save"),
            onNodeWithContentDescription("Gear"),
            onNodeWithText("Two"),
            onNodeWithText("Songs tab"),
            onNodeWithText("Songs row"),
        ).forEach { node ->
            node.requestFocus()
            waitForIdle()
            node.assertIsFocused()
        }
    }
}
