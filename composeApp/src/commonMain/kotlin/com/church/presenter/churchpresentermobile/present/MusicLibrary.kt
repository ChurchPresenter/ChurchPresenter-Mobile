package com.church.presenter.churchpresentermobile.present

import com.church.presenter.churchpresentermobile.library.FileStore
import com.church.presenter.churchpresentermobile.network.PickedMediaFile
import com.church.presenter.churchpresentermobile.util.Logger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

private const val TAG = "MusicLibrary"
private const val INDEX = "music.json"

/** One audio file copied onto this device: where it is kept and what it was called. */
@Serializable
data class Track(val fileName: String, val title: String)

/** The playlist: audio copied into the app, in the order added, kept between launches. */
class MusicLibrary(
    private val files: VideoFiles,
    private val store: FileStore,
    private val newId: () -> String,
) {
    private val _tracks = MutableStateFlow(load())
    val tracks: StateFlow<List<Track>> = _tracks.asStateFlow()

    fun pathOf(track: Track): String = files.pathOf(track.fileName)

    /** Copies [file] in and lists it. A file that cannot be copied is left out. */
    suspend fun add(file: PickedMediaFile) {
        val name = "${newId()}.${file.fileName.substringAfterLast('.', "mp3").lowercase()}"
        runCatching { files.importFrom(file, name) {} }
            .onSuccess {
                _tracks.value += Track(name, file.fileName.substringBeforeLast('.'))
                save()
            }
            .onFailure { Logger.e(TAG, "could not add ${file.fileName}: ${it.message}") }
    }

    fun remove(track: Track) {
        files.delete(track.fileName)
        _tracks.value -= track
        save()
    }

    private fun load(): List<Track> = store.read(INDEX)?.let { stored ->
        runCatching { Json.decodeFromString(ListSerializer(Track.serializer()), stored) }
            .onFailure { Logger.e(TAG, "could not read the playlist: ${it.message}") }
            .getOrNull()
    }.orEmpty().filter { files.size(it.fileName) > 0L }

    private fun save() {
        store.write(INDEX, Json.encodeToString(ListSerializer(Track.serializer()), _tracks.value))
    }
}
