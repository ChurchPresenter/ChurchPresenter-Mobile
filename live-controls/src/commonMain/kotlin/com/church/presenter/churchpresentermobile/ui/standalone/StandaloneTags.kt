package com.church.presenter.churchpresentermobile.ui.standalone

/**
 * Names the standalone screens' controls for a UI test.
 *
 * Every label on these screens is a `stringResource`, which renders empty in
 * the wasmJs test runtime — Prev, Next, Blank, Clear and Live would all be
 * zero-width buttons that a positional tap misses. See the "tag it, don't count
 * it" section of AGENT.md. Public for the app's tests, which reach these screens
 * through the shell.
 */
object StandaloneTags {

    // ── The live bar, and the chip it folds into ─────────────────────────
    const val CAMERA_SONGS = "camera:songs"
    const val CAMERA_BIBLE = "camera:bible"
    const val CAMERA_LOWER_THIRD = "camera:lowerThird"
    const val CAMERA_FULL_SCREEN = "camera:fullScreen"

    const val LIVE_BAR = "liveBar"
    const val LIVE_BAR_PREVIEW = "liveBar:preview"
    const val LIVE_BAR_PREV = "liveBar:prev"
    const val LIVE_BAR_NEXT = "liveBar:next"
    const val LIVE_BAR_BLANK = "liveBar:blank"
    const val LIVE_BAR_STATUS = "liveBar:status"
    const val LIVE_BAR_COLLAPSE = "liveBar:collapse"
    const val LIVE_CHIP = "liveChip"

    // ── The full live view, and the pieces it shares with the bar ────────
    const val LIVE_VIEW = "liveView"
    const val PREVIEW = "controller:preview"
    const val EMPTY_DECK = "controller:emptyDeck"
    const val PREV = "controller:prev"
    const val NEXT = "controller:next"
    const val BLANK = "controller:blank"
    const val CLEAR = "controller:clear"
    const val LIVE = "controller:live"
    const val LOOK = "controller:look"
    const val BACKDROP_PHOTOS = "controller:backdrop:photos"
    const val BACKDROP_NO_PHOTOS = "controller:backdrop:noPhotos"
    const val BACKDROP_NEEDS_SERVER = "controller:backdrop:needsServer"
    const val BACKDROP_NO_VIDEOS = "controller:backdrop:noVideos"
    const val BACKDROP_VIDEOS = "controller:backdrop:videos"

    /** One section of the open deck, by its position. */
    fun section(index: Int) = "controller:section:$index"

    /** One of the three backdrop choices. */
    fun backdrop(index: Int) = "controller:backdrop:$index"

    /** One photo offered as a backdrop. */
    fun backdropPhoto(id: String) = "controller:backdrop:photo:$id"

    fun backdropVideo(id: String) = "controller:backdrop:video:$id"

    // ── Settings → Display ───────────────────────────────────────────────
    const val DISPLAY_OUTPUTS = "display:outputs"
    const val OUTPUTS_EMPTY = "outputs:empty"
    const val OUTPUTS_GUIDANCE = "outputs:guidance"
    const val OUTPUTS_FOREGROUND = "outputs:foreground"
    const val OUTPUTS_TV_APP = "outputs:tvApp"
    const val OUTPUTS_NOT_LISTED = "outputs:notListed"
    const val CAST_BUTTON = "outputs:cast"

    /** One screen the phone can project onto. */
    fun sink(id: String) = "outputs:sink:$id"

    fun sinkUrl(id: String) = "outputs:sink:$id:url"

    // ── Notices held on this device ──────────────────────────────────────
    const val NOTICES_EMPTY = "localNotices:empty"
    const val QUICK_TEXT = "localNotices:quick"
    const val QUICK_TEXT_PRESENT = "localNotices:quick:present"
    const val QUICK_TEXT_SAVE = "localNotices:quick:save"
    const val QUICK_TEXT_CLEAR = "localNotices:quick:clear"
    const val NO_OUTPUT = "localNotices:noOutput"

    fun notice(id: String) = "localNotices:row:$id"

    fun noticeProject(id: String) = "localNotices:row:$id:project"

    fun noticeSchedule(id: String) = "localNotices:row:$id:schedule"

    fun noticeDelete(id: String) = "localNotices:row:$id:delete"

    const val NOTICE_DELETE_CONFIRM = "localNotices:deleteConfirm"
    const val NOTICE_DELETE_CANCEL = "localNotices:deleteCancel"

    fun noticeClear(id: String) = "localNotices:row:$id:clear"
}
