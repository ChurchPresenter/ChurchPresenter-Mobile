package com.church.presenter.churchpresentermobile.present

/** Whether this platform can keep audio files and play them. */
expect val musicSupported: Boolean

/** Plays one audio file at a time through the phone's media output. */
interface AudioOutput {

    /** Starts the file at [path]. False when it cannot be played; [onDone] runs when it ends. */
    fun play(path: String, onDone: () -> Unit): Boolean

    fun pause()

    fun resume()

    fun stop()

    /** [level] from 0 to 1, applied to the music alone. */
    fun setVolume(level: Float)
}

/** This platform's player, or null where there is none. */
expect fun createAudioOutput(): AudioOutput?

/** Where music files are kept, or null where they cannot be. */
expect fun createMusicFiles(): VideoFiles?
