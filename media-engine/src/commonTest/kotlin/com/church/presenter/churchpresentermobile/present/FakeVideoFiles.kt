package com.church.presenter.churchpresentermobile.present

import com.church.presenter.churchpresentermobile.network.PickedMediaFile

/** Files in a map; enough to exercise every path the library takes through [VideoFiles]. */
internal class FakeVideoFiles(private val probe: VideoProbe? = VideoProbe(180_000L, 1920, 1080)) : VideoFiles {
    val files = mutableMapOf<String, ByteArray>()
    var failImport = false

    override suspend fun importFrom(file: PickedMediaFile, name: String, onProgress: (Long) -> Unit): Long {
        check(!failImport) { "disk full" }
        val bytes = file.fileName.encodeToByteArray() + ByteArray(file.sizeBytes.toInt())
        files[name] = bytes
        onProgress(bytes.size.toLong())
        return bytes.size.toLong()
    }

    override suspend fun probe(name: String, thumbName: String): VideoProbe? {
        if (probe != null) files[thumbName] = byteArrayOf(1, 2, 3)
        return probe
    }

    override fun pathOf(name: String): String = "/data/videos/$name"

    override fun size(name: String): Long = files[name]?.size?.toLong() ?: 0L

    override fun read(name: String, offset: Long, length: Int): ByteArray? {
        val bytes = files[name] ?: return null
        val start = offset.toInt().coerceAtMost(bytes.size)
        return bytes.copyOfRange(start, (start + length).coerceAtMost(bytes.size))
    }

    override fun delete(name: String) {
        files.remove(name)
    }
}
