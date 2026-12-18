package com.church.presenter.churchpresentermobile.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The sizes on a slide, which the browser page's stylesheet repeats in `vw`. */
class SlideScaleTest {

    @Test
    fun `each text size is the share of the width the browser page uses`() {
        // style.css: .size-small 5.2vw, .size-medium 6.6vw, .size-large 8.4vw.
        assertEquals(0.052f, SlideTextSize.SMALL.widthFraction)
        assertEquals(0.066f, SlideTextSize.MEDIUM.widthFraction)
        assertEquals(0.084f, SlideTextSize.LARGE.widthFraction)
    }

    @Test
    fun `a larger size is always larger`() {
        val sizes = SlideTextSize.entries.map { it.widthFraction }
        assertEquals(sizes.sorted(), sizes)
        assertTrue(sizes.zipWithNext().all { (a, b) -> a < b })
    }
}
