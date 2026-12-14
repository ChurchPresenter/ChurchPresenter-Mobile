package com.church.presenter.churchpresentermobile.composables.chip

import com.church.presenter.churchpresentermobile.composables.model.ChipColor
import com.church.presenter.churchpresentermobile.composables.model.TagIntent
import com.church.presenter.churchpresentermobile.ui.theme.appColorsFor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class ChipColorsTest {

    private val light = appColorsFor(isDark = false)
    private val dark = appColorsFor(isDark = true)

    @Test
    fun everyKindHasItsOwnInkAndTintAndNeutralHasNone() {
        assertNull(light.kind(ChipColor.Neutral))
        val kinds = ChipColor.entries.drop(1).map { requireNotNull(light.kind(it)) }
        assertEquals(kinds.size, kinds.toSet().size, "two kinds share a color")
        assertEquals(light.kindSong to light.kindSongContainer, light.kind(ChipColor.Song))
        assertEquals(dark.kindAnnouncement to dark.kindAnnouncementContainer, dark.kind(ChipColor.Announcement))
        assertEquals(light.kindLowerThird to light.kindLowerThirdContainer, light.kind(ChipColor.LowerThird))
    }

    @Test
    fun aChipIsACardWhenOffAndThePrimaryContainerWhenOn() {
        val off = light.chipRest(selected = false, color = ChipColor.Neutral)
        assertEquals(light.surface, off.container)
        assertEquals(light.secondary, off.content)
        assertEquals(light.controlOutline, off.edge)
        val on = light.chipRest(selected = true, color = ChipColor.Neutral)
        assertEquals(light.accentTint, on.container)
        assertEquals(light.accent, on.content)
        assertEquals(light.accent, on.edge)
        assertEquals(light.text, on.layer)
    }

    @Test
    fun aKindChipKeepsItsColorsWhetherOrNotItIsOn() {
        val off = dark.chipRest(selected = false, color = ChipColor.Bible)
        assertEquals(dark.kindBibleContainer, off.container)
        assertEquals(dark.kindBible, off.content)
        assertEquals(dark.kindBible, off.edge)
        assertEquals(off, dark.chipRest(selected = true, color = ChipColor.Bible))
    }

    @Test
    fun eachTagIntentHasTheBoardsInkAndFill() {
        assertEquals(light.secondary to light.inputBg, light.tagColors(TagIntent.Neutral, null))
        assertEquals(light.accent to light.accentTint, light.tagColors(TagIntent.Success, null))
        assertEquals(light.warning to light.warningContainer, light.tagColors(TagIntent.Warning, null))
        assertEquals(dark.onDangerContainer to dark.dangerContainer, dark.tagColors(TagIntent.Danger, null))
    }

    @Test
    fun aTagsKindColorWinsOverItsIntentButNeutralDoesNot() {
        assertEquals(light.kind(ChipColor.Media), light.tagColors(TagIntent.Danger, ChipColor.Media))
        assertEquals(light.tagColors(TagIntent.Warning, null), light.tagColors(TagIntent.Warning, ChipColor.Neutral))
        assertNotEquals(light.tagColors(TagIntent.Success, null), light.tagColors(TagIntent.Danger, null))
    }
}
