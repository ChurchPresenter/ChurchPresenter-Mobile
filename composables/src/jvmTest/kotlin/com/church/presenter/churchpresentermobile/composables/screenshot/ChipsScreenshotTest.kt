package com.church.presenter.churchpresentermobile.composables.screenshot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import com.church.presenter.churchpresentermobile.composables.chip.ActionChip
import com.church.presenter.churchpresentermobile.composables.chip.FilterChip
import com.church.presenter.churchpresentermobile.composables.chip.InputChip
import com.church.presenter.churchpresentermobile.composables.chip.NumberPill
import com.church.presenter.churchpresentermobile.composables.chip.Tag
import com.church.presenter.churchpresentermobile.composables.model.ChipColor
import com.church.presenter.churchpresentermobile.composables.model.TagIntent
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_add
import com.church.presenter.churchpresentermobile.icons.ic_music_note
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import org.jetbrains.compose.resources.vectorResource
import kotlin.test.Test

/** The chips, tags and counts, each family in each state. */
class ChipsScreenshotTest {

    @Test
    fun filterChips() {
        val variants = listOf(
            false to ChipColor.Neutral,
            true to ChipColor.Neutral,
            true to ChipColor.Song,
            true to ChipColor.Bible,
        )
        stateSheets("filter-chip", variants) { (selected, color), source, enabled ->
            FilterChip(
                "Hymns",
                selected,
                {},
                interactionSource = source,
                icon = vectorResource(IconsRes.drawable.ic_music_note),
                color = color,
                enabled = enabled,
            )
        }
    }

    @Test
    fun actionChips() {
        stateSheets("action-chip", listOf(ChipColor.Neutral, ChipColor.Media)) { color, source, enabled ->
            ActionChip(
                "Add to schedule",
                {},
                interactionSource = source,
                icon = vectorResource(IconsRes.drawable.ic_add),
                color = color,
                enabled = enabled,
            )
        }
    }

    @Test
    fun inputChips() {
        stateSheets("input-chip", listOf(ChipColor.Neutral, ChipColor.Announcement)) { color, source, enabled ->
            InputChip(
                "Hymns",
                {},
                "Remove Hymns",
                interactionSource = source,
                onClick = {},
                color = color,
                enabled = enabled,
            )
        }
    }

    @Test
    fun tagsAndCounts() {
        screenshot("tag__intents", prepare = spinning) {
            Sheet {
                TagIntent.entries.forEach { Tag(it.name, intent = it) }
                Tag("Syncing", loading = true)
                Tag("Mixed case", allCaps = false)
            }
        }
        screenshot("tag__colors") {
            Sheet {
                ChipColor.entries.forEach {
                    Tag(
                        it.name,
                        color = it,
                        icon = vectorResource(IconsRes.drawable.ic_music_note),
                    )
                }
            }
        }
        screenshot("number-pill__rest") {
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08)) {
                NumberPill(3)
                NumberPill(12, accent = true)
                NumberPill(128)
            }
        }
    }
}
