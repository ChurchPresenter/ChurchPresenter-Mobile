package com.church.presenter.churchpresentermobile.composables

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.defaults.AdaptiveScaffoldDefaults
import com.church.presenter.churchpresentermobile.composables.defaults.CircularProgressDefaults
import com.church.presenter.churchpresentermobile.composables.defaults.DividerDefaults
import com.church.presenter.churchpresentermobile.composables.defaults.ListDefaults
import com.church.presenter.churchpresentermobile.composables.defaults.PullToRefreshDefaults
import com.church.presenter.churchpresentermobile.composables.defaults.StepperDefaults
import com.church.presenter.churchpresentermobile.composables.field.SearchTrailing
import com.church.presenter.churchpresentermobile.composables.field.searchTrailing
import com.church.presenter.churchpresentermobile.composables.input.holdDelay
import com.church.presenter.churchpresentermobile.composables.input.stepped
import com.church.presenter.churchpresentermobile.composables.list.listRowHeight
import com.church.presenter.churchpresentermobile.composables.list.pullFraction
import com.church.presenter.churchpresentermobile.composables.list.pulledBy
import com.church.presenter.churchpresentermobile.composables.menu.menuPosition
import com.church.presenter.churchpresentermobile.composables.model.DividerInset
import com.church.presenter.churchpresentermobile.composables.model.MenuEntry
import com.church.presenter.churchpresentermobile.composables.model.NavigationSuiteType
import com.church.presenter.churchpresentermobile.composables.model.ProgressStatus
import com.church.presenter.churchpresentermobile.composables.model.SpinnerSize
import com.church.presenter.churchpresentermobile.composables.model.isPickable
import com.church.presenter.churchpresentermobile.composables.model.labelOf
import com.church.presenter.churchpresentermobile.composables.navigation.contentMargin
import com.church.presenter.churchpresentermobile.composables.progress.spinnerMetrics
import com.church.presenter.churchpresentermobile.composables.progress.statusMark
import com.church.presenter.churchpresentermobile.composables.sheet.closesOnRelease
import com.church.presenter.churchpresentermobile.composables.surface.dividerPadding
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LayoutLogicTest {

    private val window = IntSize(400, 800)
    private val menu = IntSize(200, 300)

    @Test
    fun aMenuOpensBelowItsAnchor() {
        assertEquals(IntOffset(16, 100), menuPosition(IntRect(16, 52, 216, 100), window, menu, margin = 8, rtl = false))
    }

    @Test
    fun aMenuNearTheBottomOpensAbove() {
        assertEquals(
            IntOffset(16, 400),
            menuPosition(IntRect(16, 700, 216, 748), window, menu, margin = 8, rtl = false),
        )
    }

    @Test
    fun aMenuKeepsItsMarginFromTheScreenEdges() {
        assertEquals(8, menuPosition(IntRect(0, 52, 40, 100), window, menu, margin = 8, rtl = false).x)
        assertEquals(192, menuPosition(IntRect(380, 52, 400, 100), window, menu, margin = 8, rtl = false).x)
        // Right to left, it lines up with the anchor's right edge.
        assertEquals(184, menuPosition(IntRect(300, 52, 384, 100), window, menu, margin = 8, rtl = true).x)
    }

    @Test
    fun aMenuThatFitsNeitherWayStaysBelow() {
        val tall = IntSize(200, 760)
        assertEquals(100, menuPosition(IntRect(16, 52, 216, 100), window, tall, margin = 8, rtl = false).y)
    }

    @Test
    fun menuEntriesKnowWhatCanBePicked() {
        val entries = listOf(
            MenuEntry.Header("Songbook"),
            MenuEntry.Item("hymns", "Hymns"),
            MenuEntry.Item("old", "Old", enabled = false),
            MenuEntry.Divider,
        )
        assertEquals(listOf(false, true, false, false), entries.map { it.isPickable() })
        assertEquals("Hymns", entries.labelOf("hymns"))
        assertNull(entries.labelOf("missing"))
        assertNull(entries.labelOf(null))
    }

    @Test
    fun theScaffoldPicksItsNavigationAndMarginsFromTheWidth() {
        assertEquals(AdaptiveScaffoldDefaults.CompactMargin, contentMargin(NavigationSuiteType.NavigationBar))
        assertEquals(AdaptiveScaffoldDefaults.WideMargin, contentMargin(NavigationSuiteType.CompactNavigationRail))
        assertEquals(AdaptiveScaffoldDefaults.WideMargin, contentMargin(NavigationSuiteType.NavigationRail))
    }

    @Test
    fun listRowsGrowWithTheirLines() {
        assertEquals(ListDefaults.OneLine, listRowHeight(null, threeLine = false))
        assertEquals(ListDefaults.OneLine, listRowHeight(null, threeLine = true))
        assertEquals(ListDefaults.TwoLine, listRowHeight("Hymns 12", threeLine = false))
        assertEquals(ListDefaults.ThreeLine, listRowHeight("A long first verse", threeLine = true))
    }

    @Test
    fun dividerInsetsMatchTheBoard() {
        assertEquals(0.dp to 0.dp, dividerPadding(DividerInset.None))
        assertEquals(DividerDefaults.Inset to 0.dp, dividerPadding(DividerInset.Start))
        assertEquals(70.dp to 0.dp, dividerPadding(DividerInset.Leading))
        assertEquals(DividerDefaults.Inset to DividerDefaults.Inset, dividerPadding(DividerInset.Middle))
    }

    @Test
    fun spinnerSizesAndStrokesMatchTheBoard() {
        assertEquals(16.dp to 2.dp, spinnerMetrics(SpinnerSize.Small))
        assertEquals(24.dp to 3.dp, spinnerMetrics(SpinnerSize.Inline))
        assertEquals(40.dp to 4.dp, spinnerMetrics(SpinnerSize.Regular))
        assertEquals(48.dp to 4.dp, spinnerMetrics(SpinnerSize.Large))
        assertEquals(56.dp, CircularProgressDefaults.Ring)
    }

    @Test
    fun aRunningRingShowsItsPercentAndTheOthersAMark() {
        assertNull(statusMark(ProgressStatus.Running))
        assertNotNull(statusMark(ProgressStatus.Finished))
        assertNotNull(statusMark(ProgressStatus.Failed))
        assertNotNull(statusMark(ProgressStatus.Paused))
        val marks = setOf(ProgressStatus.Finished, ProgressStatus.Failed, ProgressStatus.Paused).map(::statusMark)
        assertEquals(3, marks.toSet().size)
    }

    @Test
    fun aStepperStaysInsideItsRange() {
        assertEquals(4, stepped(3, 1, 1..10))
        assertEquals(10, stepped(9, 5, 1..10))
        assertEquals(1, stepped(2, -5, 1..10))
    }

    @Test
    fun holdingRepeatsAfter400msThenEvery80msAndFasterAfter2s() {
        assertEquals(StepperDefaults.FIRST_REPEAT_MILLIS, holdDelay(0))
        assertEquals(StepperDefaults.REPEAT_MILLIS, holdDelay(1))
        assertEquals(StepperDefaults.REPEAT_MILLIS, holdDelay(19))
        assertEquals(StepperDefaults.FAST_REPEAT_MILLIS, holdDelay(20))
        assertEquals(StepperDefaults.FAST_REPEAT_MILLIS, holdDelay(100))
    }

    @Test
    fun aPullMeetsResistanceAndFillsTheArcTowardTheThreshold() {
        assertEquals(50f, pulledBy(0f, 100f))
        assertEquals(0f, pulledBy(10f, -100f))
        assertEquals(0f, pullFraction(0f, 200f))
        assertEquals(PullToRefreshDefaults.ARC_AT_THRESHOLD / 2, pullFraction(100f, 200f))
        assertEquals(PullToRefreshDefaults.ARC_AT_THRESHOLD, pullFraction(500f, 200f))
        assertEquals(0f, pullFraction(10f, 0f))
    }

    @Test
    fun aSheetClosesWhenDraggedPastAThird() {
        assertFalse(closesOnRelease(100f, 1000))
        assertTrue(closesOnRelease(400f, 1000))
        assertFalse(closesOnRelease(400f, 0))
    }

    @Test
    fun theSearchFieldsEndShowsTheSpinnerThenClearThenFilter() {
        assertEquals(SearchTrailing.Spinner, searchTrailing("grace", enabled = true, loading = true, hasFilter = true))
        assertEquals(SearchTrailing.Clear, searchTrailing("grace", enabled = true, loading = false, hasFilter = true))
        assertEquals(SearchTrailing.Filter, searchTrailing("", enabled = true, loading = false, hasFilter = true))
        assertNull(searchTrailing("", enabled = true, loading = false, hasFilter = false))
        assertNull(searchTrailing("grace", enabled = false, loading = false, hasFilter = true))
    }
}
