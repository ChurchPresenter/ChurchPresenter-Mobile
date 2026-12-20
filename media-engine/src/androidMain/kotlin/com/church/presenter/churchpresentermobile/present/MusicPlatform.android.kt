package com.church.presenter.churchpresentermobile.present

import android.media.AudioAttributes
import android.media.MediaPlayer
import com.church.presenter.churchpresentermobile.util.Logger
import java.io.File

private const val TAG = "AudioOutput"

actual val musicSupported: Boolean = true

actual fun createAudioOutput(): AudioOutput? = AndroidAudioOutput()

/** A folder of its own inside the videos one, which the video library reads only by its index. */
actual fun createMusicFiles(): VideoFiles? = videoStorageDirectory()?.let { videos ->
    MobileVideoFiles(File(videos, "music").apply { mkdirs() }.absolutePath)
}

/** @param newPlayer A seam: the real `MediaPlayer` cannot run in a unit test. */
internal class AndroidAudioOutput(private val newPlayer: () -> MediaPlayer = ::MediaPlayer) : AudioOutput {

    private var player: MediaPlayer? = null
    private var level = 1f

    override fun play(path: String, onDone: () -> Unit): Boolean {
        stop()
        val next = newPlayer()
        return runCatching {
            next.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            next.setDataSource(path)
            next.prepare()
            next.setVolume(level, level)
            next.setOnCompletionListener { onDone() }
            next.start()
            player = next
        }.onFailure {
            Logger.e(TAG, "cannot play $path: ${it.message}")
            next.release()
        }.isSuccess
    }

    override fun pause() {
        player?.pause()
    }

    override fun resume() {
        player?.start()
    }

    override fun stop() {
        player?.release()
        player = null
    }

    override fun setVolume(level: Float) {
        this.level = level
        player?.setVolume(level, level)
    }
}
