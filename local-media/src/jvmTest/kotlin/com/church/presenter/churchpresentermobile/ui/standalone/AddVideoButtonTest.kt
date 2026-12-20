package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.ui.awaitThat
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.ui.exists
import com.church.presenter.churchpresentermobile.ui.showScreen
import com.church.presenter.churchpresentermobile.ui.tagged
import kotlin.test.Test
import kotlin.test.assertFalse

/** Adding a video: phones whose camera roll is apart from the files ask which is meant. */
@OptIn(ExperimentalTestApi::class)
class AddVideoButtonTest {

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

    @Test
    fun addVideoGoesStraightToTheFilesWhereThereIsNothingToAsk() = runComposeUiTest {
        var progress by mutableStateOf<Float?>(null)
        showScreen { AddVideoButton(progress, {}, {}) }
        tagged(VideoTags.ADD).assertIsEnabled()
        assertFalse(exists(VideoTags.ADD_FROM_PHOTOS))

        progress = 0.5f
        waitForIdle()

        tagged(VideoTags.ADD).assertIsNotEnabled()
    }
}
