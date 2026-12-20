package com.church.presenter.churchpresentermobile.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.MoreDestination
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The header over each screen opened from More: every one is named, and no two alike. */
@OptIn(ExperimentalTestApi::class)
class MoreTitlesTest {

    @Test
    fun everyDestinationHasItsOwnTitleAndNoneHasNone() = runComposeUiTest {
        val titles = mutableMapOf<MoreDestination?, String>()
        showScreen { (MoreDestination.entries + null).forEach { titles[it] = moreDestinationTitle(it) } }
        waitForIdle()

        assertEquals("", titles[null], "with nothing open, the header is empty")
        val named = MoreDestination.entries.map { titles.getValue(it) }
        assertTrue(named.none { it.isBlank() }, "$named")
        assertEquals(named.size, named.toSet().size, "$named")
    }
}
