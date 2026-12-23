package com.church.presenter.churchpresentermobile.ui.standalone

/** Names the standalone Photos screen's controls, its slideshow and its music for a UI test. */
internal object LocalPhotosTags {
    const val PHOTOS_EMPTY = "localPhotos:empty"
    const val PHOTOS_PICK = "localPhotos:pick"
    const val PHOTOS_CLEAR = "localPhotos:clear"
    const val SLIDESHOW_PLAY = "slideshow:play"
    const val SLIDESHOW_STOP = "slideshow:stop"
    const val SLIDESHOW_SHUFFLE = "slideshow:shuffle"
    fun slideshowSeconds(seconds: Int) = "slideshow:seconds:$seconds"
    const val MUSIC_ADD = "music:add"
    const val MUSIC_PLAY = "music:play"
    const val MUSIC_STOP = "music:stop"
    const val MUSIC_VOLUME = "music:volume"
    fun track(fileName: String) = "music:track:$fileName"
    fun trackRemove(fileName: String) = "music:track:$fileName:remove"
    const val PHOTOS_NO_SERVER = "localPhotos:noServer"

    /** One picked photo, by its id. */
    fun photo(id: String) = "localPhotos:photo:$id"

    fun photoRemove(id: String) = "localPhotos:photo:$id:remove"

    fun photoSchedule(id: String) = "localPhotos:photo:$id:schedule"

    fun photoLive(id: String) = "localPhotos:photo:$id:live"
}
