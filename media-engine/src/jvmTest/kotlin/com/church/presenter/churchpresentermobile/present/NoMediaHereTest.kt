package com.church.presenter.churchpresentermobile.present

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame

/** A platform that keeps no media says so everywhere, which is what hides it from the operator. */
class NoMediaHereTest {

    @Test
    fun `there is nowhere to keep anything and nothing to play it`() = runTest {
        assertNull(createVideoFiles())
        assertNull(createPhotoFiles())
        assertNull(createMusicFiles())
        assertNull(createAudioOutput())
        assertFalse(musicSupported)
        assertNull(videoStorageDirectory())
        assertNull(readFileRange("/v.mp4", 0L, 1))
        assertNull(probeVideoFile("/v.mp4", "/v.jpg"))
        assertFalse(canStandVideosUp)
        assertFailsWith<UnsupportedOperationException> { standVideoUp("/v.mp4", "/w.mp4") {} }
    }

    @Test
    fun `a photo is kept as it came`() {
        val bytes = byteArrayOf(1, 2, 3)

        assertSame(bytes, downscaleImage(bytes))
    }
}
