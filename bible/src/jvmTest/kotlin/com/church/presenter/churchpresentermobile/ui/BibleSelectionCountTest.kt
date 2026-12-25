package com.church.presenter.churchpresentermobile.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * How many verses are lined up, and how that reaches the operator.
 *
 * The bar over the verses says it while several are being picked; the cast button
 * carries no number.
 */
@OptIn(ExperimentalTestApi::class)
class BibleSelectionCountTest {

    @Test
    fun theSelectionCountAppearsInMultiSelect() = runComposeUiTest {
        showBibleDetail(isMultiSelectMode = true, selectedVerseIndices = setOf(0, 1))

        assertTrue(exists(UiTags.BIBLE_MULTI_SELECT_COUNT))
        assertTrue(isShowing("2"))
    }

    @Test
    fun noCountIsShownWhenNothingIsSelectedYet() = runComposeUiTest {
        // "0 selected" is noise; the bar appears when there is something in it.
        showBibleDetail(isMultiSelectMode = true, selectedVerseIndices = emptySet())

        assertFalse(exists(UiTags.BIBLE_MULTI_SELECT_COUNT))
    }

    @Test
    fun theSelectButtonReportsTheToggle() = runComposeUiTest {
        var toggled = false
        showBibleDetail(onToggleMultiSelect = { toggled = true })

        click(UiTags.FAB_SELECT)

        assertTrue(toggled)
    }

    @Test
    fun theCastButtonCarriesNoCount() = runComposeUiTest {
        showBibleDetail(selectedVerseIndices = setOf(0, 1, 2))

        onNodeWithTag(UiTags.FAB_CAST).assert(!hasText("", substring = true))
    }
}
