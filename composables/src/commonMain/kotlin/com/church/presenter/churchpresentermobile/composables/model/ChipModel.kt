package com.church.presenter.churchpresentermobile.composables.model

/**
 * The content-type color a chip or tag is tinted with, as the desktop app's ChipColor:
 * [Neutral] has none; the others are the Chips board's kind colors.
 */
enum class ChipColor { Neutral, Song, Bible, Presentation, Pictures, Media, LowerThird, Announcement }

/** What a [Tag][com.church.presenter.churchpresentermobile.composables.chip.Tag] says about its thing. */
enum class TagIntent {
    /** Labels a thing: a mode, a format. */
    Neutral,

    /** Synced, on screen. */
    Success,

    /** Reconnecting. */
    Warning,

    /** Offline, failed. */
    Danger,
}
