package com.church.presenter.churchpresentermobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.church.presenter.churchpresentermobile.model.SlideDeckBuilder
import com.church.presenter.churchpresentermobile.present.SlideshowState
import com.church.presenter.churchpresentermobile.present.Slideshow
import com.church.presenter.churchpresentermobile.present.DEFAULT_SLIDESHOW_SECONDS
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.present.PhotoLibrary
import com.church.presenter.churchpresentermobile.present.StandaloneEngine
import com.church.presenter.churchpresentermobile.present.StoredPhoto
import com.church.presenter.churchpresentermobile.ui.PickedPhoto
import com.church.presenter.churchpresentermobile.util.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.coroutines.CoroutineContext

private const val TAG = "LocalPhotosViewModel"

/**
 * Photos picked from this device and projected by it.
 *
 * The remote Photos screen browses the desktop's picture folders; with no
 * desktop there are no folders, which is why standalone used to open a screen
 * that could never fill. This is the same idea served locally: the operator
 * picks from the phone, and the phone projects.
 *
 * @param library Where picked photos live for the service.
 * @param presenter The local presenter. Null outside standalone, where every
 *   call on it would be a no-op anyway.
 */
class LocalPhotosViewModel(
    private val library: PhotoLibrary,
    private val presenter: StandaloneEngine?,
    /** Where picked photos are shrunk: never the main thread. */
    private val imageWork: CoroutineContext = Dispatchers.Default,
    /** Remembers the slideshow's timing and order; null forgets them with the screen. */
    private val settings: AppSettings? = null,
) : ViewModel() {

    private val slideshow = presenter?.let { Slideshow(it, viewModelScope) }

    /** Whether the photos are looping. The show carries on after this screen is left. */
    val slideshowState: StateFlow<SlideshowState> =
        slideshow?.state ?: MutableStateFlow(SlideshowState.STOPPED).asStateFlow()

    private val _seconds = MutableStateFlow(settings?.slideshowSeconds ?: DEFAULT_SLIDESHOW_SECONDS)
    val seconds: StateFlow<Int> = _seconds.asStateFlow()

    private val _shuffle = MutableStateFlow(settings?.slideshowShuffle ?: false)
    val shuffle: StateFlow<Boolean> = _shuffle.asStateFlow()

    /** Loops every photo, in a random order when shuffle is on. */
    fun startSlideshow() {
        val urls = library.photos.value.mapNotNull { library.urlFor(it.id) }
        _projectingId.value = null
        slideshow?.start(if (_shuffle.value) urls.shuffled() else urls, _seconds.value)
    }

    /** Holds on the picture showing, or carries on from it. */
    fun toggleSlideshowPause() {
        val show = slideshow ?: return
        if (show.state.value == SlideshowState.PAUSED) show.resume() else show.pause()
    }

    /** Ends the show and takes its picture off the screen. */
    fun stopSlideshow() {
        slideshow?.stop()
        clearDisplay()
    }

    fun setSeconds(value: Int) {
        _seconds.value = value
        settings?.slideshowSeconds = value
        slideshow?.setSeconds(value)
    }

    fun setShuffle(value: Boolean) {
        _shuffle.value = value
        settings?.slideshowShuffle = value
    }

    /** The photos picked, in the order they were picked. */
    val photos: StateFlow<List<StoredPhoto>> = library.photos

    /**
     * True once photos can actually be shown.
     *
     * They are served by the phone's own presentation server, so until that is
     * running there is nowhere for either display to fetch them from — and a
     * slide pointing at an address that answers nothing is a black screen
     * mid-service.
     */
    val canProject: StateFlow<Boolean> = library.baseUrl
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.Eagerly, library.baseUrl.value != null)

    private val _projectingId = MutableStateFlow<String?>(null)

    /** Which photo is on the screen right now, if any. */
    val projectingId: StateFlow<String?> = _projectingId.asStateFlow()

    /** Adds a picked photo. Returns it so callers can project it straight away. */
    fun add(fileName: String, bytes: ByteArray): StoredPhoto = library.add(fileName, bytes)

    /**
     * Adds what the picker returned, in the order picked, shrinking each off the
     * main thread — the picker answers there, and decoding a set of camera photos
     * in that callback froze the app (CHURCH-PRESENTER-MOBILE-25).
     */
    fun addPicked(picked: List<PickedPhoto>) {
        if (picked.isEmpty()) return
        viewModelScope.launch {
            // One at a time: each original is read, shrunk and dropped before the
            // next is read, so a large multi-select never holds them all at once.
            picked.forEach { photo ->
                val bytes = photo.readBytes()
                if (bytes == null) {
                    Logger.e(TAG, "addPicked — could not read ${photo.fileName}")
                } else {
                    library.add(photo.fileName, bytes, imageWork)
                }
            }
        }
    }

    /** Forgets [id]; clears the screen too if that photo was on it. */
    fun remove(id: String) {
        if (_projectingId.value == id) clearDisplay()
        library.remove(id)
    }

    /**
     * Projects [photo].
     *
     * The whole picked set becomes the deck, not just this one, so the operator
     * can step through with the same next/previous they use for a song's
     * sections rather than coming back here between images.
     */
    fun project(photo: StoredPhoto) {
        val engine = presenter ?: return
        val projectable = library.photos.value.mapNotNull { stored ->
            library.urlFor(stored.id)?.let { stored to it }
        }
        val index = projectable.indexOfFirst { it.first.id == photo.id }
        if (index < 0) {
            Logger.e(TAG, "project — no URL for ${photo.fileName}; is the server running?")
            return
        }
        engine.setDeck(SlideDeckBuilder.fromPhotos(projectable.map { it.second }))
        engine.showSlide(index)
        _projectingId.value = photo.id
        Logger.d(TAG, "project — ${photo.fileName} (${index + 1}/${projectable.size})")
    }

    /** Takes the photo off the screen. */
    fun clearDisplay() {
        presenter?.clear()
        _projectingId.value = null
    }
}
