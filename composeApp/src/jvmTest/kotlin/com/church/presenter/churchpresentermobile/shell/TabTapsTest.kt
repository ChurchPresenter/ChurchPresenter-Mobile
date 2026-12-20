package com.church.presenter.churchpresentermobile.shell

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppTab
import kotlin.test.Test
import kotlin.test.assertEquals

/** The last tab asked for is the one that opens, however soon after the one before it. */
@OptIn(ExperimentalTestApi::class)
class TabTapsTest {

    private val tabs = AppTab.forMode(AppMode.REMOTE)
    private val navigation = AppNavigation(mutableStateOf(AppTab.SONGS))
    private lateinit var pager: PagerState

    private fun ComposeUiTest.showTabs() {
        setContent {
            pager = rememberPagerState { tabs.size }
            TabNavigationEffects(navigation, tabs, pager, AppMode.REMOTE, tablet = false)
            HorizontalPager(pager, Modifier.fillMaxSize().testTag(PAGER)) { page -> Text("page $page") }
        }
        waitForIdle()
    }

    /** Taps [first], lets its scroll run for [frames], taps [second] and waits for everything to stop. */
    private fun ComposeUiTest.tapTwice(first: AppTab, second: AppTab, frames: Int) {
        mainClock.autoAdvance = false
        runOnUiThread { navigation.tapTab(first) }
        repeat(frames) { mainClock.advanceTimeByFrame() }
        runOnUiThread { navigation.tapTab(second) }
        mainClock.autoAdvance = true
        waitForIdle()
    }

    private fun assertOn(tab: AppTab, about: String) {
        assertEquals(tab, navigation.selectedTab, "the tab, $about")
        assertEquals(tabs.indexOf(tab), pager.currentPage, "the page, $about")
        assertEquals(0f, pager.currentPageOffsetFraction, "the page is left part way, $about")
    }

    @Test
    fun aSecondTapWhileTheFirstIsStillScrollingWins() = runComposeUiTest {
        showTabs()
        (0..MAX_FRAMES).forEach { frames ->
            tapTwice(AppTab.MEDIA, AppTab.PRESENTATION, frames)
            assertOn(AppTab.PRESENTATION, "going on after $frames frames")

            tapTwice(AppTab.BIBLE, AppTab.SONGS, frames)
            assertOn(AppTab.SONGS, "coming back after $frames frames")
        }
    }

    @Test
    fun tappingBackToTheTabJustLeftReturnsToIt() = runComposeUiTest {
        showTabs()
        (0..MAX_FRAMES).forEach { frames ->
            tapTwice(AppTab.BIBLE, AppTab.SONGS, frames)
            assertOn(AppTab.SONGS, "after $frames frames")
        }
    }

    @Test
    fun aSwipeStillChangesTheTab() = runComposeUiTest {
        showTabs()

        onNodeWithTag(PAGER).performTouchInput { swipeLeft() }
        waitForIdle()
        assertOn(AppTab.BIBLE, "after a swipe")

        tapTwice(AppTab.MEDIA, AppTab.PRESENTATION, frames = 8)
        onNodeWithTag(PAGER).performTouchInput { swipeRight() }
        waitForIdle()
        assertOn(AppTab.MEDIA, "after a swipe that follows two quick taps")
    }

    private companion object {
        const val PAGER = "pager"

        /** Longer than the pager takes to scroll to another tab. */
        const val MAX_FRAMES = 32
    }
}
