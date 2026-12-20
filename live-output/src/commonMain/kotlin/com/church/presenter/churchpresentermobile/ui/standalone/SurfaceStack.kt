package com.church.presenter.churchpresentermobile.ui.standalone

/**
 * Which of several surfaces has the one camera: the newest, with the one beneath taking it back
 * when that closes. Apart from the camera itself so the rule can be tested.
 */
internal class SurfaceStack<T> {
    private val surfaces = mutableListOf<T>()

    val top: T? get() = surfaces.lastOrNull()

    fun add(surface: T) {
        surfaces -= surface
        surfaces += surface
    }

    fun remove(surface: T) {
        surfaces -= surface
    }
}
