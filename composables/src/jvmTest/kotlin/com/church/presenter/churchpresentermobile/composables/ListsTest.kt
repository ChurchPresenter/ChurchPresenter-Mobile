@file:OptIn(ExperimentalTestApi::class)

package com.church.presenter.churchpresentermobile.composables

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.chip.Tag
import com.church.presenter.churchpresentermobile.composables.list.KeyValueRow
import com.church.presenter.churchpresentermobile.composables.list.ListGroup
import com.church.presenter.churchpresentermobile.composables.list.ListIconTile
import com.church.presenter.churchpresentermobile.composables.list.ListRow
import com.church.presenter.churchpresentermobile.composables.list.PullToRefresh
import com.church.presenter.churchpresentermobile.composables.list.SelectionBar
import com.church.presenter.churchpresentermobile.composables.model.DividerInset
import com.church.presenter.churchpresentermobile.composables.model.IconButtonStyle
import com.church.presenter.churchpresentermobile.composables.surface.Card
import com.church.presenter.churchpresentermobile.composables.surface.CardBody
import com.church.presenter.churchpresentermobile.composables.surface.CardTitle
import com.church.presenter.churchpresentermobile.composables.surface.HorizontalDivider
import com.church.presenter.churchpresentermobile.composables.surface.SectionGap
import com.church.presenter.churchpresentermobile.composables.surface.VerticalDivider
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_delete
import com.church.presenter.churchpresentermobile.icons.ic_music_note
import org.jetbrains.compose.resources.vectorResource
import kotlin.test.Test
import kotlin.test.assertEquals

class ListsTest {

    @Test
    fun aRowReportsTapsAndLongPressesAndShowsItsParts() = runComposeUiTest {
        var taps = 0
        var holds = 0
        themed {
            ListGroup {
                ListRow(
                    headline = "Amazing Grace",
                    onClick = { taps++ },
                    supporting = "Hymns 12",
                    leading = { ListIconTile(vectorResource(IconsRes.drawable.ic_music_note)) },
                    trailing = { Tag("Live") },
                    live = true,
                    onLongClick = { holds++ },
                )
                HorizontalDivider(inset = DividerInset.Leading)
                ListRow("Psalm 23", onClick = {}, selected = true, supporting = "A long verse", threeLine = true)
                HorizontalDivider(inset = DividerInset.Start)
                ListRow("Offline", onClick = {}, enabled = false, leading = {
                    ListIconTile(vectorResource(IconsRes.drawable.ic_music_note), enabled = false)
                })
                ListRow("Inert", onClick = null)
            }
        }
        onNodeWithText("Amazing Grace").performClick()
        assertEquals(1, taps)
        onNodeWithText("Amazing Grace").performTouchInput { longClick() }
        assertEquals(1, holds)
        onNodeWithText("Hymns 12").assertExists()
        onNodeWithText("LIVE").assertExists()
        onNodeWithText("Psalm 23").assertIsSelected()
        onNodeWithText("Offline").assertIsNotEnabled()
        onNodeWithText("Amazing Grace").performMouseInput { enter(center) }
        waitForIdle()
    }

    @Test
    fun keyValueRowsAndCardsShowTheirText() = runComposeUiTest {
        var opened = 0
        themed(dark = true) {
            Column {
                KeyValueRow("Version", "4.2.0")
                Card {
                    CardTitle("Connected")
                    CardBody("Sunday service")
                }
                Card(onClick = { opened++ }, modifier = Modifier.testTag("card")) { CardTitle("Open") }
                Card(onClick = {}, enabled = false, modifier = Modifier.testTag("off")) { CardTitle("Off") }
                SectionGap()
                Box(Modifier.height(40.dp)) { VerticalDivider() }
                Box(Modifier.height(40.dp)) { VerticalDivider(fullHeight = true) }
                HorizontalDivider(inset = DividerInset.Middle)
            }
        }
        onNodeWithText("Version").assertExists()
        onNodeWithText("4.2.0").assertExists()
        onNodeWithText("Sunday service").assertExists()
        onNodeWithTag("card").performClick()
        assertEquals(1, opened)
        onNodeWithTag("off").assertIsNotEnabled()
    }

    @Test
    fun theSelectionBarCountsAndClears() = runComposeUiTest {
        var cleared = 0
        var deleted = 0
        themed {
            SelectionBar("3 selected", { cleared++ }, "End selection") {
                IconButton(
                    vectorResource(IconsRes.drawable.ic_delete),
                    "Delete",
                    { deleted++ },
                    style = IconButtonStyle.Critical,
                )
            }
        }
        onNodeWithText("3 selected").assertExists()
        onNodeWithContentDescription("End selection").performClick()
        onNodeWithContentDescription("Delete").performClick()
        assertEquals(1, cleared)
        assertEquals(1, deleted)
    }

    @Test
    fun pullingTheListDownPastTheThresholdRefreshes() = runComposeUiTest {
        var refreshing by mutableStateOf(false)
        var refreshes = 0
        themed {
            PullToRefresh(
                refreshing = refreshing,
                onRefresh = {
                    refreshes++
                    refreshing = true
                },
                modifier = Modifier.size(300.dp, 500.dp).testTag("pull"),
                contentDescription = "Refreshing songs",
            ) {
                LazyColumn(Modifier.fillMaxSize()) { items(30) { BasicText("Song $it", Modifier.height(48.dp)) } }
            }
        }
        onNodeWithTag("pull").performTouchInput { swipeDown(startY = top + 10f, endY = bottom - 10f) }
        waitForIdle()
        assertEquals(1, refreshes)
        onNodeWithContentDescription("Refreshing songs").assertExists()
        refreshing = false
        waitForIdle()
        onNodeWithContentDescription("Refreshing songs").assertDoesNotExist()
    }

    @Test
    fun aShortPullOrAScrollUpDoesNotRefresh() = runComposeUiTest {
        var refreshes = 0
        themed {
            PullToRefresh(false, { refreshes++ }, Modifier.size(300.dp, 500.dp).testTag("pull")) {
                LazyColumn(Modifier.fillMaxSize()) { items(30) { BasicText("Song $it", Modifier.height(48.dp)) } }
            }
        }
        onNodeWithTag("pull").performTouchInput { swipeDown(startY = top + 10f, endY = top + 80f) }
        onNodeWithTag("pull").performTouchInput {
            down(center)
            moveBy(Offset(0f, 60f))
            moveBy(Offset(0f, -60f))
            up()
        }
        onNodeWithTag("pull").performTouchInput { swipeUp() }
        waitForIdle()
        assertEquals(0, refreshes)
    }
}
