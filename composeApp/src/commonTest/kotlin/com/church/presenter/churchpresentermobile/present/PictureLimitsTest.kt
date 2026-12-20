package com.church.presenter.churchpresentermobile.present

import kotlin.test.Test
import kotlin.test.assertEquals

/** Pictures from two modules land on the same screens, so they are held to the same size. */
class PictureLimitsTest {

    @Test
    fun `a projected canvas frame is held to the same limit as a photo`() {
        assertEquals(PHOTO_MAX_EDGE, CANVAS_FRAME_MAX_EDGE)
    }
}
