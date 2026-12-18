package com.church.presenter.churchpresentermobile.model

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * `GET /api/presentations`, `GET /api/pictures` and their upload and select
 * bodies, in the shapes COMPANION_API.md documents.
 */
class PresentationPictureWireTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `the documented presentation list decodes each slide's thumbnail`() {
        val body = """
            {
              "presentations": [
                {
                  "id": "uuid-1234",
                  "file-name": "EasterSermon.pptx",
                  "file-type": "pptx",
                  "slide-total": 5,
                  "slides": [
                    { "slide-index": 0, "thumbnail-url": "/api/presentations/uuid-1234/slides/0" },
                    { "slide-index": 1, "thumbnail-url": "/api/presentations/uuid-1234/slides/1" }
                  ]
                }
              ],
              "total": 1
            }
        """.trimIndent()

        val presentation = json.decodeFromString<PresentationsResponse>(body).allPresentations.single()

        assertEquals("uuid-1234", presentation.id)
        assertEquals("EasterSermon.pptx", presentation.displayName)
        // The slide list can be shorter than the deck while slides are still rendering.
        assertEquals(5, presentation.totalSlides)
        val slides = presentation.slides.orEmpty()
        assertEquals(listOf(0, 1), slides.map { it.slideIndex })
        assertEquals("/api/presentations/uuid-1234/slides/1", slides.last().thumbnailUrl)
    }

    @Test
    fun `a slide with no thumbnail yet decodes as slide zero with no picture`() {
        val slide = json.decodeFromString<PresentationSlide>("{}")

        assertEquals(0, slide.slideIndex)
        assertNull(slide.thumbnailUrl)
    }

    @Test
    fun `an upload reply names the presentation the desktop created`() {
        val reply = json.decodeFromString<UploadPresentationResponse>(
            """{"ok":true,"id":"3f2a1b4c","name":"EasterSermon"}""",
        )

        assertTrue(reply.ok)
        assertEquals("3f2a1b4c", reply.id)
        assertEquals("EasterSermon", reply.name)
    }

    @Test
    fun `a bare upload reply is read as success with nothing named`() {
        val reply = UploadPresentationResponse()

        assertTrue(reply.ok)
        assertNull(reply.id)
        assertNull(reply.name)
        assertEquals(reply, json.decodeFromString<UploadPresentationResponse>("{}"))
    }

    @Test
    fun `the documented picture folder decodes each image`() {
        val body = """
            {
              "folder-id": "a1b2c3d4",
              "folder-name": "Easter 2026",
              "folder-path": "/Users/av/Easter2026",
              "image-total": 3,
              "images": [
                { "index": 0, "file-name": "img001.jpg", "thumbnail-url": "/api/pictures/a1b2c3d4/images/0" },
                { "index": 1, "file-name": "img002.jpg", "thumbnail-url": "/api/pictures/a1b2c3d4/images/1" },
                { "index": 2, "file-name": "img003.jpg", "thumbnail-url": "/api/pictures/a1b2c3d4/images/2" }
              ]
            }
        """.trimIndent()

        val folder = json.decodeFromString<PicturesFolder>(body)

        assertEquals("a1b2c3d4", folder.folderId)
        assertEquals("Easter 2026", folder.displayName)
        assertEquals(3, folder.images.orEmpty().size)
        val last = folder.allImages.last()
        assertEquals(2, last.index)
        assertEquals("img003.jpg", last.fileName)
        assertEquals("/api/pictures/a1b2c3d4/images/2", last.thumbnailUrl)
    }

    @Test
    fun `selecting a picture by index alone sends no file name`() {
        val encoded = json.encodeToString(PictureSelectRequest(folderId = "a1b2c3d4", index = 2))
        val obj = json.parseToJsonElement(encoded).jsonObject

        assertEquals("a1b2c3d4", obj["folder-id"]?.jsonPrimitive?.content)
        assertEquals(2, obj["index"]?.jsonPrimitive?.int)
        assertFalse("file-name" in obj)
    }

    @Test
    fun `a photo upload reply written in code uses the desktop's keys`() {
        val reply = UploadPhotoResponse(folderId = "f1", imageIndex = 3)
        val withDefaults = Json { encodeDefaults = true }
        val obj = withDefaults.parseToJsonElement(withDefaults.encodeToString(reply)).jsonObject

        assertEquals(setOf("ok", "folder-id", "image-index", "file-name"), obj.keys)
        assertTrue(reply.ok)
        assertNull(reply.fileName)
    }
}
