package com.church.presenter.churchpresentermobile.composables.model

/** What a message is telling the operator, which picks its color and icon. */
enum class MessageIntent { Success, Error, Warning, Info }

/** Where a transfer stands, from the Progress board. */
enum class ProgressStatus {
    /** Moving; a null progress is indeterminate. */
    Running,

    /** Done: the bar is full. */
    Finished,

    /** Stopped by an error; offers Retry and Cancel. */
    Failed,

    /** Waiting on something outside it, such as Wi-Fi. */
    Paused,
}

/** What the presentation screen is doing. */
enum class LiveState {
    /** Showing a slide. */
    Live,

    /** Showing nothing on purpose. */
    Blank,
}

/**
 * The button at a screen header's start: [Back] to the screen before, [Menu] for the drawer,
 * [Close] for a full-screen panel that was opened over the screen rather than navigated to.
 */
enum class HeaderNavigation { None, Back, Menu, Close }

/** Which navigation the Adaptive scaffold board's window width class gets. */
enum class NavigationSuiteType {
    /** Under 600dp, phones: the bottom tab bar. */
    NavigationBar,

    /** 600–839dp, small tablets and phones in landscape: the 80dp icon rail. */
    CompactNavigationRail,

    /** 840dp and up, tablets: the 240dp rail with labels. */
    NavigationRail,
}
