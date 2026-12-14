package com.church.presenter.churchpresentermobile.composables.model

/** Where a horizontal divider starts and ends, from the Divider board. */
enum class DividerInset {
    /** Edge to edge: between panels and sections. */
    None,

    /** 16dp from the start: between list rows. */
    Start,

    /** 70dp from the start (16 + 40 + 14): between rows with a leading icon tile. */
    Leading,

    /** 16dp from both sides. */
    Middle,
}

/** The four spinner sizes on the Circular progress board. */
enum class SpinnerSize {
    /** 16dp: inside buttons and tags. */
    Small,

    /** 24dp: next to text, in list rows, pull to refresh. */
    Inline,

    /** 40dp: loading a section or a card. */
    Regular,

    /** 48dp: a whole screen loading. */
    Large,
}
