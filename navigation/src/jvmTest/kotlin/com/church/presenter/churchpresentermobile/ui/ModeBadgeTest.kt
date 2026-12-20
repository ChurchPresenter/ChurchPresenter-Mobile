package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.mode_calendar_title
import com.church.presenter.churchpresentermobile.strings.mode_remote_title
import com.church.presenter.churchpresentermobile.strings.mode_standalone_title
import org.jetbrains.compose.resources.stringResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ModeBadgeTest {

    @Test
    fun theHeaderNamesTheMode() = runComposeUiTest {
        showScreen { ModeBadge(AppMode.STANDALONE) }

        assertTrue(exists(UiTags.HEADER_MODE))
    }

    @Test
    fun theBadgeChangesItsWordsWithTheMode() = runComposeUiTest {
        var mode by mutableStateOf(AppMode.REMOTE)
        val names = mutableMapOf<AppMode, String>()
        showScreen {
            names[AppMode.REMOTE] = stringResource(Res.string.mode_remote_title).uppercase()
            names[AppMode.STANDALONE] = stringResource(Res.string.mode_standalone_title).uppercase()
            names[AppMode.CALENDAR] = stringResource(Res.string.mode_calendar_title).uppercase()
            ModeBadge(mode, Modifier.padding(1.dp))
        }
        waitForIdle()
        assertEquals(AppMode.entries.size, names.values.toSet().size, "$names")

        AppMode.entries.forEach { next ->
            mode = next
            awaitThat { isShowing(names.getValue(next)) }
            (AppMode.entries - next).forEach { assertFalse(isShowing(names.getValue(it)), "$it while in $next") }
        }
    }
}
