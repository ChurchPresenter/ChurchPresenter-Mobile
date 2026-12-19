package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Tests [FabStack] — the floating actions on the content screens.
 *
 * Each of the three actions is optional. A stack that renders a button without a
 * handler puts an inert control in the operator's reach, mid-service.
 */
@OptIn(ExperimentalTestApi::class)
class FabStackTest {

    private fun themed(content: @Composable () -> Unit): @Composable () -> Unit = {
        AppTheme(themeMode = ThemeMode.DARK) { content() }
    }

    private fun fabCount(test: androidx.compose.ui.test.ComposeUiTest): Int =
        test.onAllNodes(hasClickAction()).fetchSemanticsNodes().size

    @Test
    fun anEmptyStackRendersNoButtons() = runComposeUiTest {
        setContent(themed { FabStack() })

        assertEquals(0, fabCount(this))
    }

    @Test
    fun eachHandlerAddsExactlyOneButton() = runComposeUiTest {
        setContent(themed { FabStack(onSelect = {}) })
        assertEquals(1, fabCount(this))

        setContent(themed { FabStack(onSelect = {}, onAddToSchedule = {}) })
        assertEquals(2, fabCount(this))

        setContent(themed { FabStack(onSelect = {}, onAddToSchedule = {}, onCast = {}) })
        assertEquals(ALL_THREE_ACTIONS, fabCount(this))
    }

    @Test
    fun eachButtonReportsItsOwnTap() = runComposeUiTest {
        var selects = 0
        var adds = 0
        var casts = 0
        setContent(
            themed {
                FabStack(onSelect = { selects++ }, onAddToSchedule = { adds++ }, onCast = { casts++ })
            },
        )

        val nodes = onAllNodes(hasClickAction())
        nodes[0].performClick()
        nodes[1].performClick()
        nodes[2].performClick()

        assertEquals(1, selects)
        assertEquals(1, adds)
        assertEquals(1, casts)
    }

    @Test
    fun aCastBadgeCountDoesNotAddAButton() = runComposeUiTest {
        // The badge decorates the cast button rather than being tappable itself.
        setContent(themed { FabStack(onCast = {}, castBadgeCount = SOME_SCREENS) })

        assertEquals(1, fabCount(this))
    }

    @Test
    fun everyBadgeCountRenders() = runComposeUiTest {
        for (count in BADGE_COUNTS) {
            setContent(themed { FabStack(onCast = {}, castBadgeCount = count) })
            assertEquals(1, fabCount(this))
        }
    }

    @Test
    fun theStackRendersInBothThemes() = runComposeUiTest {
        for (mode in listOf(ThemeMode.LIGHT, ThemeMode.DARK)) {
            setContent { AppTheme(themeMode = mode) { FabStack(onSelect = {}, onCast = {}) } }
            assertEquals(2, fabCount(this))
        }
    }
}

private const val ALL_THREE_ACTIONS = 3

/** An arbitrary non-zero count, to prove the badge does not add a button. */
private const val SOME_SCREENS = 3

/** None, single digit, and two digit — the three ways the badge is drawn. */
private val BADGE_COUNTS = listOf(0, 1, 9, 10, 99)
