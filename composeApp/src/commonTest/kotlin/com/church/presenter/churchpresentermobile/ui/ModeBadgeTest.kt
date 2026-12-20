package com.church.presenter.churchpresentermobile.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.AppMode
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ModeBadgeTest {

    @Test
    fun theHeaderNamesTheMode() = runComposeUiTest {
        showScreen { ModeBadge(AppMode.STANDALONE) }

        assertTrue(exists(UiTags.HEADER_MODE))
    }
}
