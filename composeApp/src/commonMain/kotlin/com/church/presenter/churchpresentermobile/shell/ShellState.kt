package com.church.presenter.churchpresentermobile.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.ui.NewBadges
import com.church.presenter.churchpresentermobile.ui.isTabletWindow
import com.church.presenter.churchpresentermobile.ui.usesNavRail
import com.church.presenter.churchpresentermobile.ui.usesTwoPaneLayout

/** What the shell remembers that is not navigation: the theme, the live bar and when to reload. */
internal class ShellState(private val settings: AppSettings) {
    var themeMode by mutableStateOf(settings.themeMode)

    /** Goes up each time the settings are saved. Screens load again when it changes. */
    var settingsSaveToken by mutableStateOf(0)
        private set

    /** Goes up each time something is added to the schedule, for the drawer to load again. */
    var scheduleRefreshToken by mutableStateOf(0)
        private set

    /** The live bar folded into the header chip. Kept in the settings, as a choice about the screen. */
    var liveBarCollapsed by mutableStateOf(settings.liveBarCollapsed)
        private set

    /** "New" badges, which show for one session. */
    val newBadges = NewBadges(settings)

    fun settingsSaved() {
        settingsSaveToken++
    }

    fun scheduleChanged() {
        scheduleRefreshToken++
    }

    fun collapseLiveBar(collapsed: Boolean) {
        liveBarCollapsed = collapsed
        settings.liveBarCollapsed = collapsed
    }
}

/**
 * Phone shape or tablet shape.
 *
 * Read from the window rather than the platform, so a foldable opening, a browser dragged wider or an
 * iPad entering Split View moves between the two without a restart.
 */
internal data class WindowShape(
    val useRail: Boolean,
    val twoPane: Boolean,
    /** The canvas needs a tablet, not two panes: an upright iPad has room to draw but not to split. */
    val tablet: Boolean,
)

@Composable
internal fun currentWindowShape(): WindowShape {
    val size = LocalWindowInfo.current.containerSize
    val width = with(LocalDensity.current) { size.width.toDp() }
    val height = with(LocalDensity.current) { size.height.toDp() }
    return WindowShape(
        useRail = usesNavRail(width),
        twoPane = usesTwoPaneLayout(width),
        tablet = isTabletWindow(width, height),
    )
}

/**
 * What a screen's header shows in its corners, or null for nothing.
 *
 * Beside a rail both are null: the shell draws one menu button on the rail and one gear in the
 * window's corner, so every header on a tablet starts and ends with its title.
 */
internal class PaneActions(val onMenu: (() -> Unit)?, val onSettings: (() -> Unit)?)
