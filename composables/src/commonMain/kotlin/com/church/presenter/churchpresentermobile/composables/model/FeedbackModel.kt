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

/** The button at a screen header's start. */
enum class HeaderNavigation { None, Back, Menu }
