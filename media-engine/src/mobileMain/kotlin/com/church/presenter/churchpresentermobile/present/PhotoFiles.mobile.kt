package com.church.presenter.churchpresentermobile.present

import com.church.presenter.churchpresentermobile.util.Logger
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray

private const val TAG = "PhotoFiles"
private const val FOLDER = "slideshow"

/** Inside the videos folder, which the video library only reads by its own index. */
actual fun createPhotoFiles(): PhotoFiles? = videoStorageDirectory()?.let { MobilePhotoFiles("$it/$FOLDER") }

/** Photos as files in the app's private storage, shared by Android and iOS. */
internal class MobilePhotoFiles(private val directory: String) : PhotoFiles {

    private fun path(name: String) = Path(directory, name)

    override fun read(name: String): ByteArray? = runCatching {
        val path = path(name)
        if (!SystemFileSystem.exists(path)) return@runCatching null
        SystemFileSystem.source(path).buffered().use { it.readByteArray() }
    }.onFailure { Logger.e(TAG, "could not read $name: ${it.message}") }.getOrNull()

    override fun write(name: String, bytes: ByteArray) {
        runCatching {
            SystemFileSystem.createDirectories(Path(directory))
            SystemFileSystem.sink(path(name)).buffered().use { it.write(bytes) }
        }.onFailure { Logger.e(TAG, "could not write $name: ${it.message}") }
    }

    override fun delete(name: String) {
        runCatching { SystemFileSystem.delete(path(name), mustExist = false) }
            .onFailure { Logger.e(TAG, "could not delete $name: ${it.message}") }
    }
}
