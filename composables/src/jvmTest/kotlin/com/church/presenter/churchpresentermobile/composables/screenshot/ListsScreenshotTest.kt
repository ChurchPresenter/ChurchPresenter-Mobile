package com.church.presenter.churchpresentermobile.composables.screenshot

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.chip.NumberPill
import com.church.presenter.churchpresentermobile.composables.list.KeyValueRow
import com.church.presenter.churchpresentermobile.composables.list.ListGroup
import com.church.presenter.churchpresentermobile.composables.list.ListIconTile
import com.church.presenter.churchpresentermobile.composables.list.ListRow
import com.church.presenter.churchpresentermobile.composables.list.PullToRefresh
import com.church.presenter.churchpresentermobile.composables.list.SelectionBar
import com.church.presenter.churchpresentermobile.composables.model.DividerInset
import com.church.presenter.churchpresentermobile.composables.model.IconButtonStyle
import com.church.presenter.churchpresentermobile.composables.surface.HorizontalDivider
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_delete
import com.church.presenter.churchpresentermobile.icons.ic_music_note
import com.church.presenter.churchpresentermobile.icons.ic_playlist_add
import org.jetbrains.compose.resources.vectorResource
import kotlin.test.Test

/** Rows, groups and the bars that work on a list. */
class ListsScreenshotTest {

    @Test
    fun listRows() {
        val variants = listOf(0, 1, 2, 3)
        stateSheets("list-row", variants, width = PHONE) { kind, source, enabled ->
            val tile = @Composable { ListIconTile(vectorResource(IconsRes.drawable.ic_music_note), enabled = enabled) }
            when (kind) {
                0 -> ListRow("Amazing Grace", {}, interactionSource = source, enabled = enabled)
                1 -> ListRow(
                    "Amazing Grace",
                    {},
                    interactionSource = source,
                    supporting = "Hymns 12",
                    leading = tile,
                    trailing = { NumberPill(4) },
                    enabled = enabled,
                )
                2 -> ListRow(
                    "Be Thou My Vision",
                    {},
                    interactionSource = source,
                    supporting = "Hymns 7",
                    selected = true,
                    enabled = enabled,
                )
                else -> ListRow(
                    "How Great Thou Art",
                    {},
                    interactionSource = source,
                    supporting = "O Lord my God, when I in awesome wonder consider all the worlds Thy hands have made",
                    leading = tile,
                    live = true,
                    threeLine = true,
                    enabled = enabled,
                )
            }
        }
    }

    @Test
    fun groupsAndBars() {
        screenshot("list-group__rest", width = PHONE) {
            ListGroup {
                ListRow("Amazing Grace", {}, supporting = "Hymns 12")
                HorizontalDivider(inset = DividerInset.Leading)
                ListRow("Be Thou My Vision", {}, supporting = "Hymns 7")
                HorizontalDivider()
                KeyValueRow("Server", "192.168.1.20:8765")
                KeyValueRow("Version", "4.2.0")
            }
        }
        screenshot("selection-bar__rest", width = PHONE) {
            SelectionBar("3 selected", {}, "Clear selection") {
                IconButton(
                    vectorResource(IconsRes.drawable.ic_playlist_add),
                    "Add to schedule",
                    {},
                    style = IconButtonStyle.Accent,
                )
                IconButton(vectorResource(IconsRes.drawable.ic_delete), "Delete", {}, style = IconButtonStyle.Critical)
            }
        }
        screenshot("pull-to-refresh__refreshing", width = PHONE, prepare = spinning) {
            PullToRefresh(refreshing = true, onRefresh = {}, modifier = Modifier.height(160.dp)) {
                Column { ListRow("Amazing Grace", {}) }
            }
        }
    }
}
