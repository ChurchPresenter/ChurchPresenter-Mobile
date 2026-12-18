package com.church.presenter.churchpresentermobile.ui.canvas

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.viewModelScope
import com.church.presenter.churchpresentermobile.present.FakeCanvasProjection
import com.church.presenter.churchpresentermobile.ui.awaitThat
import com.church.presenter.churchpresentermobile.ui.click
import kotlinx.coroutines.cancel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Go Live end to end: the board's picture of the page reaches the projection, and
 * End Live takes it off again. The frame is encoded on a worker thread, so the test
 * waits for it rather than for the test clock.
 */
@OptIn(ExperimentalTestApi::class)
class CanvasGoLiveTest {

    @Test
    fun goLiveProjectsThePageAndEndLiveTakesItOff() = runComposeUiTest {
        val projector = FakeCanvasProjection()
        val vm = showCanvas(canProject = true, projector = projector)
        try {
            click(CanvasTags.GO_LIVE)
            assertTrue(vm.state.value.live)

            awaitThat { projector.onScreen != null }
            assertEquals(0x89.toByte(), assertNotNull(projector.onScreen).png[0], "the screen shows the board as a PNG")

            click(CanvasTags.GO_LIVE)

            assertFalse(vm.state.value.live)
            // Taking the page down runs on the ViewModel's scope, so wait for it as Go Live does.
            awaitThat { projector.onScreen == null }
            assertNull(projector.onScreen, "End Live cleared the screen")
        } finally {
            vm.viewModelScope.cancel()
        }
    }
}
