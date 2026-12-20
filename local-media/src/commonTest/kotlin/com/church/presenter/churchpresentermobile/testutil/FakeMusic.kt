package com.church.presenter.churchpresentermobile.testutil

import com.church.presenter.churchpresentermobile.network.PickedMediaFile
import com.church.presenter.churchpresentermobile.present.AudioOutput
import com.church.presenter.churchpresentermobile.present.MusicLibrary
import com.church.presenter.churchpresentermobile.present.VideoFiles
import com.church.presenter.churchpresentermobile.present.VideoProbe

/** Audio files that exist only as names; a name containing "bad" fails to copy. */
class FakeMusicFiles : VideoFiles {
    val names = mutableSetOf<String>()

    override suspend fun importFrom(file: PickedMediaFile, name: String, onProgress: (Long) -> Unit): Long {
        require("bad" !in file.fileName) { "unreadable" }
        names += name
        return 1L
    }

    override suspend fun probe(name: String, thumbName: String): VideoProbe? = null
    override fun pathOf(name: String) = "/music/$name"
    override fun size(name: String) = if (name in names) 1L else 0L
    override fun read(name: String, offset: Long, length: Int): ByteArray? = null
    override fun delete(name: String) { names -= name }
}

/** Records what was asked of the player; paths in [broken] will not play. */
class FakeAudioOutput : AudioOutput {
    val played = mutableListOf<String>()
    val broken = mutableSetOf<String>()
    var paused = false
    var stopped = 0
    var level = 1f
    private var done: () -> Unit = {}

    override fun play(path: String, onDone: () -> Unit): Boolean {
        if (path in broken) return false
        played += path
        done = onDone
        paused = false
        return true
    }

    fun finishTrack() = done()

    override fun pause() { paused = true }
    override fun resume() { paused = false }
    override fun stop() { stopped++ }
    override fun setVolume(level: Float) { this.level = level }
}

fun pickedSong(name: String) = PickedMediaFile(name, 1L) { _, _ -> }

fun musicLibrary(
    files: FakeMusicFiles = FakeMusicFiles(),
    store: InMemoryFileStorage = InMemoryFileStorage(),
): MusicLibrary {
    var next = 0
    return MusicLibrary(files, store) { "t${next++}" }
}
