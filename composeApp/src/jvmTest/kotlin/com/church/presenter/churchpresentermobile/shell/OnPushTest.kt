package com.church.presenter.churchpresentermobile.shell

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class OnPushTest {

    @Test
    fun onePushReachesEveryScreenListeningForIt() = runComposeUiTest {
        val push = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        val heard = mutableListOf<String>()
        setContent {
            OnPush(push) { heard += "songs" }
            OnPush(push) { heard += "bible" }
        }
        waitForIdle()

        push.tryEmit(Unit)
        waitForIdle()

        assertEquals(listOf("bible", "songs"), heard.sorted())
    }

    @Test
    fun aPushRunsWhatTheScreenLastAskedFor() = runComposeUiTest {
        val push = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        var content by mutableStateOf("live")
        val reloaded = mutableListOf<String>()
        setContent {
            val current = content
            OnPush(push) { reloaded += current }
        }
        waitForIdle()
        content = "demo"
        waitForIdle()

        push.tryEmit(Unit)
        waitForIdle()

        assertEquals(listOf("demo"), reloaded)
    }
}
