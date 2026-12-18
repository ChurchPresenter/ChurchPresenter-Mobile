@file:OptIn(ExperimentalTestApi::class)

package com.church.presenter.churchpresentermobile.composables

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.composables.chip.ActionChip
import com.church.presenter.churchpresentermobile.composables.chip.FilterChip
import com.church.presenter.churchpresentermobile.composables.chip.InputChip
import com.church.presenter.churchpresentermobile.composables.chip.NumberPill
import com.church.presenter.churchpresentermobile.composables.chip.Tag
import com.church.presenter.churchpresentermobile.composables.model.ChipColor
import com.church.presenter.churchpresentermobile.composables.model.TagIntent
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_music_note
import org.jetbrains.compose.resources.vectorResource
import kotlin.test.Test
import kotlin.test.assertEquals

class ChipsTest {

    @Test
    fun aFilterChipTogglesAndSaysWhetherItIsOn() = runComposeUiTest {
        var hymns by mutableStateOf(false)
        themed {
            Row {
                FilterChip("Hymns", hymns, { hymns = it }, icon = vectorResource(IconsRes.drawable.ic_music_note))
                FilterChip("Songs", true, {}, color = ChipColor.Song)
                FilterChip("Locked", false, {}, enabled = false)
            }
        }
        onNodeWithText("Hymns").assertIsNotSelected().performClick()
        assertEquals(true, hymns)
        onNodeWithText("Hymns").assertIsSelected().performClick()
        assertEquals(false, hymns)
        onNodeWithText("Songs").assertIsSelected()
        onNodeWithText("Locked").assertIsNotEnabled()
        onNodeWithText("Hymns").performMouseInput { enter(center) }
        waitForIdle()
    }

    @Test
    fun anActionChipDoesItsOneThing() = runComposeUiTest {
        var inserted = 0
        themed(dark = true) { ActionChip("John 3:16", { inserted++ }, color = ChipColor.Bible) }
        onNodeWithText("John 3:16").performClick()
        assertEquals(1, inserted)
    }

    @Test
    fun aChipThatOpensAMenuStillTaps() = runComposeUiTest {
        var opened = 0
        var toggled = 0
        themed {
            Column {
                ActionChip("KJV", { opened++ }, dropdown = true)
                FilterChip("Year", selected = true, onSelectedChange = { toggled++ }, dropdown = true)
            }
        }
        onNodeWithText("KJV").performClick()
        onNodeWithText("Year").performClick()
        assertEquals(1, opened)
        assertEquals(1, toggled)
    }

    @Test
    fun anInputChipsCrossRemovesItAndTheChipCanStillBeTapped() = runComposeUiTest {
        var removed = 0
        var opened = 0
        themed {
            Row {
                InputChip("Hymns", { removed++ }, "Remove Hymns", onClick = { opened++ })
                InputChip("Psalms", { removed += 10 }, "Remove Psalms")
            }
        }
        onNodeWithContentDescription("Remove Hymns").performClick()
        assertEquals(1, removed)
        onNodeWithText("Hymns").performClick()
        assertEquals(1, opened)
        onNodeWithContentDescription("Remove Psalms").performClick()
        assertEquals(11, removed)
    }

    @Test
    fun tagsAreCapitalsUnlessAFormatAndCanSpin() = runComposeUiTest {
        themed {
            Row {
                Tag("Synced", intent = TagIntent.Success)
                Tag("Reconnecting", intent = TagIntent.Warning, loading = true)
                Tag("Offline", intent = TagIntent.Danger, icon = vectorResource(IconsRes.drawable.ic_music_note))
                Tag("Song", color = ChipColor.Song)
                Tag("PDF", allCaps = false)
                NumberPill(12)
                NumberPill(3, accent = true)
            }
        }
        onNodeWithText("SYNCED").assertExists()
        onNodeWithText("RECONNECTING").assertExists()
        onNodeWithText("OFFLINE").assertExists()
        onNodeWithText("SONG").assertExists()
        onNodeWithText("PDF").assertExists()
        onNodeWithText("12").assertExists()
        onNodeWithText("3").assertExists()
    }
}
