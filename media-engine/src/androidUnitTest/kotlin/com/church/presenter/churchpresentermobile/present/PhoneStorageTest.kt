package com.church.presenter.churchpresentermobile.present

import android.content.Context
import com.church.presenter.churchpresentermobile.util.clearAppContext
import com.church.presenter.churchpresentermobile.util.initAppContext
import io.mockk.every
import io.mockk.mockk
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Where an Android phone keeps photos, videos and music: folders of their own in the app's storage. */
class PhoneStorageTest {

    private val storage: File = Files.createTempDirectory("files").toFile()

    @AfterTest
    fun cleanUp() {
        clearAppContext()
        storage.deleteRecursively()
    }

    private fun startApp() = initAppContext(
        mockk<Context> {
            every { applicationContext } returns this@mockk
            every { filesDir } returns storage
        },
    )

    @Test
    fun `each kind of media has a folder of its own`() {
        startApp()

        val video = assertNotNull(createVideoFiles()).pathOf("v.mp4")
        val song = assertNotNull(createMusicFiles()).pathOf("s.mp3")

        assertEquals(File(storage, "videos/v.mp4").path, video)
        assertEquals(File(storage, "videos/music/s.mp3").path, song)
    }

    @Test
    fun `a photo saved is there for the next launch`() {
        startApp()

        assertNotNull(createPhotoFiles()).write("p1", byteArrayOf(1, 2))

        assertContentEquals(byteArrayOf(1, 2), createPhotoFiles()?.read("p1"))
    }

    @Test
    fun `before the app has started there is nowhere to keep anything`() {
        clearAppContext()

        assertNull(createVideoFiles())
        assertNull(createPhotoFiles())
        assertNull(createMusicFiles())
    }

    @Test
    fun `an Android phone can play music`() {
        assertTrue(musicSupported)
        assertNotNull(createAudioOutput())
    }
}
