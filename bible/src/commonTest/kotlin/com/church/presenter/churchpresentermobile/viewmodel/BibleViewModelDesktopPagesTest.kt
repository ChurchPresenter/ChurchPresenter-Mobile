package com.church.presenter.churchpresentermobile.viewmodel

import com.church.presenter.churchpresentermobile.model.LongVerses
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.runVmTestUnconfined
import com.church.presenter.churchpresentermobile.testutil.tearDown
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Projecting a verse the desktop shows in pages: the phone splits it the same way and says which page.
 * The fixture's verses are 4, 6 and 7 words.
 */
class BibleViewModelDesktopPagesTest {

    private val words = MutableStateFlow(3)
    private val ws = FakeWsSender()

    private fun withChapterOpen(block: suspend (BibleViewModel) -> Unit) = runVmTestUnconfined {
        val vm = liveBibleVm(ws, words)
        try {
            vm.openFirstBibleChapter()
            block(vm)
        } finally {
            tearDown(vm)
        }
    }

    private suspend fun BibleViewModel.goLive() {
        toggleProjecting()
        isProjecting.first { it }
    }

    @Test
    fun theTappedPageIsTheOneThatGoesLive() = withChapterOpen { vm ->
        vm.selectVerseHalf(2, 2)
        vm.goLive()

        assertTrue("\"page\":2" in ws.lastPayload, ws.lastPayload)
    }

    @Test
    fun theNextPageIsSentWhenItIsTappedWhileLive() = withChapterOpen { vm ->
        vm.selectVerseHalf(1, 0)
        vm.goLive()
        assertTrue("\"page\":0" in ws.lastPayload, ws.lastPayload)

        vm.selectVerseHalf(1, 1)

        assertTrue("\"page\":1" in ws.lastPayload, ws.lastPayload)
        assertEquals(setOf(1), vm.selectedVerseIndices.value, "still the one verse")
    }

    @Test
    fun aPageThatNoLongerExistsBecomesTheLastOne() = withChapterOpen { vm ->
        vm.selectVerseHalf(2, 2)
        words.value = 5
        vm.goLive()

        assertTrue("\"page\":1" in ws.lastPayload, ws.lastPayload)
    }

    @Test
    fun aVerseShownWholeNamesNoPage() = withChapterOpen { vm ->
        words.value = 6
        vm.toggleVerseSelection(1)
        vm.goLive()
        assertFalse("page" in ws.lastPayload, ws.lastPayload)
    }

    @Test
    fun severalVersesNameNoPage() = withChapterOpen { vm ->
        vm.toggleMultiSelectMode()
        vm.selectVerseHalf(1, 1)
        vm.selectVerseHalf(2, 1)
        vm.goLive()

        assertFalse("page" in ws.lastPayload, ws.lastPayload)
    }

    @Test
    fun theSplitFollowsTheDesktopsSetting() = withChapterOpen { vm ->
        assertEquals(LongVerses.DesktopPages(3), vm.longVerses.value)
        words.value = 0
        assertEquals(LongVerses.Whole, vm.longVerses.value)
    }
}
