package com.church.presenter.churchpresentermobile.service

import android.media.session.MediaSession
import android.media.session.PlaybackState
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor

/**
 * Lets a [PresentationMediaSession] be made where the framework's builders return nothing. Undone by
 * `unmockkAll`.
 */
internal fun standInForThePlayer() {
    mockkConstructor(MediaSession::class, PlaybackState.Builder::class)
    // MockK follows a constructed session only once something on it is stubbed.
    every { anyConstructed<MediaSession>().release() } returns Unit
    every {
        anyConstructed<PlaybackState.Builder>().setState(any(), any(), any())
    } answers { self as PlaybackState.Builder }
    every {
        anyConstructed<PlaybackState.Builder>().addCustomAction(any<String>(), any(), any())
    } answers { self as PlaybackState.Builder }
    every { anyConstructed<PlaybackState.Builder>().build() } returns mockk()
}
