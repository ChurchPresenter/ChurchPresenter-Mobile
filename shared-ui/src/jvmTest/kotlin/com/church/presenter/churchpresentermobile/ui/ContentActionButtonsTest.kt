package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Tests [ContentActionButtons] — the cast / add-to-schedule stack shared by the
 * songs, bible and pictures screens.
 *
 * Several of its controls are optional and appear only when the screen passes a
 * handler: standalone has no desktop schedule, and only the bible screen holds.
 * A button rendered without a handler is one the operator can press to no effect.
 */
@OptIn(ExperimentalTestApi::class)
class ContentActionButtonsTest {

    private fun themed(content: @Composable () -> Unit): @Composable () -> Unit = {
        AppTheme(themeMode = ThemeMode.DARK) { content() }
    }

    private fun countClickables(test: androidx.compose.ui.test.ComposeUiTest): Int =
        test.onAllNodes(hasClickAction()).fetchSemanticsNodes().size

    @Test
    fun theCastButtonIsAlwaysPresent() = runComposeUiTest {
        setContent(
            themed {
                ContentActionButtons(isProjecting = false, onToggleProjecting = {})
            },
        )

        assertTrue(countClickables(this) >= 1)
    }

    @Test
    fun addingToScheduleIsOfferedOnlyWithAHandler() = runComposeUiTest {
        var withHandler = 0
        setContent(
            themed {
                ContentActionButtons(
                    isProjecting = false,
                    onToggleProjecting = {},
                    onAddToSchedule = {},
                )
            },
        )
        withHandler = countClickables(this)

        setContent(
            themed {
                ContentActionButtons(isProjecting = false, onToggleProjecting = {})
            },
        )
        val withoutHandler = countClickables(this)

        assertTrue(withHandler > withoutHandler, "$withHandler vs $withoutHandler")
    }

    @Test
    fun holdIsOfferedOnlyWithAHandler() = runComposeUiTest {
        setContent(
            themed {
                ContentActionButtons(
                    isProjecting = true,
                    onToggleProjecting = {},
                    onToggleHold = {},
                )
            },
        )
        val withHold = countClickables(this)

        setContent(
            themed {
                ContentActionButtons(isProjecting = true, onToggleProjecting = {})
            },
        )

        assertTrue(withHold > countClickables(this))
    }

    @Test
    fun clearDisplayIsOfferedOnlyWithAHandler() = runComposeUiTest {
        setContent(
            themed {
                ContentActionButtons(
                    isProjecting = true,
                    onToggleProjecting = {},
                    onClearDisplay = {},
                )
            },
        )
        val withClear = countClickables(this)

        setContent(
            themed {
                ContentActionButtons(isProjecting = true, onToggleProjecting = {})
            },
        )

        assertTrue(withClear > countClickables(this))
    }

    @Test
    fun multiSelectIsOfferedOnlyWithAHandler() = runComposeUiTest {
        setContent(
            themed {
                ContentActionButtons(
                    isProjecting = false,
                    onToggleProjecting = {},
                    onToggleMultiSelect = {},
                )
            },
        )
        val withMulti = countClickables(this)

        setContent(
            themed {
                ContentActionButtons(isProjecting = false, onToggleProjecting = {})
            },
        )

        assertTrue(withMulti > countClickables(this))
    }

    @Test
    fun everyStateCombinationRenders() = runComposeUiTest {
        // The stack changes icon and tint on each of these; a missing branch is a
        // crash on the screen the operator uses most.
        for (projecting in listOf(true, false)) {
            for (holding in listOf(true, false)) {
                setContent(
                    themed {
                        ContentActionButtons(
                            isProjecting = projecting,
                            onToggleProjecting = {},
                            onAddToSchedule = {},
                            isHolding = holding,
                            onToggleHold = {},
                            onClearDisplay = {},
                            onToggleMultiSelect = {},
                        )
                    },
                )
            }
        }
        assertTrue(countClickables(this) >= 1)
    }

    @Test
    fun extraLeadingContentIsRendered() = runComposeUiTest {
        // Screens slot their own control in above the stack.
        var composed = 0
        setContent(
            themed {
                ContentActionButtons(
                    isProjecting = false,
                    onToggleProjecting = {},
                    extraLeadingContent = { composed++ },
                )
            },
        )

        assertEquals(1, composed)
    }

    @Test
    fun everyBadgeCountAndThemeRenders() = runComposeUiTest {
        // The badge shows how many screens are attached in standalone; both it and
        // the stack read their colors from the palette.
        for (mode in listOf(ThemeMode.LIGHT, ThemeMode.DARK)) {
            for (count in BADGE_COUNTS) {
                setContent {
                    AppTheme(themeMode = mode) {
                        ContentActionButtons(
                            isProjecting = true,
                            onToggleProjecting = {},
                            castBadgeCount = count,
                        )
                    }
                }
            }
        }
        assertTrue(countClickables(this) >= 1)
    }
}

/** Empty, single digit, and two digit — the three ways the badge is drawn. */
private val BADGE_COUNTS = listOf(0, 1, 99)
