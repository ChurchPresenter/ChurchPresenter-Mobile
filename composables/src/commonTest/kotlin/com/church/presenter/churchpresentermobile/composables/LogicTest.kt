package com.church.presenter.churchpresentermobile.composables

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.dialog.parseHex
import com.church.presenter.churchpresentermobile.composables.dialog.toHex
import com.church.presenter.churchpresentermobile.composables.feedback.badgeText
import com.church.presenter.churchpresentermobile.composables.feedback.messageColor
import com.church.presenter.churchpresentermobile.composables.feedback.messageIcon
import com.church.presenter.churchpresentermobile.composables.foundation.ControlState
import com.church.presenter.churchpresentermobile.composables.model.MessageIntent
import com.church.presenter.churchpresentermobile.composables.model.ProgressStatus
import com.church.presenter.churchpresentermobile.composables.model.NavigationSuiteType
import com.church.presenter.churchpresentermobile.composables.navigation.navigationColors
import com.church.presenter.churchpresentermobile.composables.navigation.navigationSuiteType
import com.church.presenter.churchpresentermobile.composables.progress.filledFraction
import com.church.presenter.churchpresentermobile.composables.progress.progressFill
import com.church.presenter.churchpresentermobile.ui.theme.appColorsFor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private const val PRESSED = 0.12f

class LogicTest {

    private val light = appColorsFor(isDark = false)

    @Test
    fun badgeCapsAtNinetyNinePlus() {
        assertEquals("7", badgeText(7))
        assertEquals("99", badgeText(99))
        assertEquals("99+", badgeText(100))
    }

    @Test
    fun hexRoundTripsAndRejectsWhatIsNotAColor() {
        assertEquals("#107636", Color(0xFF107636).toHex())
        assertEquals("#00000A", Color(0xFF00000A).toHex())
        assertEquals(Color(0xFF107636).toHex(), parseHex("#107636")?.toHex())
        assertEquals("#ABCDEF", parseHex(" abcdef ")?.toHex())
        assertNull(parseHex("#12345"))
        assertNull(parseHex("#GGGGGG"))
        assertNull(parseHex(""))
    }

    @Test
    fun messagesPairAColorWithAnIcon() {
        assertEquals(light.accent, light.messageColor(MessageIntent.Success))
        assertEquals(light.danger, light.messageColor(MessageIntent.Error))
        assertEquals(light.warning, light.messageColor(MessageIntent.Warning))
        assertEquals(light.text, light.messageColor(MessageIntent.Info))
        assertEquals(MessageIntent.entries.size, MessageIntent.entries.map(::messageIcon).toSet().size)
    }

    @Test
    fun progressColorsFollowTheStatus() {
        assertEquals(light.accent, light.progressFill(ProgressStatus.Running))
        assertEquals(light.accent, light.progressFill(ProgressStatus.Finished))
        assertEquals(light.dangerStrong, light.progressFill(ProgressStatus.Failed))
        assertEquals(light.muted, light.progressFill(ProgressStatus.Paused))
    }

    @Test
    fun progressFillsWithinTheBar() {
        assertEquals(1f, filledFraction(0.2f, ProgressStatus.Finished))
        assertEquals(1f, filledFraction(null, ProgressStatus.Finished))
        assertEquals(0.4f, filledFraction(0.4f, ProgressStatus.Running))
        assertEquals(1f, filledFraction(1.5f, ProgressStatus.Paused))
        assertEquals(0f, filledFraction(-1f, ProgressStatus.Failed))
        assertNull(filledFraction(null, ProgressStatus.Running))
    }

    @Test
    fun selectedDestinationsAreTintedAndDisabledOnesGray() {
        val selected = light.navigationColors(selected = true, state = ControlState.Rest, restContent = light.muted)
        assertEquals(light.accentTint, selected.fill)
        assertEquals(light.accent, selected.content)
        val rest = light.navigationColors(selected = false, state = ControlState.Rest, restContent = light.muted)
        assertEquals(Color.Transparent, rest.fill)
        assertEquals(light.muted, rest.content)
        val disabled =
            light.navigationColors(selected = false, state = ControlState.Disabled, restContent = light.muted)
        assertEquals(light.onDisabled, disabled.content)
        assertEquals(Color.Transparent, disabled.fill)
        val pressed = light.navigationColors(selected = false, state = ControlState.Pressed, restContent = light.muted)
        assertColorNear(light.text.copy(alpha = PRESSED), pressed.fill)
    }

    @Test
    fun phonesGetTheBarAndTabletsTheRail() {
        assertEquals(NavigationSuiteType.NavigationBar, navigationSuiteType(599.dp))
        assertEquals(NavigationSuiteType.CompactNavigationRail, navigationSuiteType(600.dp))
        assertEquals(NavigationSuiteType.CompactNavigationRail, navigationSuiteType(839.dp))
        assertEquals(NavigationSuiteType.NavigationRail, navigationSuiteType(840.dp))
    }
}
