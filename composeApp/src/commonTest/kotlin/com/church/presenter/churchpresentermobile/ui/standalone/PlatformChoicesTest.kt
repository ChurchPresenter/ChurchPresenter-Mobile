package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.MirroringRoute
import com.church.presenter.churchpresentermobile.ui.awaitThat
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.ui.exists
import com.church.presenter.churchpresentermobile.ui.showScreen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** What only some phones are told or asked, checked here for all of them. */
@OptIn(ExperimentalTestApi::class)
class PlatformChoicesTest {

    @Test
    fun guidanceOffersTheSystemSettingsOnlyWhereTheyCanBeOpened() {
        MirroringRoute.entries.forEach { route ->
            runComposeUiTest {
                var opened = 0
                showScreen { MirroringGuidanceCard(route = route, onOpenSettings = { opened++ }) }
                val buttons = onAllNodes(hasClickAction())
                assertEquals(1, buttons.fetchSemanticsNodes().size, "$route")
                buttons[0].performSemanticsAction(SemanticsActions.OnClick)
                assertEquals(1, opened, "$route")
            }
        }
        runComposeUiTest {
            showScreen { MirroringGuidanceCard(route = MirroringRoute.AIRPLAY, onOpenSettings = null) }
            assertTrue(onAllNodes(hasClickAction()).fetchSemanticsNodes().isEmpty())
        }
    }

    @Test
    fun whereTheCameraRollIsSeparateAddVideoAsksWhichAndClosesOnAnAnswer() = runComposeUiTest {
        showScreen { AddVideoButton(null, onPicked = {}, onPickError = {}, asksWhere = true) }
        assertFalse(exists(VideoTags.ADD_FROM_PHOTOS))

        click(VideoTags.ADD)
        awaitThat { exists(VideoTags.ADD_FROM_PHOTOS) && exists(VideoTags.ADD_FROM_FILES) }
        click(VideoTags.ADD_FROM_PHOTOS)

        awaitThat { !exists(VideoTags.ADD_FROM_PHOTOS) }
    }

    @Test
    fun choosingFilesClosesTheQuestionToo() = runComposeUiTest {
        showScreen { AddVideoButton(null, onPicked = {}, onPickError = {}, asksWhere = true) }
        click(VideoTags.ADD)
        awaitThat { exists(VideoTags.ADD_FROM_FILES) }

        click(VideoTags.ADD_FROM_FILES)

        awaitThat { !exists(VideoTags.ADD_FROM_FILES) }
    }
}
