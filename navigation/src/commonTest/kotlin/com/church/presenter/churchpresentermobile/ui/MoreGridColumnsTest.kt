package com.church.presenter.churchpresentermobile.ui

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * [moreGridColumns]: how many tiles the More screen puts across. With 16 margins, 10
 * gaps and 300 tiles, n tiles need 32 + 300n + 10(n - 1) — 332 for one, 642 for two,
 * 952 for three.
 */
class MoreGridColumnsTest {

    private fun columns(width: Int) =
        moreGridColumns(width = width.dp, margin = 16.dp, gap = 10.dp, minTile = 300.dp)

    @Test
    fun aPhoneTakesOneColumn() {
        assertEquals(1, columns(360))
    }

    @Test
    fun aSecondColumnAppearsOnlyOnceTwoTilesAndTheirGapFit() {
        assertEquals(1, columns(641))
        assertEquals(2, columns(642))
    }

    @Test
    fun aThirdColumnAppearsOnlyOnceThreeTilesAndTheirGapsFit() {
        assertEquals(2, columns(951))
        assertEquals(3, columns(952))
    }

    @Test
    fun aScreenNarrowerThanOneTileStillGetsOneColumn() {
        assertEquals(1, columns(120))
    }
}
