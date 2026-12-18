package com.church.presenter.churchpresentermobile.composables.screenshot

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.field.TextField
import com.church.presenter.churchpresentermobile.composables.list.ListRow
import com.church.presenter.churchpresentermobile.composables.model.DividerInset
import com.church.presenter.churchpresentermobile.composables.sheet.BottomSheet
import com.church.presenter.churchpresentermobile.composables.sheet.SheetAction
import com.church.presenter.churchpresentermobile.composables.sheet.SheetColumn
import com.church.presenter.churchpresentermobile.composables.surface.Card
import com.church.presenter.churchpresentermobile.composables.surface.CardBody
import com.church.presenter.churchpresentermobile.composables.surface.CardTitle
import com.church.presenter.churchpresentermobile.composables.surface.HorizontalDivider
import com.church.presenter.churchpresentermobile.composables.surface.SectionGap
import com.church.presenter.churchpresentermobile.composables.surface.VerticalDivider
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_block
import com.church.presenter.churchpresentermobile.icons.ic_delete
import com.church.presenter.churchpresentermobile.icons.ic_playlist_add
import org.jetbrains.compose.resources.vectorResource
import kotlin.test.Test

/** Cards, dividers and the bottom sheet. */
class SurfacesScreenshotTest {

    @Test
    fun cards() {
        stateSheets("card", listOf(true), width = PHONE) { _, source, enabled ->
            Card(onClick = {}, enabled = enabled, interactionSource = source) {
                CardTitle("Sunday service")
                CardBody("14 December, 10:30 — 12 items")
            }
        }
        screenshot("card__static", width = PHONE) {
            Card {
                CardTitle("Connection")
                CardBody("Connected to the desktop app")
            }
        }
    }

    @Test
    fun dividers() {
        screenshot("divider__insets", width = PHONE) {
            Sheet {
                DividerInset.entries.forEach { HorizontalDivider(inset = it) }
                SectionGap()
                Row(Modifier.height(48.dp)) {
                    Text("Left")
                    VerticalDivider()
                    Text("Right")
                    VerticalDivider(fullHeight = true)
                }
            }
        }
    }

    @Test
    fun sheets() {
        screenshot("bottom-sheet__actions", surface = WINDOW, popup = true) {
            BottomSheet(onDismiss = {}, title = "Amazing Grace", subtitle = "Hymns 12") {
                SheetColumn {
                    SheetAction("Add to schedule", {}, icon = vectorResource(IconsRes.drawable.ic_playlist_add))
                    SheetAction("Unavailable", {}, icon = vectorResource(IconsRes.drawable.ic_block), enabled = false)
                    SheetAction("Delete", {}, icon = vectorResource(IconsRes.drawable.ic_delete), danger = true)
                }
            }
        }
        screenshot("bottom-sheet__form", surface = WINDOW, popup = true) {
            BottomSheet(onDismiss = {}, title = "Rename", dragHandle = false) {
                SheetColumn {
                    TextField("Sunday service", {}, label = "Name")
                    StandardButton("Save", {}, fullWidth = true)
                }
            }
        }
        screenshot("bottom-sheet__list", surface = WINDOW, popup = true) {
            BottomSheet(onDismiss = {}, title = "Translations", subtitle = "Pick the one to show") {
                LazyColumn {
                    items(listOf("King James Version", "World English Bible", "Berean Standard Bible")) {
                        ListRow(headline = it, onClick = {})
                    }
                }
            }
        }
        stateSheets("sheet-action", listOf(false, true), width = PHONE) { danger, source, enabled ->
            SheetAction(
                if (danger) "Delete" else "Add to schedule",
                {},
                icon = vectorResource(if (danger) IconsRes.drawable.ic_delete else IconsRes.drawable.ic_playlist_add),
                danger = danger,
                enabled = enabled,
                interactionSource = source,
            )
        }
    }

    private companion object {
        val WINDOW = DpSize(400.dp, 640.dp)
    }
}
