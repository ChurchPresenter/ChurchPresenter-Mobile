package com.church.presenter.churchpresentermobile.ui.standalone

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SurfaceStackTest {

    @Test
    fun theNewestHasTheCameraAndGivesItBack() {
        val stack = SurfaceStack<String>()
        assertNull(stack.top)

        stack.add("hdmi")
        stack.add("phone")
        assertEquals("phone", stack.top)

        stack.remove("phone")
        assertEquals("hdmi", stack.top)

        stack.remove("hdmi")
        assertNull(stack.top)
    }

    @Test
    fun addingASurfaceAgainMovesItToTheTop() {
        val stack = SurfaceStack<String>()
        stack.add("a")
        stack.add("b")

        stack.add("a")
        stack.remove("a")

        assertEquals("b", stack.top)
    }
}
