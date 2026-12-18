@file:OptIn(ExperimentalTestApi::class)

package com.church.presenter.churchpresentermobile.composables

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.model.NavigationItem
import com.church.presenter.churchpresentermobile.composables.model.ProgressStatus
import com.church.presenter.churchpresentermobile.composables.model.SpinnerSize
import com.church.presenter.churchpresentermobile.composables.navigation.AdaptiveScaffold
import com.church.presenter.churchpresentermobile.composables.navigation.CompactNavigationRail
import com.church.presenter.churchpresentermobile.composables.navigation.NavigationDrawer
import com.church.presenter.churchpresentermobile.composables.progress.CircularProgress
import com.church.presenter.churchpresentermobile.composables.progress.ProgressSpinner
import com.church.presenter.churchpresentermobile.composables.sheet.BottomSheet
import com.church.presenter.churchpresentermobile.composables.sheet.SheetAction
import com.church.presenter.churchpresentermobile.composables.sheet.SheetColumn
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_delete
import com.church.presenter.churchpresentermobile.icons.ic_menu_book
import com.church.presenter.churchpresentermobile.icons.ic_music_note
import org.jetbrains.compose.resources.vectorResource
import kotlin.test.Test
import kotlin.test.assertEquals

class SurfacesTest {

    @Composable
    private fun items() = listOf(
        NavigationItem("songs", "Songs", vectorResource(IconsRes.drawable.ic_music_note)),
        NavigationItem("bible", "Bible", vectorResource(IconsRes.drawable.ic_menu_book), badge = 2),
    )

    @Test
    fun aSheetsActionsReachTheCallerAndTheScrimClosesIt() = runComposeUiTest {
        var open by mutableStateOf(true)
        var deleted = 0
        themed {
            if (open) {
                BottomSheet(onDismiss = { open = false }, title = "Amazing Grace", subtitle = "Hymns 12") {
                    SheetColumn {
                        SheetAction("Add to schedule", {}, icon = vectorResource(IconsRes.drawable.ic_music_note))
                        SheetAction("Unavailable", {}, enabled = false)
                        SheetAction(
                            "Delete",
                            { deleted++ },
                            icon = vectorResource(IconsRes.drawable.ic_delete),
                            danger = true,
                        )
                    }
                }
            }
        }
        onNodeWithText("Amazing Grace").assertExists()
        onNodeWithText("Hymns 12").assertExists()
        onNodeWithText("Unavailable").assertIsNotEnabled()
        onNodeWithText("Delete").performMouseInput { enter(center) }
        onNodeWithText("Delete").performMouseInput { exit() }
        onNodeWithText("Delete").performClick()
        assertEquals(1, deleted)
        onNodeWithText("Amazing Grace").performTouchInput { swipeDown(startY = top, endY = top + 2000f) }
        waitForIdle()
        assertEquals(false, open)
    }

    @Test
    fun aSmallDragSettlesTheSheetBack() = runComposeUiTest {
        var open by mutableStateOf(true)
        themed(dark = true) {
            if (open) {
                BottomSheet(
                    onDismiss = { open = false },
                    dragHandle = false,
                ) { BasicText("Form", Modifier.testTag("form")) }
            }
        }
        onNodeWithTag("form").performTouchInput { swipeDown(startY = top, endY = top + 5f) }
        waitForIdle()
        assertEquals(true, open)
        onNodeWithText("Form").assertExists()
    }

    @Test
    fun aSheetsBodyCanBeAListThatScrollsItself() = runComposeUiTest {
        themed {
            BottomSheet(onDismiss = {}, title = "Translations") {
                LazyColumn(Modifier.testTag("list")) {
                    items(200) { BasicText("Row $it", Modifier.fillMaxWidth().height(48.dp)) }
                }
            }
        }
        onNodeWithText("Translations").assertExists()
        onNodeWithText("Row 0").assertExists()
        // A lazy list only composes what fits: the sheet bounded it rather than letting it grow.
        onNodeWithText("Row 199").assertDoesNotExist()
        onNodeWithTag("list").performScrollToIndex(199)
        onNodeWithText("Row 199").assertExists()
    }

    @Test
    fun spinnersAndRingsSayWhatTheyAre() = runComposeUiTest {
        themed {
            Column {
                Row {
                    SpinnerSize.entries.forEach {
                        ProgressSpinner(size = it, contentDescription = "Loading ${it.name}")
                    }
                    ProgressSpinner(color = Color.White, contentDescription = "On a fill")
                }
                CircularProgress(0.42f, ProgressStatus.Running, Modifier.testTag("running"))
                CircularProgress(1f, ProgressStatus.Finished)
                CircularProgress(0.3f, ProgressStatus.Failed)
                CircularProgress(0.6f, ProgressStatus.Paused)
            }
        }
        onNodeWithContentDescription("Loading Large").assertExists()
        onNodeWithContentDescription("On a fill").assertExists()
        onNodeWithText("42%").assertExists()
        onNodeWithTag("running").assert(hasProgressBarRangeInfo(ProgressBarRangeInfo(0.42f, 0f..1f)))
    }

    @Test
    fun aMidWidthGetsTheCompactRailAndAWideOneTheFullRail() = runComposeUiTest {
        var width by mutableStateOf(700)
        var selected by mutableStateOf("songs")
        themed {
            Box(Modifier.size(width.dp, 600.dp)) {
                AdaptiveScaffold(
                    destinations = items(),
                    selectedKey = selected,
                    onSelect = { selected = it },
                    header = { BasicText("Header") },
                    floatingButton = { BasicText("Fab") },
                    railHeader = { BasicText("Rail header") },
                ) { BasicText("Screen") }
            }
        }
        onNodeWithText("Rail header").assertExists()
        onNodeWithText("Bible").performClick()
        assertEquals("bible", selected)
        onNodeWithText("Header").assertExists()
        onNodeWithText("Fab").assertExists()
        width = 1000
        waitForIdle()
        onNodeWithText("Rail header").assertExists()
        onNodeWithText("Bible").assertIsSelected()
        width = 400
        waitForIdle()
        onNodeWithText("Rail header").assertDoesNotExist()
        onNodeWithText("Fab").assertExists()
    }

    @Test
    fun theCompactRailCarriesTheDestinations() = runComposeUiTest {
        var selected by mutableStateOf("songs")
        themed(dark = true) { CompactNavigationRail(items(), selected, { selected = it }) }
        onNodeWithText("Songs").assertIsSelected()
        onNodeWithText("Bible").performClick()
        assertEquals("bible", selected)
        onNodeWithText("2").assertExists()
    }

    @Test
    fun theDrawerPicksAndClosesAndItsScrimCloses() = runComposeUiTest {
        var open by mutableStateOf(true)
        var selected by mutableStateOf("songs")
        themed {
            Box(Modifier.size(400.dp, 700.dp)) {
                NavigationDrawer(
                    open,
                    { open = false },
                    items(),
                    selected,
                    { selected = it },
                    header = { BasicText("Brand") },
                )
            }
        }
        onNodeWithText("Brand").assertIsDisplayed()
        onNodeWithText("Bible").performClick()
        assertEquals("bible", selected)
        assertEquals(false, open)
        waitForIdle()
        onNodeWithText("Brand").assertIsNotDisplayed()
        open = true
        waitForIdle()
        onNodeWithText("Brand").assertIsDisplayed()
    }
}
