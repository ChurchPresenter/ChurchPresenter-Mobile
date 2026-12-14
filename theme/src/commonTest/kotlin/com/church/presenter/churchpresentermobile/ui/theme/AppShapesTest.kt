package com.church.presenter.churchpresentermobile.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

/** Each ready-made shape is the radius its name says. */
class AppShapesTest {

    @Test
    fun eachShapeRoundsItsCornersByItsName() {
        assertEquals(RoundedCornerShape(4.dp), AppShapes.radius04)
        assertEquals(RoundedCornerShape(8.dp), AppShapes.radius08)
        assertEquals(RoundedCornerShape(12.dp), AppShapes.radius12)
        assertEquals(RoundedCornerShape(16.dp), AppShapes.radius16)
        assertEquals(RoundedCornerShape(24.dp), AppShapes.radius24)
    }

    @Test
    fun fullIsAPillWhateverTheHeight() {
        assertEquals(CircleShape, AppShapes.full)
    }

    @Test
    fun aSheetIsSquareWhereItMeetsTheScreenEdge() {
        // Rounded on top only: the bottom corners sit on the screen edge.
        assertEquals(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp), AppShapes.radius24Top)
        assertEquals(RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp), AppShapes.radius16End)
    }
}
