package com.church.presenter.churchpresentermobile.model

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The on-device video list's entries, as they are saved and shown. */
class LocalVideoTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `the format shown in the list is the file's extension in capitals`() {
        assertEquals("MP4", LocalVideo(id = "v1", title = "Welcome", fileName = "welcome.mp4").format)
        assertEquals("MOV", LocalVideo(id = "v2", title = "Baptism", fileName = "baptism.final.mov").format)
    }

    @Test
    fun `a file with no extension has no format rather than its whole name`() {
        assertEquals("", LocalVideo(id = "v3", title = "Raw", fileName = "capture").format)
    }

    @Test
    fun `an entry saved with every field reads back the size — length and picture`() {
        val video = LocalVideo(
            id = "v1",
            title = "Welcome",
            fileName = "v1.mp4",
            sizeBytes = 1_048_576L,
            durationMs = 90_000L,
            width = 1920,
            height = 1080,
            thumbName = "v1.jpg",
            addedAt = 1_700_000_000_000L,
        )

        val read = json.decodeFromString<LocalVideo>(json.encodeToString(video))

        assertEquals("v1", read.id)
        assertEquals("Welcome", read.title)
        assertEquals("v1.mp4", read.fileName)
        assertEquals(1_048_576L, read.sizeBytes)
        assertEquals(90_000L, read.durationMs)
        assertEquals(1920, read.width)
        assertEquals(1080, read.height)
        assertEquals("v1.jpg", read.thumbName)
        assertEquals(1_700_000_000_000L, read.addedAt)
    }

    @Test
    fun `an entry whose probe found nothing reads as unknown rather than failing`() {
        val read = json.decodeFromString<LocalVideo>("""{"id":"v1","title":"Clip","fileName":"v1.webm"}""")

        assertEquals(0L, read.sizeBytes)
        assertEquals(0L, read.durationMs)
        assertEquals(0, read.width)
        assertEquals(0, read.height)
        assertNull(read.thumbName)
        assertEquals(LocalVideo(id = "v1", title = "Clip", fileName = "v1.webm"), read)
    }

    @Test
    fun `where the sound goes is saved by name`() {
        assertEquals(listOf("HALL", "PHONE", "OFF"), VideoSound.entries.map { it.name })
        assertEquals("\"PHONE\"", json.encodeToString(VideoSound.PHONE))
        assertEquals(VideoSound.OFF, json.decodeFromString<VideoSound>("\"OFF\""))
    }
}
