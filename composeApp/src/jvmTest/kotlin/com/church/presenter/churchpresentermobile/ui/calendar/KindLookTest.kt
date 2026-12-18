package com.church.presenter.churchpresentermobile.ui.calendar

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.RowKind
import com.church.presenter.churchpresentermobile.ui.showScreen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/** Every kind of run-of-show row has an icon of its own; only a kind the app does not know falls back. */
@OptIn(ExperimentalTestApi::class)
class KindLookTest {

    private val known = listOf(
        RowKind.SONG, RowKind.BIBLE, RowKind.MINISTRY, RowKind.PICTURES, RowKind.PRESENTATION, RowKind.MEDIA,
        RowKind.SCENE, RowKind.TIMER, RowKind.ANNOUNCEMENT, RowKind.LOWER_THIRD, RowKind.WEBSITE, RowKind.CUE,
        RowKind.PRESET,
    )

    @Test
    fun eachKnownKindHasItsOwnIconAndAnUnknownOneTheFallback() = runComposeUiTest {
        val icons = mutableMapOf<String, ImageVector>()
        val asked = known + listOf(RowKind.OTHER, UNKNOWN)
        showScreen { asked.forEach { icons[it] = kindLook(it).icon } }
        waitForIdle()

        val fallback = icons.getValue(RowKind.OTHER)
        assertEquals(fallback, icons.getValue(UNKNOWN))
        known.forEach { assertNotEquals(fallback, icons.getValue(it), it) }
        assertEquals(known.size, known.map { icons.getValue(it) }.toSet().size, "$icons")
    }

    private companion object {
        /** A kind a newer desktop might send. */
        const val UNKNOWN = "from-a-newer-desktop"
    }
}
