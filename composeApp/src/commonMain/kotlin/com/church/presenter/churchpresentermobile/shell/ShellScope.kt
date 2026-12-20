package com.church.presenter.churchpresentermobile.shell

import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppTab
import com.church.presenter.churchpresentermobile.model.MoreDestination
import com.church.presenter.churchpresentermobile.ui.SettingsSection

/** What the parts of the shell draw from. Only the shell takes this; a screen is given what it needs. */
internal class ShellScope(
    val dependencies: AppDependencies,
    val navigation: AppNavigation,
    val shell: ShellState,
    val screens: DesktopScreens,
    val window: WindowShape,
    val mode: AppMode,
) {
    val tabs: List<AppTab> = AppTab.forMode(mode)

    /** Calendar mode has neither the desktop's schedule nor a running order of its own to put in one. */
    val hasDrawer: Boolean = mode != AppMode.CALENDAR

    /** The canvas covers the whole window, rail and all. */
    val canvasOpen: Boolean
        get() = canvasIsOpen(navigation, window)

    /** The calendar draws its own header, gear and all, in its own tab or behind More. */
    val calendarOpen: Boolean
        get() = navigation.selectedTab == AppTab.CALENDAR ||
            (navigation.selectedTab == AppTab.MORE && navigation.moreDestination == MoreDestination.CALENDAR)

    // What the shell's own buttons do, named here so each is written once and tested without drawing it.
    val openSettings: () -> Unit = { navigation.openSettings() }
    val openDisplaySettings: () -> Unit = { navigation.openSettings(SettingsSection.DISPLAY) }
    val closeTool: () -> Unit = { navigation.moreDestination = null }
    val foldLiveBar: () -> Unit = { shell.collapseLiveBar(true) }
    val unfoldLiveBar: () -> Unit = { shell.collapseLiveBar(false) }
}

internal fun canvasIsOpen(navigation: AppNavigation, window: WindowShape): Boolean =
    window.tablet && navigation.selectedTab == AppTab.MORE && navigation.moreDestination == MoreDestination.CANVAS
