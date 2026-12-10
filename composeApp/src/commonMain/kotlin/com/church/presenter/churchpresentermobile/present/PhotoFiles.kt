package com.church.presenter.churchpresentermobile.present

/**
 * Where picked photos are kept between launches, so a pre-service slideshow built
 * once is still there next week. An interface so the library can be tested in memory.
 */
interface PhotoFiles {

    /** The bytes saved as [name], or null when there are none. */
    fun read(name: String): ByteArray?

    fun write(name: String, bytes: ByteArray)

    fun delete(name: String)
}

/** This platform's [PhotoFiles], or null where photos cannot be kept. */
expect fun createPhotoFiles(): PhotoFiles?
